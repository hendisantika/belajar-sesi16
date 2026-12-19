package id.autochem.hacktiv8.ai.account;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 08.23
 */
public record AccountResponse(Long id, String code, String name, AccountType type, boolean active) {

    public static AccountResponse from(Account a) {
        return new AccountResponse(a.getId(), a.getCode(), a.getName(), a.getType(), a.isActive());
    }
}
