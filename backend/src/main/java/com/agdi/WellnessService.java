package com.agdi;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class WellnessService {
    private static final String NUTRITION_FLAG = "NUTRITION";

    private final MeasurementRepository measurements;
    private final NutritionPlanRepository plans;
    private final FeatureFlagRepository flags;
    private final Profiles profiles;
    private final Clock clock;

    WellnessService(MeasurementRepository measurements, NutritionPlanRepository plans, FeatureFlagRepository flags,
                    Profiles profiles, Clock clock) {
        this.measurements = measurements;
        this.plans = plans;
        this.flags = flags;
        this.profiles = profiles;
        this.clock = clock;
    }

    List<WellnessDtos.StaffClient> staffClients(Actor actor) {
        boolean trainer = actor.role() == Role.TRAINER;
        boolean global = !trainer && isGloballyEnabled();
        return profiles.clients(actor).stream()
                .filter(client -> trainer || nutritionEnabled(profiles.clientProfile(client.id()), global))
                .map(client -> {
                    Measurement latest = trainer ? measurements.findFirstByClientIdOrderByMeasuredOnDescIdDesc(client.id())
                            .orElse(null) : null;
                    return new WellnessDtos.StaffClient(client.id(), client.firstName(), client.lastName(), client.age(),
                            latest == null ? null : latest.weightKg, latest == null ? null : latest.heightCm);
                }).toList();
    }

    List<WellnessDtos.MeasurementView> measurements(Actor actor, Long clientId) {
        profiles.visibleClient(actor, clientId);
        if (actor.role() == Role.NUTRITIONIST) {
            requireFeature(profiles.clientProfile(clientId), isGloballyEnabled());
        }
        return measurements.findByClientIdOrderByMeasuredOnAscIdAsc(clientId)
                .stream().map(WellnessDtos.MeasurementView::of).toList();
    }

    @Transactional
    WellnessDtos.MeasurementView addMeasurement(Actor actor, Long clientId, WellnessDtos.MeasurementInput input) {
        ClientProfile client = profiles.lockClient(clientId);
        profiles.visibleClient(actor, clientId);
        if (actor.role() == Role.NUTRITIONIST) {
            requireFeature(client, lockFlag().enabled);
        }
        if (input.measuredOn().isAfter(LocalDate.now(clock)) || input.measuredOn().isBefore(client.birthDate)) {
            throw ApiErrors.badRequest("Measurement date is outside the client's lifetime");
        }
        if (input.muscleMassKg() != null && input.muscleMassKg().compareTo(input.weightKg()) > 0) {
            throw ApiErrors.badRequest("Muscle mass cannot exceed body weight");
        }

        Measurement measurement = new Measurement();
        measurement.clientId = clientId;
        measurement.recordedById = actor.id();
        measurement.measuredOn = input.measuredOn();
        measurement.weightKg = input.weightKg();
        measurement.heightCm = input.heightCm();
        measurement.bodyFatPercent = input.bodyFatPercent();
        measurement.muscleMassKg = input.muscleMassKg();
        measurement.musclePercent = input.musclePercent();
        measurement.waistCm = input.waistCm();
        return WellnessDtos.MeasurementView.of(measurements.save(measurement));
    }

    WellnessDtos.FlagView globalFlag() {
        return new WellnessDtos.FlagView(isGloballyEnabled());
    }

    @Transactional
    WellnessDtos.FlagView changeGlobalFlag(boolean enabled) {
        lockFlag().enabled = enabled;
        return new WellnessDtos.FlagView(enabled);
    }

    WellnessDtos.NutritionAccess flag(Long clientId) {
        ClientProfile client = profiles.clientProfile(clientId);
        return access(client);
    }

    @Transactional
    WellnessDtos.NutritionAccess changeFlag(Long clientId, Boolean enabled) {
        ClientProfile client = profiles.lockClient(clientId);
        client.nutritionEnabled = enabled;
        return access(client);
    }

    WellnessDtos.FlagView ownFlag(Actor actor) {
        return new WellnessDtos.FlagView(flag(actor.id()).enabled());
    }

    List<WellnessDtos.NutritionView> plans(Actor actor, Long clientId) {
        profiles.visibleClient(actor, clientId);
        requireFeature(profiles.clientProfile(clientId), isGloballyEnabled());
        if (actor.role() == Role.CLIENT) {
            LocalDate today = LocalDate.now(clock);
            return plans.findByClientIdAndStatusAndStartsOnLessThanEqualOrderByStartsOnDescIdDesc(
                            clientId, NutritionStatus.ACTIVE, today).stream()
                    .filter(plan -> plan.endsOn == null || !plan.endsOn.isBefore(today))
                    .map(WellnessDtos.NutritionView::of).toList();
        }
        return plans.findByClientIdOrderByStartsOnDescIdDesc(clientId)
                .stream().map(WellnessDtos.NutritionView::of).toList();
    }

    @Transactional
    WellnessDtos.NutritionView createPlan(Actor actor, Long clientId, WellnessDtos.NutritionInput input) {
        Account client = editableClient(actor, clientId);
        NutritionPlan plan = new NutritionPlan();
        plan.clientId = clientId;
        return savePlan(actor, client, plan, input);
    }

    @Transactional
    WellnessDtos.NutritionView updatePlan(Actor actor, Long id, WellnessDtos.NutritionInput input) {
        NutritionPlan plan = manageablePlan(actor, id);
        return savePlan(actor, profiles.account(plan.clientId), plan, input);
    }

    @Transactional
    void deletePlan(Actor actor, Long id) {
        plans.delete(manageablePlan(actor, id));
    }

    private Account editableClient(Actor actor, Long clientId) {
        ClientProfile client = profiles.lockClient(clientId);
        Account account = profiles.visibleClient(actor, clientId);
        requireFeature(client, lockFlag().enabled);
        return account;
    }

    private NutritionPlan manageablePlan(Actor actor, Long id) {
        NutritionPlan plan = plans.lockById(id).orElseThrow(() -> ApiErrors.notFound("Nutrition plan"));
        editableClient(actor, plan.clientId);
        if (actor.role() == Role.NUTRITIONIST && !actor.id().equals(plan.nutritionistId)) {
            throw ApiErrors.forbidden("The plan belongs to another nutritionist");
        }
        return plan;
    }

    private WellnessDtos.NutritionView savePlan(Actor actor, Account client, NutritionPlan plan, WellnessDtos.NutritionInput input) {
        if (input.endsOn() != null && input.endsOn().isBefore(input.startsOn())) {
            throw ApiErrors.badRequest("Plan end date must be on or after its start date");
        }
        plan.nutritionistId = resolveNutritionist(actor, client, plan, input.nutritionistId());
        plan.title = input.title().strip();
        plan.guidance = input.guidance().strip();
        if (input.mealSchedule() != null) plan.mealSchedule = input.mealSchedule().strip();
        if (input.allowedFoods() != null) plan.allowedFoods = input.allowedFoods().strip();
        if (input.restrictedFoods() != null) plan.restrictedFoods = input.restrictedFoods().strip();
        plan.startsOn = input.startsOn();
        plan.endsOn = input.endsOn();
        plan.status = input.status();
        return WellnessDtos.NutritionView.of(plans.save(plan));
    }

    private Long resolveNutritionist(Actor actor, Account client, NutritionPlan plan, Long requestedId) {
        if (actor.role() == Role.NUTRITIONIST) {
            if (requestedId != null && !actor.id().equals(requestedId)) {
                throw ApiErrors.forbidden("Nutritionists can assign plans only under their own account");
            }
            return actor.id();
        }
        Long nutritionistId = requestedId == null ? plan.nutritionistId : requestedId;
        if (nutritionistId == null) {
            throw ApiErrors.badRequest("A nutritionist must be specified");
        }
        Account nutritionist = profiles.account(nutritionistId);
        if (nutritionist.role.code != Role.NUTRITIONIST || !nutritionist.enabled
                || (client.branchId == null || !nutritionist.staffBranchIds().contains(client.branchId))) {
            throw ApiErrors.badRequest("The nutritionist must be active at the client's branch");
        }
        return nutritionist.id;
    }

    private void requireFeature(ClientProfile client, boolean global) {
        if (!nutritionEnabled(client, global)) {
            throw ApiErrors.forbidden("Nutrition plans are disabled for this client");
        }
    }

    private WellnessDtos.NutritionAccess access(ClientProfile client) {
        boolean global = isGloballyEnabled();
        return new WellnessDtos.NutritionAccess(global, Boolean.TRUE.equals(client.nutritionEnabled),
                nutritionEnabled(client, global), client.nutritionEnabled);
    }

    private boolean nutritionEnabled(ClientProfile client, boolean global) {
        return client.nutritionEnabled == null ? global : client.nutritionEnabled;
    }

    private boolean isGloballyEnabled() {
        return flags.findById(NUTRITION_FLAG).orElseThrow().enabled;
    }

    private FeatureFlag lockFlag() {
        return flags.lockByKey(NUTRITION_FLAG).orElseThrow();
    }
}
