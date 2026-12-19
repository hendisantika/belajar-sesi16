package id.autochem.hacktiv8.ai.auth;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 07.42
 */
/** Pesan seragam: tidak membedakan username salah, password salah, atau akun terkunci. */
public class InvalidCredentialsException extends RuntimeException {

    public static final String MESSAGE = "Username atau password salah";

    public InvalidCredentialsException() {
        super(MESSAGE);
    }
}
