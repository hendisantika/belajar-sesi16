package id.autochem.hacktiv8.ai.journal;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Created by IntelliJ IDEA.
 * Project : accounting-ai-service
 * User: hendisantika
 * Email: hendisantika@gmail.com
 * Telegram : @hendisantika34
 * Link : s.id/hendisantika
 * Date: 19/12/26
 * Time: 08.34
 */
public interface JournalRepository extends JpaRepository<Journal, Long> {

    /** Selalu difilter companyId dari token (anti-BOLA). EntityGraph menghindari N+1 saat memuat baris. */
    @EntityGraph(attributePaths = {"lines", "lines.account"})
    Optional<Journal> findByIdAndCompanyId(Long id, Long companyId);

    /** Row lock saat approve/posting: dua request posting bersamaan tidak bisa mem-posting ganda. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select j from Journal j where j.id = :id and j.companyId = :companyId")
    Optional<Journal> lockByIdAndCompanyId(Long id, Long companyId);

    /** Bulk posting closing: hanya jurnal APPROVED milik company token, dikunci agar tidak diposting paralel. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select j from Journal j
            where j.companyId = :companyId and j.status = :status and j.entryDate between :from and :to
            order by j.entryDate, j.id""")
    List<Journal> lockByStatusInRange(Long companyId, JournalStatus status, LocalDate from, LocalDate to);

    Optional<Journal> findByCompanyIdAndIdempotencyKey(Long companyId, String idempotencyKey);

    @EntityGraph(attributePaths = {"lines", "lines.account"})
    List<Journal> findByCompanyIdAndEntryDateBetweenOrderByEntryDateAscIdAsc(Long companyId, LocalDate from,
                                                                              LocalDate to);

    long countByCompanyIdAndJournalNoStartingWith(Long companyId, String prefix);
}
