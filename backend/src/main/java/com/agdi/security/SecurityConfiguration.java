package com.agdi.security;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.ZoneId;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import com.agdi.model.entity.Account;
import com.agdi.model.enums.OverdueOverride;
import com.agdi.model.enums.Role;
import com.agdi.repository.AccountRepository;
import com.agdi.repository.ClientProfileRepository;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableMethodSecurity
@EnableScheduling
public class SecurityConfiguration {
    public static final String JWT_ISSUER = "agdi-backend";

    @Bean
    @Order(1)
    @Profile("h2-console")
    SecurityFilterChain consoleSecurity(HttpSecurity http) {
        return http.securityMatcher("/h2-console", "/h2-console/**")
                .authorizeHttpRequests(requests -> requests.anyRequest().permitAll())
                .csrf(csrf -> csrf.disable())
                .headers(headers -> headers.frameOptions(frames -> frames.sameOrigin()))
                .build();
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, AccountRepository accounts, ClientProfileRepository clients, JwtDecoder decoder) {
        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers(HttpMethod.GET, "/api/status", "/api/landing", "/api/branches",
                                "/api/auth/registration-packages").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/register").permitAll()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/profile", "/api/billing").authenticated()
                        .requestMatchers("/api/**").access((authentication, context) -> {
                            Object principal = authentication.get().getPrincipal();
                            return new AuthorizationDecision(principal instanceof Actor actor &&
                                    (actor.role() != Role.CLIENT || !clients.existsByUserIdAndOverdueOverride(actor.id(), OverdueOverride.ENFORCED)));
                        })
                        .anyRequest().denyAll())
                .oauth2ResourceServer(resource -> resource.jwt(jwt -> jwt.decoder(decoder)
                        .jwtAuthenticationConverter(token -> {
                            Account account = accounts.findByAuthSubject(UUID.fromString(token.getSubject()))
                                    .filter(user -> user.enabled && user.passwordHash != null)
                                    .orElseThrow(() -> new InvalidBearerTokenException("Account is unavailable"));
                            Actor actor = new Actor(account.id, account.role.code, account.staffBranchIds());
                            return UsernamePasswordAuthenticationToken.authenticated(actor, null,
                                    List.of(new SimpleGrantedAuthority("ROLE_" + actor.role().name())));
                        })))
                .build();
    }

    @Bean
    SecretKey jwtKey(@Value("${agdi.jwt.secret:}") String configuredSecret) {
        byte[] key;
        if (configuredSecret.isBlank()) {
            key = new byte[32];
            new SecureRandom().nextBytes(key);
        } else {
            key = Base64.getDecoder().decode(configuredSecret);
            if (key.length < 32) {
                throw new IllegalArgumentException("AGDI JWT secret must contain at least 32 bytes");
            }
        }
        return new SecretKeySpec(key, "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey key) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(key));
    }

    @Bean
    JwtDecoder jwtDecoder(SecretKey key) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(JwtValidators.createDefaultWithIssuer(JWT_ISSUER),
                token -> {
                    String subject = token.getSubject();
                    try {
                        if (subject != null && token.getExpiresAt() != null && UUID.fromString(subject) != null) {
                            return OAuth2TokenValidatorResult.success();
                        }
                    } catch (IllegalArgumentException ignored) {
                    }
                    return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Invalid token claims", null));
                }));
        return decoder;
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    Clock businessClock(@Value("${agdi.business-zone}") String zone) {
        return Clock.system(ZoneId.of(zone));
    }
}
