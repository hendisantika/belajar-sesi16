package id.autochem.hacktiv8.ai.review;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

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
 * Time: 10.04
 */
public interface CodeChangeReviewRepository extends JpaRepository<CodeChangeReview, Long> {

    @EntityGraph(attributePaths = "suggestions")
    Optional<CodeChangeReview> findByIdAndCompanyId(Long id, Long companyId);

    List<CodeChangeReview> findTop50ByCompanyIdOrderByIdDesc(Long companyId);
}
