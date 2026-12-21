package org.delcom.ifs25024springbootcodebuddy.adapter.repository;

import org.delcom.ifs25024springbootcodebuddy.adapter.json.FindingsJson;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.AiReviewResult;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.CodeReview;
import org.delcom.ifs25024springbootcodebuddy.domain.repository.ICodeReviewRepository;

import javax.sql.DataSource;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Implementasi JDBC (PostgreSQL) untuk {@link ICodeReviewRepository}.
 * Temuan AI disimpan sebagai teks JSON pada kolom {@code findings_json}.
 */
public class JdbcCodeReviewRepository implements ICodeReviewRepository {

    private static final String COLUMNS =
            "id, user_id, title, language, source_code, summary, score, findings_json, image_path, created_at";
    private static final String SELECT_FROM = "SELECT " + COLUMNS + " FROM ";

    private final DataSource dataSource;

    public JdbcCodeReviewRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public List<CodeReview> findAll() {
        return query(SELECT_FROM + "code_reviews ORDER BY id", null);
    }

    @Override
    public List<CodeReview> findByUserId(int userId) {
        return query(SELECT_FROM + "code_reviews WHERE user_id = ? ORDER BY created_at DESC, id DESC",
                userId);
    }

    @Override
    public Optional<CodeReview> findById(Integer id) {
        return JdbcSupport.execute(dataSource, connection -> {
            try (PreparedStatement ps = connection.prepareStatement(
                    SELECT_FROM + "code_reviews WHERE id = ?")) {
                ps.setInt(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? Optional.of(map(rs)) : Optional.empty();
                }
            }
        });
    }

    @Override
    public CodeReview save(CodeReview entity) {
        return insert(entity.getUserId(), entity.getTitle(), entity.getLanguage(), entity.getSourceCode(),
                new AiReviewResult(entity.getSummary(), entity.getScore(), entity.getFindings()),
                entity.getCreatedAt(), entity.getImagePath());
    }

    @Override
    public CodeReview save(int userId, String title, String language, String sourceCode, AiReviewResult result) {
        return insert(userId, title, language, sourceCode, result, LocalDateTime.now(), null);
    }

    @Override
    public boolean deleteById(Integer id) {
        return JdbcSupport.execute(dataSource, connection -> {
            try (PreparedStatement ps = connection.prepareStatement("DELETE FROM code_reviews WHERE id = ?")) {
                ps.setInt(1, id);
                return ps.executeUpdate() > 0;
            }
        });
    }

    /** Hanya judul dan lampiran gambar yang dapat diubah; kode, skor, dan temuan adalah catatan hasil review. */
    @Override
    public void update(CodeReview entity) {
        JdbcSupport.execute(dataSource, connection -> {
            try (PreparedStatement ps = connection.prepareStatement(
                    "UPDATE code_reviews SET title = ?, image_path = ? WHERE id = ?")) {
                ps.setString(1, entity.getTitle());
                ps.setString(2, entity.getImagePath());
                ps.setInt(3, entity.getId());
                return ps.executeUpdate();
            }
        });
    }

    @Override
    public List<CodeReview> findBy(Predicate<CodeReview> predicate) {
        return findAll().stream().filter(predicate).toList();
    }

    /** Menjalankan SELECT daftar; {@code userId} null berarti tanpa parameter. */
    private List<CodeReview> query(String sql, Integer userId) {
        return JdbcSupport.execute(dataSource, connection -> {
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                if (userId != null) {
                    ps.setInt(1, userId);
                }
                try (ResultSet rs = ps.executeQuery()) {
                    List<CodeReview> result = new ArrayList<>();
                    while (rs.next()) {
                        result.add(map(rs));
                    }
                    return result;
                }
            }
        });
    }

    private CodeReview insert(int userId, String title, String language, String sourceCode,
                              AiReviewResult result, LocalDateTime createdAt, String imagePath) {
        return JdbcSupport.execute(dataSource, connection -> {
            try (PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO code_reviews (user_id, title, language, source_code, summary, score,"
                            + " findings_json, image_path, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, userId);
                ps.setString(2, title);
                ps.setString(3, language);
                ps.setString(4, sourceCode);
                ps.setString(5, result.summary());
                ps.setInt(6, result.score());
                ps.setString(7, FindingsJson.toJson(result.findings()));
                ps.setString(8, imagePath);
                ps.setTimestamp(9, Timestamp.valueOf(createdAt));
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    keys.next();
                    CodeReview created =
                            new CodeReview(keys.getInt(1), userId, title, language, sourceCode, result, createdAt);
                    created.changeImagePath(imagePath);
                    return created;
                }
            }
        });
    }

    private static CodeReview map(ResultSet rs) throws SQLException {
        AiReviewResult result = new AiReviewResult(
                rs.getString("summary"),
                rs.getInt("score"),
                FindingsJson.fromJson(rs.getString("findings_json")));
        CodeReview review = new CodeReview(
                rs.getInt("id"),
                rs.getInt("user_id"),
                rs.getString("title"),
                rs.getString("language"),
                rs.getString("source_code"),
                result,
                rs.getTimestamp("created_at").toLocalDateTime());
        review.changeImagePath(rs.getString("image_path"));
        return review;
    }
}
