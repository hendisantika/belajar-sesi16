package id.autochem.hacktiv8.ai.account;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 08.21
 */
@Entity
@Table(name = "account")
@Getter
@NoArgsConstructor
public class Account {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long companyId;

    private String code;

    private String name;

    @Enumerated(EnumType.STRING)
    private AccountType type;

    private boolean active;

    public Account(Long companyId, String code, String name, AccountType type) {
        this.companyId = companyId;
        this.code = code;
        this.name = name;
        this.type = type;
        this.active = true;
    }
}
