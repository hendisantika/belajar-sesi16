package id.autochem.hacktiv8.ai.account;

import id.autochem.hacktiv8.ai.common.BusinessRuleException;
import id.autochem.hacktiv8.ai.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 08.25
 */
@Tag(name = "1. COA")
@RestController
@RequestMapping("/api/v1/accounts")
@RequiredArgsConstructor
public class AccountController {

    private final AccountRepository accounts;

    @Operation(summary = "Daftar akun (COA) perusahaan dari token")
    @GetMapping
    public List<AccountResponse> list() {
        return accounts.findByCompanyIdOrderByCode(CurrentUser.get().companyId()).stream()
                .map(AccountResponse::from).toList();
    }

    @Operation(summary = "Buat akun baru (ACCOUNTANT / ADMIN)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ACCOUNTANT','ADMIN')")
    @Transactional
    public AccountResponse create(@Valid @RequestBody CreateAccountRequest request) {
        Long companyId = CurrentUser.get().companyId();
        if (accounts.existsByCompanyIdAndCode(companyId, request.code())) {
            throw new BusinessRuleException("Kode akun " + request.code() + " sudah dipakai");
        }
        return AccountResponse.from(accounts.save(
                new Account(companyId, request.code(), request.name().strip(), request.type())));
    }
}
