package com.agdi;

import java.time.Clock;
import java.time.LocalDate;
import java.time.Period;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class Profiles {
    private final AccountRepository accounts;
    private final ClientProfileRepository clients;
    private final MembershipPackageRepository packages;
    private final Clock clock;

    Profiles(AccountRepository accounts, ClientProfileRepository clients, MembershipPackageRepository packages, Clock clock) {
        this.accounts = accounts;
        this.clients = clients;
        this.packages = packages;
        this.clock = clock;
    }

    ProfileDtos.Profile own(Actor actor) {
        return view(account(actor.id()));
    }

    ProfileDtos.Profile client(Actor actor, Long clientId) {
        return view(visibleClient(actor, clientId));
    }

    List<ProfileDtos.Profile> clients(Actor actor) {
        if (actor.role() == Role.ADMIN) {
            return clients.findAll().stream().map(client -> view(account(client.userId), client)).toList();
        }
        if (actor.branchId() == null) {
            return List.of();
        }
        return accounts.findByBranchIdAndRole_CodeOrderById(actor.branchId(), Role.CLIENT)
                .stream().map(this::view).toList();
    }

    List<ProfileDtos.RegistrationPackage> registrationPackages() {
        return packages.findByAvailableTrueOrderByName().stream().map(plan ->
                new ProfileDtos.RegistrationPackage(plan.id, plan.name, plan.description, plan.durationDays,
                        plan.price, plan.currencyCode)).toList();
    }

    @Transactional
    ProfileDtos.Profile update(Actor actor, ProfileDtos.UpdateClient input) {
        ClientProfile client = lockClient(actor.id());
        if (!input.birthDate().isBefore(client.joinedOn)) {
            throw ApiErrors.badRequest("Birth date must precede the joining date");
        }
        Account account = account(actor.id());
        account.firstName = input.firstName().strip();
        account.lastName = input.lastName().strip();
        client.birthDate = input.birthDate();
        return view(account, client);
    }

    Account account(Long id) {
        return accounts.findById(id).orElseThrow(() -> ApiErrors.notFound("Account"));
    }

    Account visibleClient(Actor actor, Long id) {
        Account account = account(id);
        boolean allowed = switch (actor.role()) {
            case ADMIN -> true;
            case CLIENT -> actor.id().equals(id);
            case TRAINER, NUTRITIONIST -> actor.branchId() != null && Objects.equals(actor.branchId(), account.branchId);
        };
        if (account.role.code != Role.CLIENT || !allowed) {
            throw ApiErrors.notFound("Client");
        }
        return account;
    }

    ClientProfile clientProfile(Long id) {
        return clients.findById(id).orElseThrow(() -> ApiErrors.notFound("Client"));
    }

    ClientProfile lockClient(Long id) {
        return clients.lockById(id).orElseThrow(() -> ApiErrors.notFound("Client"));
    }

    ProfileDtos.Profile view(Account account) {
        ClientProfile client = account.role.code == Role.CLIENT ? clientProfile(account.id) : null;
        return view(account, client);
    }

    ProfileDtos.Profile view(Account account, ClientProfile client) {
        LocalDate birthDate = client == null ? null : client.birthDate;
        Integer age = birthDate == null ? null : Period.between(birthDate, LocalDate.now(clock)).getYears();
        return new ProfileDtos.Profile(account.id, account.firstName, account.lastName, account.email,
                account.role.code, account.branchId, birthDate, age, client == null ? null : client.joinedOn);
    }
}
