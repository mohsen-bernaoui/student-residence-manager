package io.github.mohsenbernaoui.residence.auth;

import io.github.mohsenbernaoui.residence.config.Problem;
import io.github.mohsenbernaoui.residence.config.SecurityConfig;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
class AuthController {

    /** There is no role here: everyone who signs up is a student. */
    record SignUp(@NotBlank @Email @Size(max = 160) String email, @NotBlank @Size(min = 8, max = 72) String password,
            @NotBlank @Size(max = 60) String firstName, @NotBlank @Size(max = 60) String lastName,
            @NotBlank String captchaId, @NotBlank String captcha) {
    }

    record SignIn(@NotBlank String email, @NotBlank String password) {
    }

    record Me(Long id, String email, String name, Role role) {

        static Me of(Account account) {
            return new Me(account.getId(), account.getEmail(), account.getName(), account.getRole());
        }
    }

    record Session(String token, Me user) {
    }

    private final AccountRepository accounts;
    private final PasswordEncoder passwords;
    private final JwtEncoder tokens;
    private final Captcha captcha;
    private final SignInLimit limit;
    private final Duration ttl;
    /** Compared against when the address is unknown, so both cases take as long. */
    private final String nobody;

    AuthController(AccountRepository accounts, PasswordEncoder passwords, JwtEncoder tokens, Captcha captcha,
            SignInLimit limit, @Value("${residence.jwt.ttl}") Duration ttl) {
        this.accounts = accounts;
        this.passwords = passwords;
        this.tokens = tokens;
        this.captcha = captcha;
        this.limit = limit;
        this.ttl = ttl;
        this.nobody = passwords.encode("nobody has this password");
    }

    @GetMapping("/api/auth/captcha")
    Captcha.Challenge challenge() {
        return captcha.issue();
    }

    @PostMapping("/api/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    Session register(@Valid @RequestBody SignUp request) {
        if (!captcha.solve(request.captchaId(), request.captcha())) {
            throw Problem.badRequest("The characters did not match the picture. Try the new one.");
        }
        String email = normal(request.email());
        if (accounts.findByEmail(email).isPresent()) {
            throw Problem.conflict("An account with this email already exists.");
        }
        return session(accounts.save(new Account(email, passwords.encode(request.password()), request.firstName(),
                request.lastName(), Role.STUDENT)));
    }

    @PostMapping("/api/auth/login")
    Session login(@Valid @RequestBody SignIn request) {
        String email = normal(request.email());
        if (limit.blocked(email)) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Too many wrong passwords. Wait a minute, then try again.");
        }
        Account account = accounts.findByEmail(email).orElse(null);
        String hash = account == null ? nobody : account.passwordHash();
        if (!passwords.matches(request.password(), hash) || account == null) {
            limit.failed(email);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Wrong email or password.");
        }
        limit.succeeded(email);
        return session(account);
    }

    @GetMapping("/api/me")
    Me me(@AuthenticationPrincipal Jwt jwt) {
        return accounts.findById(Long.valueOf(jwt.getSubject()))
                .map(Me::of)
                .orElseThrow(() -> Problem.notFound("Account"));
    }

    private Session session(Account account) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(SecurityConfig.ISSUER)
                .subject(account.getId().toString())
                .claim("role", account.getRole().name())
                .issuedAt(now)
                .expiresAt(now.plus(ttl))
                .build();
        String token = tokens.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
        return new Session(token, Me.of(account));
    }

    private static String normal(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }
}
