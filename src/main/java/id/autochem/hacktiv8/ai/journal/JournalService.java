package id.autochem.hacktiv8.ai.journal;

import id.autochem.hacktiv8.ai.account.Account;
import id.autochem.hacktiv8.ai.account.AccountRepository;
import id.autochem.hacktiv8.ai.common.BusinessRuleException;
import id.autochem.hacktiv8.ai.common.ResourceNotFoundException;
import id.autochem.hacktiv8.ai.period.PeriodService;
import id.autochem.hacktiv8.ai.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 08.39
 */
@Service
@RequiredArgsConstructor
public class JournalService {

    private final JournalRepository journals;
    private final AccountRepository accounts;
    private final PeriodService periodService;
    private final Clock clock;

    /** Semua method publik mengembalikan DTO yang dibentuk DI DALAM transaksi (open-in-view dimatikan). */
    @Transactional
    public JournalResponse createDraft(CurrentUser user, CreateJournalRequest request) {
        periodService.assertOpen(user.companyId(), request.entryDate());
        Journal journal = new Journal(user.companyId(), nextNumber(user.companyId(), request.entryDate()),
                request.entryDate(), request.description().strip(), JournalSource.MANUAL, user.username());
        for (JournalLineRequest line : request.lines()) {
            journal.addLine(account(user.companyId(), line.accountCode()), line.description(), line.debit(),
                    line.credit());
        }
        return JournalResponse.from(journals.save(journal));
    }

    /**
     * Draft dari sumber lain (mis. ekstraksi faktur AI). Tetap DRAFT, temuan validasi disimpan agar terlihat
     * oleh reviewer manusia; tidak ada jalur auto-approve / auto-posting.
     */
    @Transactional
    public Journal createSystemDraft(Long companyId, String createdBy, LocalDate date, String description,
                                     JournalSource source, List<DraftLine> lines, List<String> issues) {
        Journal journal = new Journal(companyId, nextNumber(companyId, date), date, description, source, createdBy);
        for (DraftLine l : lines) {
            journal.addLine(account(companyId, l.accountCode()), l.description(), l.debit(), l.credit());
        }
        journal.markReviewIssues(issues);
        return journals.save(journal);
    }

    @Transactional(readOnly = true)
    public JournalResponse get(CurrentUser user, Long id) {
        return journals.findByIdAndCompanyId(id, user.companyId()).map(JournalResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Jurnal tidak ditemukan"));
    }

    @Transactional(readOnly = true)
    public List<JournalResponse> list(Long companyId, YearMonth period) {
        return journals.findByCompanyIdAndEntryDateBetweenOrderByEntryDateAscIdAsc(companyId, period.atDay(1),
                period.atEndOfMonth()).stream().map(JournalResponse::from).toList();
    }

    @Transactional
    public JournalResponse approve(CurrentUser user, Long id) {
        Journal journal = journals.lockByIdAndCompanyId(id, user.companyId())
                .orElseThrow(() -> new ResourceNotFoundException("Jurnal tidak ditemukan"));
        periodService.assertOpen(user.companyId(), journal.getEntryDate());
        journal.approve(user.username(), clock.instant());
        return JournalResponse.from(journal);
    }

    /**
     * Posting idempotent: request ulang (retry jaringan / klik ganda) dengan Idempotency-Key yang sama atau
     * pada jurnal yang sudah POSTED tidak membuat posting ganda.
     */
    @Transactional
    public JournalResponse post(CurrentUser user, Long id, String idempotencyKey) {
        if (idempotencyKey != null) {
            journals.findByCompanyIdAndIdempotencyKey(user.companyId(), idempotencyKey)
                    .filter(other -> !other.getId().equals(id))
                    .ifPresent(other -> {
                        throw new BusinessRuleException("Idempotency-Key sudah dipakai untuk jurnal lain");
                    });
        }
        Journal journal = journals.lockByIdAndCompanyId(id, user.companyId())
                .orElseThrow(() -> new ResourceNotFoundException("Jurnal tidak ditemukan"));
        if (journal.getStatus() != JournalStatus.POSTED) {
            periodService.assertOpen(user.companyId(), journal.getEntryDate());
        }
        journal.post(user.username(), idempotencyKey, clock.instant());
        return JournalResponse.from(journal);
    }

    /**
     * Bulk posting jurnal APPROVED satu periode (closing). Satu transaksi: gagal di tengah = rollback semua.
     * Idempoten: jurnal yang sudah POSTED tidak ikut terambil, panggilan ulang menghasilkan 0.
     * Dibuat berbantuan AI lokal dan melalui HITL review (lihat docs/change-review-evidence.md).
     */
    @Transactional
    public int postApproved(CurrentUser user, YearMonth period) {
        periodService.assertOpen(user.companyId(), period.atDay(1));
        List<Journal> approved = journals.lockByStatusInRange(user.companyId(), JournalStatus.APPROVED,
                period.atDay(1), period.atEndOfMonth());
        int posted = 0;
        for (Journal journal : approved) {
            periodService.assertOpen(user.companyId(), journal.getEntryDate());
            if (journal.post(user.username(), null, clock.instant())) {
                posted++;
            }
        }
        return posted;
    }

    private Account account(Long companyId, String code) {
        Account account = accounts.findByCompanyIdAndCode(companyId, code)
                .orElseThrow(() -> new BusinessRuleException("Akun " + code + " tidak ada di COA"));
        if (!account.isActive()) {
            throw new BusinessRuleException("Akun " + code + " tidak aktif");
        }
        return account;
    }

    private String nextNumber(Long companyId, LocalDate date) {
        String prefix = "JV-" + YearMonth.from(date) + "-";
        long seq = journals.countByCompanyIdAndJournalNoStartingWith(companyId, prefix) + 1;
        return prefix + String.format("%04d", seq);
    }

    public record DraftLine(String accountCode, String description, BigDecimal debit, BigDecimal credit) {
    }
}
