package com.agdi.service;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import com.agdi.dto.request.ProfileRequest;
import com.agdi.dto.response.ProfileResponse;
import com.agdi.exception.ApiErrors;
import com.agdi.model.entity.Account;
import com.agdi.model.entity.Branch;
import com.agdi.model.entity.ClientProfile;
import com.agdi.model.entity.MembershipPackage;
import com.agdi.model.enums.MembershipStatus;
import com.agdi.model.enums.OverdueOverride;
import com.agdi.model.enums.Role;
import com.agdi.repository.AccountRepository;
import com.agdi.repository.BranchRepository;
import com.agdi.repository.ClientProfileRepository;
import com.agdi.repository.MembershipPackageRepository;
import com.agdi.repository.RoleEntryRepository;
import com.agdi.security.SecurityConfiguration;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {
    private static final Duration TOKEN_LIFETIME = Duration.ofHours(1);

    private final AccountRepository accounts;
    private final RoleEntryRepository roles;
    private final BranchRepository branches;
    private final MembershipPackageRepository packages;
    private final ClientProfileRepository clients;
    private final Profiles profiles;
    private final PasswordEncoder passwords;
    private final JwtEncoder jwt;
    private final Clock clock;
    private final String unusedPasswordHash;

    AuthService(AccountRepository accounts, RoleEntryRepository roles, BranchRepository branches,
                MembershipPackageRepository packages, ClientProfileRepository clients, Profiles profiles,
                PasswordEncoder passwords, JwtEncoder jwt, Clock clock) {
        this.accounts = accounts;
        this.roles = roles;
        this.branches = branches;
        this.packages = packages;
        this.clients = clients;
        this.profiles = profiles;
        this.passwords = passwords;
        this.jwt = jwt;
        this.clock = clock;
        this.unusedPasswordHash = passwords.encode(UUID.randomUUID().toString());
    }

    @Transactional(readOnly = true)
    public ProfileResponse.Token login(ProfileRequest.Login input) {
        Account account = accounts.findByEmailIgnoreCase(input.email().strip()).orElse(null);
        boolean eligible = account != null && account.enabled && account.passwordHash != null;
        String hash = eligible ? account.passwordHash : unusedPasswordHash;
        if (passwordLength(input.password()) > 72 || !passwords.matches(input.password(), hash) || !eligible) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
        }
        return token(account);
    }

    @Transactional
    public ProfileResponse.Token register(ProfileRequest.Registration input) {
        return token(createClient(input));
    }

    @Transactional
    public ProfileResponse.Profile createClientProfile(ProfileRequest.Registration input) {
        return profiles.view(createClient(input));
    }

    @Transactional
    public ProfileResponse.Profile createStaff(ProfileRequest.StaffRegistration input) {
        if (input.role() != Role.TRAINER && input.role() != Role.NUTRITIONIST) {
            throw ApiErrors.badRequest("Staff role must be TRAINER or NUTRITIONIST");
        }
        Account account = newAccount(input.firstName(), input.lastName(), input.email(), input.password(), input.role());
        account.staffBranches.addAll(assignedBranches(input.branchIds()));
        return profiles.view(accounts.saveAndFlush(account));
    }

    @Transactional
    public void enableSeedAccount(String email, String password) {
        if (!password.isEmpty()) {
            accounts.findByEmailIgnoreCase(email).filter(account -> account.passwordHash == null)
                    .ifPresent(account -> account.passwordHash = encodePassword(password, 12));
        }
    }

    private Account createClient(ProfileRequest.Registration input) {
        LocalDate today = LocalDate.now(clock);
        if (!input.birthDate().isBefore(today)) {
            throw ApiErrors.badRequest("Birth date must be in the past");
        }
        MembershipPackage plan = packages.findById(input.packageId()).filter(candidate -> candidate.available)
                .orElseThrow(() -> ApiErrors.notFound("Available membership package"));
        if (!branches.existsById(input.branchId())) {
            throw ApiErrors.notFound("Branch");
        }
        Account account = newAccount(input.firstName(), input.lastName(), input.email(), input.password(), Role.CLIENT);
        account.branchId = input.branchId();
        accounts.saveAndFlush(account);
        ClientProfile client = new ClientProfile();
        client.userId = account.id;
        client.birthDate = input.birthDate();
        client.joinedOn = today;
        client.packageId = plan.id;
        client.membershipStatus = today.getDayOfMonth() >= 6 ? MembershipStatus.OVERDUE : MembershipStatus.ACTIVE;
        client.overdueOverride = OverdueOverride.AUTOMATIC;
        clients.save(client);
        return account;
    }

    List<Branch> assignedBranches(List<Long> ids) {
        return ids.stream().distinct().sorted()
                .map(id -> branches.lockById(id).orElseThrow(() -> ApiErrors.notFound("Branch"))).toList();
    }

    private Account newAccount(String firstName, String lastName, String email, String password, Role role) {
        String normalized = email.strip().toLowerCase(Locale.ROOT);
        if (accounts.existsByEmailIgnoreCase(normalized)) {
            throw ApiErrors.conflict("Email is already registered");
        }
        Account account = new Account();
        account.authSubject = UUID.randomUUID();
        account.role = roles.findByCode(role).orElseThrow();
        account.firstName = firstName.strip();
        account.lastName = lastName.strip();
        account.email = normalized;
        account.passwordHash = encodePassword(password, role == Role.CLIENT ? 8 : 12);
        account.enabled = true;
        return account;
    }

    private String encodePassword(String password, int minimumLength) {
        if (password.length() < minimumLength || passwordLength(password) > 72 || password.isBlank()) {
            throw ApiErrors.badRequest("Password must have at least " + minimumLength + " characters and at most 72 UTF-8 bytes");
        }
        return passwords.encode(password);
    }

    private int passwordLength(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length;
    }

    private ProfileResponse.Token token(Account account) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(SecurityConfiguration.JWT_ISSUER)
                .subject(account.authSubject.toString())
                .issuedAt(now)
                .expiresAt(now.plus(TOKEN_LIFETIME))
                .build();
        String value = jwt.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
        return new ProfileResponse.Token(value, "Bearer", TOKEN_LIFETIME.toSeconds(), account.role.code);
    }
}
