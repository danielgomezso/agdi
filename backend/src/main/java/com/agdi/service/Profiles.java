package com.agdi.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.Period;
import java.util.List;
import com.agdi.dto.request.ProfileRequest;
import com.agdi.dto.response.ProfileResponse;
import com.agdi.exception.ApiErrors;
import com.agdi.model.entity.Account;
import com.agdi.model.entity.ClientProfile;
import com.agdi.model.enums.Role;
import com.agdi.repository.AccountRepository;
import com.agdi.repository.ClientProfileRepository;
import com.agdi.repository.MembershipPackageRepository;
import com.agdi.security.Actor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class Profiles {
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

    public ProfileResponse.Profile own(Actor actor) {
        return view(account(actor.id()));
    }

    public ProfileResponse.Profile client(Actor actor, Long clientId) {
        return view(visibleClient(actor, clientId));
    }

    public List<ProfileResponse.Profile> clients(Actor actor) {
        if (actor.role() == Role.ADMIN) {
            return clients.findAll().stream().map(client -> view(account(client.userId), client)).toList();
        }
        if (actor.branchIds().isEmpty()) {
            return List.of();
        }
        return accounts.findByBranchIdInAndRole_CodeOrderById(actor.branchIds(), Role.CLIENT)
                .stream().map(this::view).toList();
    }

    public List<ProfileResponse.RegistrationPackage> registrationPackages() {
        return packages.findByAvailableTrueOrderByName().stream().map(plan ->
                new ProfileResponse.RegistrationPackage(plan.id, plan.name, plan.description, plan.durationDays,
                        plan.price, plan.currencyCode)).toList();
    }

    @Transactional
    public ProfileResponse.Profile update(Actor actor, ProfileRequest.UpdateClient input) {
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
            case TRAINER, NUTRITIONIST -> account.branchId != null && actor.branchIds().contains(account.branchId);
        };
        if (account.role.code != Role.CLIENT || !allowed) {
            throw ApiErrors.notFound("Client");
        }
        return account;
    }

    ClientProfile clientProfile(Long id) {
        return clients.findById(id).orElseThrow(() -> ApiErrors.notFound("Client"));
    }

    public ClientProfile lockClient(Long id) {
        return clients.lockById(id).orElseThrow(() -> ApiErrors.notFound("Client"));
    }

    ProfileResponse.Profile view(Account account) {
        ClientProfile client = account.role.code == Role.CLIENT ? clientProfile(account.id) : null;
        return view(account, client);
    }

    ProfileResponse.Profile view(Account account, ClientProfile client) {
        LocalDate birthDate = client == null ? null : client.birthDate;
        Integer age = birthDate == null ? null : Period.between(birthDate, LocalDate.now(clock)).getYears();
        return new ProfileResponse.Profile(account.id, account.firstName, account.lastName, account.email,
                account.role.code, account.branchId, account.staffBranchIds(), birthDate, age, client == null ? null : client.joinedOn);
    }
}
