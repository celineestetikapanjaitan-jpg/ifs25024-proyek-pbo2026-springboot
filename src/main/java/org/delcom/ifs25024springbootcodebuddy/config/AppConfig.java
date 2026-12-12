package org.delcom.ifs25024springbootcodebuddy.config;

import org.delcom.ifs25024springbootcodebuddy.adapter.ai.OpenAiCodeReviewService;
import org.delcom.ifs25024springbootcodebuddy.adapter.presenter.ReviewPresenter;
import org.delcom.ifs25024springbootcodebuddy.adapter.repository.JdbcCodeReviewRepository;
import org.delcom.ifs25024springbootcodebuddy.adapter.repository.JdbcUserRepository;
import org.delcom.ifs25024springbootcodebuddy.adapter.repository.SchemaInitializer;
import org.delcom.ifs25024springbootcodebuddy.adapter.storage.FileStorage;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.User;
import org.delcom.ifs25024springbootcodebuddy.domain.repository.ICodeReviewAiService;
import org.delcom.ifs25024springbootcodebuddy.domain.repository.ICodeReviewRepository;
import org.delcom.ifs25024springbootcodebuddy.domain.repository.IUserRepository;
import org.delcom.ifs25024springbootcodebuddy.usecase.AuthUseCase;
import org.delcom.ifs25024springbootcodebuddy.usecase.CodeReviewAiUseCase;
import org.delcom.ifs25024springbootcodebuddy.usecase.CodeReviewUseCase;
import org.delcom.ifs25024springbootcodebuddy.usecase.UserUseCase;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import javax.sql.DataSource;
import java.util.Locale;

/**
 * Composition root Spring: merakit dependency antar-layer.
 * Hanya di sini JDBC, storage, dan use case dihubungkan; view cukup meminta bean-nya.
 */
@Configuration
public class AppConfig {

    /** Membuat tabel (bila belum ada) lalu menyediakan repository user berbasis JDBC. */
    @Bean
    public IUserRepository userRepository(DataSource dataSource) {
        SchemaInitializer.initialize(dataSource);
        return new JdbcUserRepository(dataSource);
    }

    @Bean
    public ICodeReviewRepository codeReviewRepository(DataSource dataSource) {
        return new JdbcCodeReviewRepository(dataSource);
    }

    @Bean
    public FileStorage fileStorage(@Value("${app.upload-dir}") String uploadDir) {
        return new FileStorage(uploadDir);
    }

    @Bean
    public AuthUseCase authUseCase(IUserRepository userRepository) {
        return new AuthUseCase(userRepository);
    }

    @Bean
    public UserUseCase userUseCase(IUserRepository userRepository) {
        return new UserUseCase(userRepository);
    }

    @Bean
    public CodeReviewUseCase codeReviewUseCase(ICodeReviewRepository codeReviewRepository) {
        return new CodeReviewUseCase(codeReviewRepository);
    }

    /** Layanan AI kompatibel OpenAI; endpoint, kunci, dan model berasal dari OPENAI_* di .env. */
    @Bean
    public ICodeReviewAiService codeReviewAiService(
            @Value("${app.openai.endpoint}") String endpoint,
            @Value("${app.openai.key}") String key,
            @Value("${app.openai.model}") String model) {
        return new OpenAiCodeReviewService(endpoint, key, model);
    }

    @Bean
    public CodeReviewAiUseCase codeReviewAiUseCase(ICodeReviewAiService codeReviewAiService,
                                                   CodeReviewUseCase codeReviewUseCase) {
        return new CodeReviewAiUseCase(codeReviewAiService, codeReviewUseCase);
    }

    @Bean
    public ReviewPresenter reviewPresenter() {
        return new ReviewPresenter();
    }

    /** Membuat akun admin dari ROOT_USERNAME dan ROOT_PASSWORD saat aplikasi start. */
    @Bean
    @Order(1)
    public ApplicationRunner seedRootAdmin(
            AuthUseCase authUseCase,
            @Value("${app.root-username}") String rootUsername,
            @Value("${app.root-password}") String rootPassword) {
        return args -> authUseCase.ensureRootAdmin(rootUsername, rootPassword);
    }

    /** Mengisi beberapa contoh review untuk admin bila riwayatnya masih kosong (data demo). */
    @Bean
    @Order(2)
    public ApplicationRunner seedSampleReviews(
            IUserRepository userRepository,
            CodeReviewUseCase codeReviewUseCase,
            @Value("${app.root-username}") String rootUsername) {
        return args -> {
            User admin = userRepository.findByUsername(rootUsername.trim().toLowerCase(Locale.ROOT)).orElseThrow();
            if (!codeReviewUseCase.getReviews(admin.getId()).isEmpty()) {
                return;
            }
            for (SampleReviews.Sample sample : SampleReviews.all()) {
                codeReviewUseCase.addReview(admin.getId(), sample.title(), sample.language(),
                        sample.sourceCode(), sample.result());
            }
        };
    }

    /** Melayani file upload (foto profil) di path /uploads/**. */
    @Bean
    public WebMvcConfigurer uploadResourceConfigurer(FileStorage fileStorage) {
        return new WebMvcConfigurer() {
            @Override
            public void addResourceHandlers(ResourceHandlerRegistry registry) {
                registry.addResourceHandler("/uploads/**")
                        .addResourceLocations(fileStorage.resourceLocation());
            }
        };
    }
}
