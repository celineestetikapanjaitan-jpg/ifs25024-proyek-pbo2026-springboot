package org.delcom.ifs25024springbootcodebuddy.adapter.repository;

import org.delcom.ifs25024springbootcodebuddy.domain.entity.Role;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.AiReviewResult;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.CodeReview;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.ReviewFinding;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.Severity;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import javax.sql.DataSource;
import java.lang.reflect.Constructor;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Tes repository JDBC memakai H2 in-memory (mode PostgreSQL), bukan PostgreSQL asli. */
class JdbcRepositoryTest {

    private DataSource dataSource;
    private JdbcUserRepository users;
    private JdbcCodeReviewRepository reviews;
    private User celine;

    @BeforeEach
    void setUp() {
        dataSource = new DriverManagerDataSource(
                "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1", "sa", "");
        SchemaInitializer.initialize(dataSource);
        SchemaInitializer.initialize(dataSource); // IF NOT EXISTS: aman dipanggil dua kali
        users = new JdbcUserRepository(dataSource);
        reviews = new JdbcCodeReviewRepository(dataSource);
        celine = users.save("celine", "hash", "Celine", Role.USER);
    }

    // ---------------------------------------------------------------- user

    @Test
    void userSaveFindAndUpdate() {
        assertTrue(celine.getId() > 0);
        assertEquals("celine", users.findById(celine.getId()).orElseThrow().getUsername());
        assertEquals(Role.USER, users.findByUsername("celine").orElseThrow().getRole());
        assertTrue(users.findById(999).isEmpty());
        assertTrue(users.findByUsername("lain").isEmpty());

        celine.changeFullName("Celine P");
        celine.changePasswordHash("h2");
        celine.changePhotoPath("foto.png");
        users.update(celine);

        User reloaded = users.findById(celine.getId()).orElseThrow();
        assertEquals("Celine P", reloaded.getFullName());
        assertEquals("h2", reloaded.getPasswordHash());
        assertEquals("foto.png", reloaded.getPhotoPath());
    }

    @Test
    void userSaveEntityFindAllFindByAndDelete() {
        User copy = users.save(new User(0, "budi", "h", "Budi", Role.ADMIN, "p.png"));

        assertEquals(2, users.findAll().size());
        assertEquals("p.png", users.findById(copy.getId()).orElseThrow().getPhotoPath());
        assertEquals(1, users.findBy(u -> u.getRole() == Role.ADMIN).size());
        assertTrue(users.deleteById(copy.getId()));
        assertFalse(users.deleteById(copy.getId()));
        assertNull(users.findByUsername("celine").orElseThrow().getPhotoPath());
    }

    // --------------------------------------------------------- code review

    private static AiReviewResult result(int score, ReviewFinding... findings) {
        return new AiReviewResult("ringkas", score, List.of(findings));
    }

    @Test
    void reviewSaveFindAndFilterByUser() {
        User other = users.save("budi", "h", "Budi", Role.USER);
        ReviewFinding finding = new ReviewFinding(Severity.CRITICAL, "Keamanan", 3, "Sandi \"bocor\"", "Pakai env");
        CodeReview a = reviews.save(celine.getId(), "Login", "Java", "int a;\nint b;", result(40, finding));
        reviews.save(celine.getId(), "Util", "Python", "x = 1", result(95));
        reviews.save(other.getId(), "Lain", "Go", "y", result(70));

        assertEquals(3, reviews.findAll().size());
        assertEquals(2, reviews.findByUserId(celine.getId()).size());
        assertEquals(1, reviews.findBy(r -> r.getScore() > 90).size());

        CodeReview found = reviews.findById(a.getId()).orElseThrow();
        assertEquals("Login", found.getTitle());
        assertEquals("Java", found.getLanguage());
        assertEquals("int a;\nint b;", found.getSourceCode());
        assertEquals("ringkas", found.getSummary());
        assertEquals(40, found.getScore());
        assertEquals(List.of(finding), found.getFindings());
        assertEquals(celine.getId(), found.getUserId());
        assertTrue(reviews.findById(999).isEmpty());
    }

