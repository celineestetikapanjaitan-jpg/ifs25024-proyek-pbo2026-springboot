package org.delcom.ifs25024springbootcodebuddy.adapter.repository;

import org.delcom.ifs25024springbootcodebuddy.domain.entity.AiReviewResult;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.CodeReview;
import org.delcom.ifs25024springbootcodebuddy.domain.repository.ICodeReviewRepository;

import java.util.List;

/**
 * Implementasi in-memory repository review kode, dipakai pada unit test.
 * Data hilang saat aplikasi berhenti; runtime memakai {@link JdbcCodeReviewRepository}.
 */
public class CodeReviewRepository extends InMemoryRepository<CodeReview, Integer>
        implements ICodeReviewRepository {

    private int idCounter = 0;

    public CodeReviewRepository() {
        super(CodeReview::getId);
    }

    @Override
    public CodeReview save(int userId, String title, String language, String sourceCode, AiReviewResult result) {
        return save(new CodeReview(++idCounter, userId, title, language, sourceCode, result));
    }

    @Override
    public List<CodeReview> findByUserId(int userId) {
        return findBy(r -> r.getUserId() == userId);
    }
}
