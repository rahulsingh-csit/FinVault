package in.finvault;

import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import com.nimbusds.jose.jwk.source.ImmutableSecret;

@Configuration
class SecurityConfig {
    @Bean SecretKeySpec signingKey() {
        String value = System.getenv("JWT_SECRET");
        byte[] key = new byte[32];
        if (value == null) new SecureRandom().nextBytes(key);
        else key = Base64.getDecoder().decode(value);
        if (key.length != 32) throw new IllegalArgumentException("JWT_SECRET must decode to 32 bytes");
        return new SecretKeySpec(key, "HmacSHA256");
    }
    @Bean JwtEncoder encoder(SecretKeySpec key) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(key));
    }
    @Bean JwtDecoder decoder(SecretKeySpec key) {
        var decoder = NimbusJwtDecoder.withSecretKey(key).build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer("finvault"));
        return decoder;
    }
    @Bean BCryptPasswordEncoder passwords() { return new BCryptPasswordEncoder(12); }

    @Bean SecurityFilterChain security(HttpSecurity http) throws Exception {
        // Only explicit Authorization headers authenticate requests. No session cookies.
        return http.csrf(c -> c.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a -> a
                .requestMatchers("/", "/index.html", "/app.js", "/style.css", "/error",
                    "/api/auth/login", "/api/customers", "/swagger-ui/**", "/swagger-ui.html",
                    "/v3/api-docs/**").permitAll()
                .anyRequest().authenticated())
            .oauth2ResourceServer(o -> o.jwt(j -> {})).build();
    }
}
