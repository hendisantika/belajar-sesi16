package id.autochem.hacktiv8.ai.security;

import id.autochem.hacktiv8.ai.config.AppProperties;
import id.autochem.hacktiv8.ai.user.AppUser;
import id.autochem.hacktiv8.ai.user.Role;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 07.36
 */
/** Menerbitkan access token pendek berisi sub, company_id, roles, iss, aud, exp, jti. */
@Service
public class TokenService {

    private final JwtEncoder encoder;
    private final AppProperties.Security props;
    private final Clock clock;

    public TokenService(JwtKeyProvider keyProvider, AppProperties properties, Clock clock) {
        this.encoder = NimbusJwtEncoder.withSecretKey(keyProvider.key()).algorithm(MacAlgorithm.HS256).build();
        this.props = properties.security();
        this.clock = clock;
    }

    public IssuedToken issue(AppUser user) {
        Instant now = clock.instant();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .id(UUID.randomUUID().toString())
                .issuer(props.issuer())
                .audience(List.of(props.audience()))
                .subject(user.getUsername())
                .issuedAt(now)
                .expiresAt(now.plus(props.tokenTtl()))
                .claim(CurrentUser.CLAIM_COMPANY_ID, user.getCompanyId())
                .claim(CurrentUser.CLAIM_ROLES, user.getRoles().stream().map(Role::name).sorted().toList())
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new IssuedToken(token, props.tokenTtl().toSeconds());
    }

    public record IssuedToken(String value, long expiresInSeconds) {
    }
}
