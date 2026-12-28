package in.finvault;

import java.time.Instant;
import java.util.Locale;
import java.nio.charset.StandardCharsets;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@RestController
@RequestMapping("/api")
class AuthController {
    private final Customers customers;
    private final Accounts accounts;
    private final BCryptPasswordEncoder passwords;
    private final JwtEncoder encoder;
    private final String dummy;

    AuthController(Customers customers, Accounts accounts, BCryptPasswordEncoder passwords, JwtEncoder encoder) {
        this.customers = customers;
        this.accounts = accounts;
        this.passwords = passwords;
        this.encoder = encoder;
        dummy = passwords.encode("invalid-user");
    }

    record Signup(@NotBlank @Size(max=80) String name, @NotBlank @Email @Size(max=200) String email,
                  @NotBlank @Size(min=10,max=72) String password) {}
    record Login(@NotBlank @Email @Size(max=200) String email, @NotBlank @Size(max=72) String password) {}
    record Session(String token, String name, Long customerId) {}

    @Transactional
    @PostMapping("/customers")
    public Session register(@Valid @RequestBody Signup input) {
        checkLength(input.password());
        Customer customer = new Customer(input.name().trim(), input.email().toLowerCase(Locale.ROOT));
        customer.setHash(passwords.encode(input.password()));
        customers.save(customer);
        accounts.save(new Account(customer));
        return session(customer);
    }

    @PostMapping("/auth/login")
    public Session login(@Valid @RequestBody Login input) {
        checkLength(input.password());
        var customer = customers.findByEmail(input.email().toLowerCase(Locale.ROOT)).orElse(null);
        String hash = customer == null ? null : customer.hash();
        if (!passwords.matches(input.password(), hash == null ? dummy : hash) || hash == null)
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        return session(customer);
    }

    private void checkLength(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72)
            throw new IllegalArgumentException("Password exceeds 72 bytes");
    }

    private Session session(Customer customer) {
        Instant now = Instant.now();
        var claims = JwtClaimsSet.builder().issuer("finvault").subject(customer.id.toString())
            .issuedAt(now).expiresAt(now.plusSeconds(1800)).build();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        return new Session(encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue(),
            customer.name, customer.id);
    }
}
