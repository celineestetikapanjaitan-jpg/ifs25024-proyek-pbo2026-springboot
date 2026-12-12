package org.delcom.ifs25024springbootcodebuddy.adapter.repository;

import org.delcom.ifs25024springbootcodebuddy.domain.entity.AiReviewResult;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.Role;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryRepositoryTest {

    private static AiReviewResult result(int score) {
        return new AiReviewResult("ringkas", score, List.of());
    }

    @Test
    void codeReviewRepositoryAssignsIdsAndFiltersByUser() {
        CodeReviewRepository repo = new CodeReviewRepository();
        var a = repo.save(1, "a", "Java", "kode a", result(10));
        var b = repo.save(2, "b", "Python", "kode b", result(20));

        assertEquals(1, a.getId());
        assertEquals(2, b.getId());
        assertEquals(1, repo.findByUserId(1).size());
        assertEquals(2, repo.findAll().size());
        assertEquals("b", repo.findById(2).orElseThrow().getTitle());
        assertTrue(repo.findById(9).isEmpty());
        assertEquals(1, repo.findBy(r -> r.getScore() > 15).size());
    }

    @Test
    void findAllReturnsDefensiveCopy() {
        CodeReviewRepository repo = new CodeReviewRepository();
        repo.save(1, "a", "Java", "kode", result(10));
        repo.findAll().clear();
        assertEquals(1, repo.findAll().size());
    }

    @Test
    void deleteAndUpdate() {
        CodeReviewRepository repo = new CodeReviewRepository();
        var r = repo.save(1, "a", "Java", "kode", result(10));

        r.changeTitle("baru");
        repo.update(r);
        assertEquals("baru", repo.findById(1).orElseThrow().getTitle());
        assertTrue(repo.deleteById(1));
        assertFalse(repo.deleteById(1));
    }

    @Test
    void userRepositoryFindsByUsername() {
        UserRepository repo = new UserRepository();
        repo.save("celine", "h", "Celine", Role.USER);

        assertEquals(1, repo.findByUsername("celine").orElseThrow().getId());
        assertTrue(repo.findByUsername("lain").isEmpty());
    }
}
