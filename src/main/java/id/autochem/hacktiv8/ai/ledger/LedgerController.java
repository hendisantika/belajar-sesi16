package id.autochem.hacktiv8.ai.ledger;

import id.autochem.hacktiv8.ai.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 08.48
 */
@Tag(name = "3. GL & Trial Balance")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class LedgerController {

    private final LedgerService ledger;

    @Operation(summary = "Buku besar (GL) satu akun dengan saldo berjalan")
    @GetMapping("/ledger/{accountCode}")
    public GeneralLedger generalLedger(@PathVariable String accountCode,
                                       @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                       @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("Parameter from harus <= to");
        }
        return ledger.generalLedger(CurrentUser.get().companyId(), accountCode, from, to);
    }

    @Operation(summary = "Trial balance per tanggal (debit = kredit)")
    @GetMapping("/reports/trial-balance")
    public TrialBalance trialBalance(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate asOf) {
        return ledger.trialBalance(CurrentUser.get().companyId(), asOf);
    }
}
