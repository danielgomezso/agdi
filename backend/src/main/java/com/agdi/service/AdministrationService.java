package com.agdi.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import com.agdi.dto.request.AdministrationRequest;
import com.agdi.dto.response.AdministrationResponse;
import com.agdi.dto.response.ProfileResponse;
import com.agdi.exception.ApiErrors;
import com.agdi.mapper.AdministrationMapper;
import com.agdi.model.entity.Account;
import com.agdi.model.entity.Branch;
import com.agdi.model.entity.MembershipPackage;
import com.agdi.model.entity.SubscriptionPayment;
import com.agdi.model.enums.PaymentStatus;
import com.agdi.model.enums.ReservationStatus;
import com.agdi.model.enums.Role;
import com.agdi.repository.AccountRepository;
import com.agdi.repository.ClientProfileRepository;
import com.agdi.repository.MembershipPackageRepository;
import com.agdi.repository.SlotReservationRepository;
import com.agdi.repository.StaffAttendanceRepository;
import com.agdi.repository.SubscriptionPaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AdministrationService {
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

    public List<AdministrationResponse.Membership> memberships() {
        return membershipsOn(LocalDate.now(clock));
    }

    private List<AdministrationResponse.Membership> membershipsOn(LocalDate date) {
        Map<Long, Account> members = accounts.findByRole_CodeInOrderById(List.of(Role.CLIENT)).stream()
                .filter(account -> account.enabled)
                .collect(Collectors.toMap(account -> account.id, account -> account));
        return clients.findAll().stream()
                .filter(client -> !client.joinedOn.isAfter(date) && members.containsKey(client.userId))
                .map(client -> new AdministrationResponse.Membership(client.userId, members.get(client.userId).branchId,
                        client.packageId, billing.status(client, date)))
                .toList();
    }

    public AdministrationResponse.Report report(YearMonth month) {
        LocalDate today = LocalDate.now(clock);
        if (month.isAfter(YearMonth.from(today))) {
            throw ApiErrors.badRequest("AdministrationResponse.Report month cannot be in the future");
        }
        LocalDate start = month.atDay(1);
        LocalDate end = month.atEndOfMonth();
        LocalDate cutoff = end.isBefore(today) ? end : today;
        Map<String, BigDecimal> income = new TreeMap<>();
        for (SubscriptionPayment payment : payments.findByPaymentStatusAndPaidOnBetween(PaymentStatus.PAID, start, cutoff)) {
            income.merge(payment.currencyCode, payment.amountDue, BigDecimal::add);
        }
        List<AdministrationResponse.OccupiedSlot> occupied = reservations.findByReservedForBetweenAndStatusIn(start, end, OCCUPIED).stream()
                .map(slot -> new AdministrationResponse.OccupiedSlot(slot.branchId, slot.reservedFor, slot.startsAt)).toList();
        return new AdministrationResponse.Report(membershipsOn(cutoff), income, occupied);
    }

    public List<AdministrationResponse.Staff> staff() {
        return accounts.findByRole_CodeInOrderById(STAFF_ROLES).stream().map(AdministrationMapper::toStaff).toList();
    }

    @Transactional
    public AdministrationResponse.Staff updateStaff(Long id, AdministrationRequest.StaffUpdate input) {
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
        return AdministrationMapper.toStaff(account);
    }

    @Transactional
    public ProfileResponse.RegistrationPackage updatePackage(Long id, AdministrationRequest.PackageUpdate input) {
        MembershipPackage plan = packages.findById(id).orElseThrow(() -> ApiErrors.notFound("Package"));
        plan.name = input.name().strip();
        plan.description = input.description().strip();
        plan.durationDays = input.durationDays();
        plan.price = input.price();
        return new ProfileResponse.RegistrationPackage(plan.id, plan.name, plan.description, plan.durationDays,
                plan.price, plan.currencyCode);
    }

}
