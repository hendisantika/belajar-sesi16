package id.autochem.hacktiv8.ai.account;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 08.20
 */
public enum AccountType {
    ASSET, LIABILITY, EQUITY, REVENUE, EXPENSE;

    /** Saldo normal debit untuk aset &amp; beban; kredit untuk kewajiban, ekuitas, pendapatan. */
    public boolean debitNormal() {
        return this == ASSET || this == EXPENSE;
    }
}
