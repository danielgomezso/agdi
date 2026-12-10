package com.agdi;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class AdministrationService {
    private static final EnumSet<Role> STAFF_ROLES = EnumSet.of(Role.TRAINER, Role.NUTRITIONIST);
    private static final EnumSet<ReservationStatus> OCCUPIED =
            EnumSet.of(ReservationStatus.BOOKED, ReservationStatus.ATTENDED);

    private final AccountRepository accounts;
    private final ClientProfileRepository clients;
    private final AuthService auth;
    private final MembershipPackageRepository packages;
    private final StaffAttendanceRepository attendance;
    private final SubscriptionPaymentRepository payments;
    private final SlotReservationRepository reservations;
    private final BillingService billing;
    private final Clock clock;

    AdministrationService(AccountRepository accounts, ClientProfileRepository clients, AuthService auth,
                          MembershipPackageRepository packages, StaffAttendanceRepository attendance,
                          SubscriptionPaymentRepository payments, SlotReservationRepository reservations,
                          BillingService billing, Clock clock) {
        this.accounts = accounts;
        this.clients = clients;
        this.auth = auth;
        this.packages = packages;
        this.attendance = attendance;
        this.payments = payments;
        this.reservations = reservations;
        this.billing = billing;
        this.clock = clock;
    }

    List<Membership> memberships() {
        return membershipsOn(LocalDate.now(clock));
    }

    private List<Membership> membershipsOn(LocalDate date) {
        Map<Long, Account> members = accounts.findByRole_CodeInOrderById(List.of(Role.CLIENT)).stream()
                .filter(account -> account.enabled)
                .collect(Collectors.toMap(account -> account.id, account -> account));
        return clients.findAll().stream()
                .filter(client -> !client.joinedOn.isAfter(date) && members.containsKey(client.userId))
                .map(client -> new Membership(client.userId, members.get(client.userId).branchId,
                        client.packageId, billing.status(client, date)))
                .toList();
    }

    Report report(YearMonth month) {
        LocalDate today = LocalDate.now(clock);
        if (month.isAfter(YearMonth.from(today))) {
            throw ApiErrors.badRequest("Report month cannot be in the future");
        }
        LocalDate start = month.atDay(1);
        LocalDate end = month.atEndOfMonth();
        LocalDate cutoff = end.isBefore(today) ? end : today;
        Map<String, BigDecimal> income = new TreeMap<>();
        for (SubscriptionPayment payment : payments.findByPaymentStatusAndPaidOnBetween(PaymentStatus.PAID, start, cutoff)) {
            income.merge(payment.currencyCode, payment.amountDue, BigDecimal::add);
        }
        List<OccupiedSlot> occupied = reservations.findByReservedForBetweenAndStatusIn(start, end, OCCUPIED).stream()
                .map(slot -> new OccupiedSlot(slot.branchId, slot.reservedFor, slot.startsAt)).toList();
        return new Report(membershipsOn(cutoff), income, occupied);
    }

    List<Staff> staff() {
        return accounts.findByRole_CodeInOrderById(STAFF_ROLES).stream().map(Staff::of).toList();
    }

    @Transactional
    Staff updateStaff(Long id, AdministrationController.StaffUpdate input) {
        Account account = accounts.lockById(id).filter(item -> STAFF_ROLES.contains(item.role.code))
                .orElseThrow(() -> ApiErrors.notFound("Staff member"));
        List<Long> branchIds = input.branchIds().stream().distinct().sorted().toList();
        boolean changed = !branchIds.equals(account.staffBranchIds());
        if ((changed || !input.enabled()) && attendance.findByStaffIdAndCheckedOutAtIsNull(id).isPresent()) {
            throw ApiErrors.conflict("Close the open shift before changing the assignment or disabling the account");
        }
        if (changed) {
            List<Branch> assignedBranches = auth.assignedBranches(branchIds);
            account.staffBranches.clear();
            account.staffBranches.addAll(assignedBranches);
        }
        account.enabled = input.enabled();
        return Staff.of(account);
    }

    @Transactional
    ProfileDtos.RegistrationPackage updatePackage(Long id, AdministrationController.PackageUpdate input) {
        MembershipPackage plan = packages.findById(id).orElseThrow(() -> ApiErrors.notFound("Package"));
        plan.name = input.name().strip();
        plan.description = input.description().strip();
        plan.durationDays = input.durationDays();
        plan.price = input.price();
        return new ProfileDtos.RegistrationPackage(plan.id, plan.name, plan.description, plan.durationDays,
                plan.price, plan.currencyCode);
    }

    record Membership(Long clientId, Long branchId, Long packageId, MembershipStatus status) {}

    record OccupiedSlot(Long branchId, LocalDate date, LocalTime startsAt) {}

    record Report(List<Membership> memberships, Map<String, BigDecimal> income, List<OccupiedSlot> occupied) {}

    record Staff(Long id, String firstName, String lastName, String email, Role role, List<Long> branchIds, boolean enabled) {
        static Staff of(Account account) {
            return new Staff(account.id, account.firstName, account.lastName, account.email, account.role.code,
                    account.staffBranchIds(), account.enabled);
        }
    }
}
