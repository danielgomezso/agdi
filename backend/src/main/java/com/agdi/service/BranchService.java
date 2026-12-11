package com.agdi.service;

import java.net.URI;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import com.agdi.dto.Schedule;
import com.agdi.dto.request.BranchRequest;
import com.agdi.dto.response.BranchResponse;
import com.agdi.exception.ApiErrors;
import com.agdi.mapper.BranchMapper;
import com.agdi.model.entity.Branch;
import com.agdi.model.entity.BranchSchedule;
import com.agdi.model.entity.ClientProfile;
import com.agdi.model.entity.SlotReservation;
import com.agdi.model.enums.BranchStatus;
import com.agdi.model.enums.ReservationStatus;
import com.agdi.repository.BranchRepository;
import com.agdi.repository.BranchScheduleRepository;
import com.agdi.repository.SlotReservationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class BranchService {
    private static final int SLOT_MINUTES = 60;
    private static final EnumSet<ReservationStatus> OCCUPIED = EnumSet.of(ReservationStatus.BOOKED, ReservationStatus.ATTENDED);

    private final BranchRepository branches;
    private final BranchScheduleRepository schedules;
    private final SlotReservationRepository reservations;
    private final Profiles profiles;
    private final BillingService billing;
    private final Clock clock;

    BranchService(BranchRepository branches, BranchScheduleRepository schedules, SlotReservationRepository reservations,
                  Profiles profiles, BillingService billing, Clock clock) {
        this.branches = branches;
        this.schedules = schedules;
        this.reservations = reservations;
        this.profiles = profiles;
        this.billing = billing;
        this.clock = clock;
    }

    public List<BranchResponse.BranchView> branches() {
        return branches.findAllByOrderByName().stream().map(branch -> view(branch, schedules(branch.id))).toList();
    }

    @Transactional
    public BranchResponse.BranchView changeClosure(Long branchId, boolean closed) {
        Branch branch = lockBranch(branchId);
        branch.exceptionallyClosed = closed;
        return view(branch, schedules(branch.id));
    }

    @Transactional
    public BranchResponse.BranchView changeAvailability(Long branchId, BranchRequest.Availability input) {
        Branch branch = lockBranch(branchId);
        return changeAvailability(branch, input);
    }

    @Transactional
    public BranchResponse.BranchView saveBranch(Long id, BranchRequest.Details input) {
        String zone = input.timeZone().strip();
        if (!ZoneId.getAvailableZoneIds().contains(zone)) {
            throw ApiErrors.badRequest("Unknown time zone");
        }
        Branch branch = id == null ? new Branch() : lockBranch(id);
        branch.name = input.name().strip();
        branch.address = input.address().strip();
        branch.phone = input.phone().strip();
        branch.timeZone = zone;
        branch.mapsUrl = mapsUrl(input.mapsUrl());
        branch.exceptionallyClosed = input.exceptionallyClosed();
        if (id == null) {
            branch.slotCapacity = input.availability().slotCapacity();
            branches.saveAndFlush(branch);
        }
        return changeAvailability(branch, input.availability());
    }

    @Transactional
    public void deleteBranch(Long id) {
        Branch branch = lockBranch(id);
        schedules.deleteByBranchId(id);
        schedules.flush();
        branches.delete(branch);
        branches.flush();
    }

    private String mapsUrl(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            URI url = URI.create(value.strip());
            String host = url.getHost();
            String path = url.getPath();
            if ("https".equalsIgnoreCase(url.getScheme()) && host != null && url.getUserInfo() == null
                    && (host.equalsIgnoreCase("maps.app.goo.gl")
                    || (List.of("www.google.com", "google.com").contains(host.toLowerCase(java.util.Locale.ROOT))
                    && ("/maps".equals(path) || path.startsWith("/maps/"))))) {
                return url.toString();
            }
        } catch (IllegalArgumentException ignored) {
            throw ApiErrors.badRequest("Invalid Google Maps link");
        }
        throw ApiErrors.badRequest("Invalid Google Maps link");
    }

    private BranchResponse.BranchView changeAvailability(Branch branch, BranchRequest.Availability input) {
        Long branchId = branch.id;
        List<Schedule> updated = input.schedules().stream()
                .sorted(Comparator.comparing(Schedule::isoDayOfWeek).thenComparing(Schedule::opensAt))
                .toList();
        validateSchedules(updated);
        ZonedDateTime now = currentTime(branch);
        List<SlotReservation> upcoming = reservations.findByBranchIdAndReservedForGreaterThanEqualAndStatus(
                        branchId, now.toLocalDate(), ReservationStatus.BOOKED).stream()
                .filter(reservation -> isFuture(reservation.reservedFor, reservation.startsAt, now)).toList();
        if (upcoming.stream().anyMatch(reservation -> !isSlot(updated, reservation.reservedFor, reservation.startsAt))
                || countSlots(upcoming).values().stream().anyMatch(count -> count > input.slotCapacity())) {
            throw ApiErrors.conflict("Availability conflicts with existing bookings");
        }

        schedules.deleteByBranchId(branchId);
        schedules.flush();
        for (Schedule definition : updated) {
            BranchSchedule schedule = new BranchSchedule();
            schedule.branchId = branchId;
            schedule.isoDayOfWeek = definition.isoDayOfWeek();
            schedule.opensAt = definition.opensAt();
            schedule.closesAt = definition.closesAt();
            schedules.save(schedule);
        }
        branch.slotCapacity = input.slotCapacity();
        return view(branch, updated);
    }

    public BranchResponse.Week week(Long branchId, LocalDate weekOf) {
        Branch branch = branch(branchId);
        ZonedDateTime now = currentTime(branch);
        LocalDate monday = (weekOf == null ? now.toLocalDate() : weekOf)
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate sunday = monday.plusDays(6);
        if (branch.exceptionallyClosed || sunday.isBefore(now.toLocalDate())) {
            return new BranchResponse.Week(branchId, monday, sunday, List.of());
        }

        List<Schedule> timetable = schedules(branchId);
        Map<SlotKey, Long> occupied = countSlots(reservations.findByBranchIdAndReservedForBetweenAndStatusIn(branchId, monday, sunday, OCCUPIED));
        List<BranchResponse.Slot> slots = new ArrayList<>();
        for (LocalDate date = monday; !date.isAfter(sunday); date = date.plusDays(1)) {
            for (Schedule schedule : timetable) {
                if (isScheduledFor(schedule, date)) {
                    addSlots(slots, occupied, branch.slotCapacity, date, schedule, now);
                }
            }
        }
        return new BranchResponse.Week(branchId, monday, sunday, slots);
    }

    @Transactional
    public BranchResponse.Reservation book(Long clientId, BranchRequest.Booking input) {
        ClientProfile client = profiles.lockClient(clientId);
        if (billing.restricted(client)) {
            throw ApiErrors.forbidden("Membership restrictions prevent booking");
        }
        Branch branch = lockBranch(input.branchId());
        LocalDate date = input.date();
        LocalTime startsAt = input.startsAt();
        if (branch.exceptionallyClosed || !isFuture(date, startsAt, currentTime(branch))
                || !isSlot(schedules(branch.id), date, startsAt)) {
            throw ApiErrors.conflict("The slot is unavailable");
        }
        LocalTime endsAt = startsAt.plusMinutes(SLOT_MINUTES);
        List<SlotReservation> daily = reservations.findByBranchIdAndReservedForBetweenAndStatusIn(branch.id, date, date, OCCUPIED);
        long occupied = daily.stream().filter(reservation -> reservation.startsAt.equals(startsAt)).count();
        if (occupied >= branch.slotCapacity) {
            throw ApiErrors.conflict("The slot is full");
        }
        if (reservations.existsByClientIdAndReservedForAndStatusInAndStartsAtLessThanAndEndsAtGreaterThan(
                clientId, date, OCCUPIED, endsAt, startsAt)) {
            throw ApiErrors.conflict("The client already has an overlapping reservation");
        }
        SlotReservation reservation = reservations.findByClientIdAndBranchIdAndReservedForAndStartsAt(
                clientId, branch.id, date, startsAt).orElseGet(SlotReservation::new);
        if (reservation.id != null && reservation.status != ReservationStatus.CANCELLED) {
            throw ApiErrors.conflict("The reservation already exists");
        }

        reservation.clientId = clientId;
        reservation.branchId = branch.id;
        reservation.reservedFor = date;
        reservation.startsAt = startsAt;
        reservation.endsAt = endsAt;
        reservation.status = ReservationStatus.BOOKED;
        return BranchMapper.toReservation(reservations.save(reservation));
    }

    public List<BranchResponse.Reservation> ownReservations(Long clientId) {
        return reservations.findByClientIdOrderByReservedForDescStartsAtDesc(clientId)
                .stream().map(BranchMapper::toReservation).toList();
    }

    @Transactional
    public void cancel(Long clientId, Long reservationId) {
        profiles.lockClient(clientId);
        SlotReservation reservation = reservations.findById(reservationId)
                .filter(item -> item.clientId.equals(clientId)).orElseThrow(() -> ApiErrors.notFound("Reservation"));
        Branch branch = lockBranch(reservation.branchId);
        if (reservation.status == ReservationStatus.CANCELLED) {
            return;
        }
        if (reservation.status != ReservationStatus.BOOKED
                || !isFuture(reservation.reservedFor, reservation.startsAt, currentTime(branch))) {
            throw ApiErrors.conflict("Only future bookings can be cancelled");
        }
        reservation.status = ReservationStatus.CANCELLED;
    }

    private Branch branch(Long branchId) {
        return branches.findById(branchId).orElseThrow(() -> ApiErrors.notFound("Branch"));
    }

    private Branch lockBranch(Long branchId) {
        return branches.lockById(branchId).orElseThrow(() -> ApiErrors.notFound("Branch"));
    }

    private List<Schedule> schedules(Long branchId) {
        return schedules.findByBranchIdOrderByIsoDayOfWeekAscOpensAtAsc(branchId).stream().map(BranchMapper::toSchedule).toList();
    }

    private BranchResponse.BranchView view(Branch branch, List<Schedule> timetable) {
        ZonedDateTime now = currentTime(branch);
        LocalTime time = now.toLocalTime();
        boolean open = !branch.exceptionallyClosed && timetable.stream().anyMatch(schedule ->
                isScheduledFor(schedule, now.toLocalDate()) && !time.isBefore(schedule.opensAt()) && time.isBefore(schedule.closesAt()));
        return new BranchResponse.BranchView(branch.id, branch.name, branch.address, branch.phone, branch.timeZone,
                open ? BranchStatus.OPEN : BranchStatus.CLOSED, branch.exceptionallyClosed, branch.slotCapacity,
                timetable, branch.mapsUrl);
    }

    private ZonedDateTime currentTime(Branch branch) {
        return ZonedDateTime.ofInstant(clock.instant(), ZoneId.of(branch.timeZone));
    }

    private boolean isFuture(LocalDate date, LocalTime time, ZonedDateTime now) {
        return date.atTime(time).atZone(now.getZone()).isAfter(now);
    }

    private boolean isScheduledFor(Schedule schedule, LocalDate date) {
        return schedule.isoDayOfWeek() == date.getDayOfWeek().getValue();
    }

    private boolean isSlot(List<Schedule> timetable, LocalDate date, LocalTime startsAt) {
        return timetable.stream().filter(schedule -> isScheduledFor(schedule, date)).anyMatch(schedule -> {
            long minutesFromOpen = Duration.between(schedule.opensAt(), startsAt).toMinutes();
            return minutesFromOpen >= 0 && minutesFromOpen % SLOT_MINUTES == 0
                    && schedule.opensAt().plusMinutes(minutesFromOpen).equals(startsAt)
                    && Duration.between(startsAt, schedule.closesAt()).toMinutes() >= SLOT_MINUTES;
        });
    }

    private void addSlots(List<BranchResponse.Slot> slots, Map<SlotKey, Long> occupied, int capacity,
                          LocalDate date, Schedule schedule, ZonedDateTime now) {
        for (LocalTime start = schedule.opensAt(); Duration.between(start, schedule.closesAt()).toMinutes() >= SLOT_MINUTES;
             start = start.plusMinutes(SLOT_MINUTES)) {
            if (isFuture(date, start, now)) {
                int count = occupied.getOrDefault(new SlotKey(date, start), 0L).intValue();
                slots.add(new BranchResponse.Slot(date, start, start.plusMinutes(SLOT_MINUTES), capacity, Math.max(capacity - count, 0)));
            }
        }
    }

    private void validateSchedules(List<Schedule> timetable) {
        Schedule previous = null;
        for (Schedule schedule : timetable) {
            if (!schedule.opensAt().isBefore(schedule.closesAt())
                    || schedule.opensAt().getNano() != 0 || schedule.closesAt().getNano() != 0
                    || (previous != null && previous.isoDayOfWeek().equals(schedule.isoDayOfWeek())
                    && previous.closesAt().isAfter(schedule.opensAt()))) {
                throw ApiErrors.badRequest("Schedules must have valid, non-overlapping hours");
            }
            previous = schedule;
        }
    }

    private Map<SlotKey, Long> countSlots(List<SlotReservation> booked) {
        return booked.stream().collect(Collectors.groupingBy(
                reservation -> new SlotKey(reservation.reservedFor, reservation.startsAt), Collectors.counting()));
    }

    private record SlotKey(LocalDate date, LocalTime start) {}
}