    @Test
    void findByUserIdReturnsNewestFirst() {
        LocalDateTime day1 = LocalDateTime.of(2026, 1, 1, 8, 0);
        LocalDateTime day2 = LocalDateTime.of(2026, 1, 2, 8, 0);
        CodeReview oldest = reviews.save(new CodeReview(0, celine.getId(), "lama", "Java", "x", result(1), day1));
        CodeReview newest = reviews.save(new CodeReview(0, celine.getId(), "baru", "Java", "x", result(1), day2));
        CodeReview sameTime = reviews.save(new CodeReview(0, celine.getId(), "sama", "Java", "x", result(1), day2));

        assertEquals(List.of(sameTime.getId(), newest.getId(), oldest.getId()),
                reviews.findByUserId(celine.getId()).stream().map(CodeReview::getId).toList());
    }

    @Test
    void reviewSaveEntityKeepsCreatedAt() {
        LocalDateTime at = LocalDateTime.of(2026, 1, 2, 3, 4, 5);
        CodeReview saved = reviews.save(new CodeReview(0, celine.getId(), "Lama", "Java", "x", result(7), at));

        assertEquals(at, reviews.findById(saved.getId()).orElseThrow().getCreatedAt());
    }

    @Test
    void reviewImagePathIsStoredUpdatedAndLoaded() {
        LocalDateTime at = LocalDateTime.of(2026, 1, 2, 3, 4, 5);
        CodeReview withImage = new CodeReview(0, celine.getId(), "Gambar", "Java", "x", result(60), at);
        withImage.changeImagePath("awal.png");
        CodeReview saved = reviews.save(withImage);
        CodeReview without = reviews.save(celine.getId(), "Tanpa", "Java", "x", result(60));

        assertEquals("awal.png", saved.getImagePath());
        assertEquals("awal.png", reviews.findById(saved.getId()).orElseThrow().getImagePath());
        assertNull(without.getImagePath());
        assertNull(reviews.findById(without.getId()).orElseThrow().getImagePath());

        saved.changeImagePath("baru.png");
        reviews.update(saved);
        assertEquals("baru.png", reviews.findById(saved.getId()).orElseThrow().getImagePath());
    }

    @Test
    void reviewUpdateChangesOnlyTitleAndDelete() {
        CodeReview r = reviews.save(celine.getId(), "Login", "Java", "kode", result(50));

        r.changeTitle("Login v2");
        reviews.update(r);

        CodeReview reloaded = reviews.findById(r.getId()).orElseThrow();
        assertEquals("Login v2", reloaded.getTitle());
        assertEquals(50, reloaded.getScore());
        assertTrue(reviews.deleteById(r.getId()));
        assertFalse(reviews.deleteById(r.getId()));
    }

    // ------------------------------------------------------------- support

    @Test
    void sqlExceptionIsWrapped() throws Exception {
        DataSource broken = mock(DataSource.class);
        when(broken.getConnection()).thenThrow(new SQLException("putus"));

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> JdbcSupport.execute(broken, (Connection c) -> 1));
        assertEquals("Operasi database gagal: putus", ex.getMessage());
        assertInstanceOf(SQLException.class, ex.getCause());
        assertThrows(IllegalStateException.class, () -> new JdbcUserRepository(broken).findAll());
        assertThrows(IllegalStateException.class, () -> new JdbcCodeReviewRepository(broken).findAll());
    }

    @Test
    void privateConstructorsCovered() throws Exception {
        for (Class<?> type : new Class<?>[]{JdbcSupport.class, SchemaInitializer.class}) {
            Constructor<?> constructor = type.getDeclaredConstructor();
            constructor.setAccessible(true);
            constructor.newInstance();
        }
    }
}
