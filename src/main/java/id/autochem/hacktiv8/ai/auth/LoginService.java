package id.autochem.hacktiv8.ai.auth;

import id.autochem.hacktiv8.ai.config.AppProperties;
import id.autochem.hacktiv8.ai.security.TokenService;
import id.autochem.hacktiv8.ai.user.AppUser;
import id.autochem.hacktiv8.ai.user.AppUserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 07.43
 */
/** Login dengan pesan error seragam, lockout sementara, dan waktu respons disamakan (dummy hash). */
@Service
public class LoginService {

    private static final Logger AUDIT = LoggerFactory.getLogger("SECURITY_AUDIT");

    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final AppProperties.Security props;
    private final Clock clock;
    private final String dummyHash;

    public LoginService(AppUserRepository users, PasswordEncoder passwordEncoder, TokenService tokenService,
                        AppProperties properties, Clock clock) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.props = properties.security();
        this.clock = clock;
        this.dummyHash = passwordEncoder.encode("dummy-password-untuk-menyamakan-waktu");
    }

    @Transactional(noRollbackFor = InvalidCredentialsException.class)
    public TokenResponse login(LoginRequest request) {
        Instant now = clock.instant();
        AppUser user = users.findByUsername(request.username()).orElse(null);
        if (user == null || !user.isEnabled() || user.isLocked(now)) {
            passwordEncoder.matches(request.password(), dummyHash);
            AUDIT.warn("LOGIN_FAILED username={} reason=unknown/disabled/locked", request.username());
            throw new InvalidCredentialsException();
        }
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            user.registerFailedLogin(props.maxFailedAttempts(), props.lockoutDuration(), now);
            AUDIT.warn("LOGIN_FAILED username={} reason=bad-password", user.getUsername());
            throw new InvalidCredentialsException();
        }
        user.registerSuccessfulLogin();
        TokenService.IssuedToken token = tokenService.issue(user);
        return new TokenResponse(token.value(), "Bearer", token.expiresInSeconds());
    }
}
