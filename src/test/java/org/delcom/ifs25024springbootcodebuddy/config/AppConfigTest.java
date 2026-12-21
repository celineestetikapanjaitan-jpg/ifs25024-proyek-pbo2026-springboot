package org.delcom.ifs25024springbootcodebuddy.config;

import org.delcom.ifs25024springbootcodebuddy.adapter.ai.OpenAiCodeReviewService;
import org.delcom.ifs25024springbootcodebuddy.adapter.presenter.ReviewPresenter;
import org.delcom.ifs25024springbootcodebuddy.adapter.repository.JdbcCodeReviewRepository;
import org.delcom.ifs25024springbootcodebuddy.adapter.repository.JdbcUserRepository;
import org.delcom.ifs25024springbootcodebuddy.adapter.storage.FileStorage;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.Role;
import org.delcom.ifs25024springbootcodebuddy.domain.repository.ICodeReviewAiService;
import org.delcom.ifs25024springbootcodebuddy.domain.repository.ICodeReviewRepository;
import org.delcom.ifs25024springbootcodebuddy.domain.repository.IUserRepository;
import org.delcom.ifs25024springbootcodebuddy.usecase.AuthUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import javax.sql.DataSource;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AppConfigTest {

    private final AppConfig config = new AppConfig();
    private DataSource dataSource;

    @BeforeEach
    void setUp() {
        dataSource = new DriverManagerDataSource(
                "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1", "sa", "");
    }

    @Test
    void createsRepositoriesUseCasesAndPresenter(@TempDir Path dir) {
        IUserRepository users = config.userRepository(dataSource);
        ICodeReviewRepository reviews = config.codeReviewRepository(dataSource);

        assertInstanceOf(JdbcUserRepository.class, users);
        assertInstanceOf(JdbcCodeReviewRepository.class, reviews);
        assertNotNull(config.authUseCase(users));
        assertNotNull(config.userUseCase(users));
        assertNotNull(config.codeReviewUseCase(reviews));
        assertInstanceOf(ReviewPresenter.class, config.reviewPresenter());
        assertNotNull(config.fileStorage(dir.toString()));

        ICodeReviewAiService ai = config.codeReviewAiService("http://localhost:9/v1", "key", "model");
        assertInstanceOf(OpenAiCodeReviewService.class, ai);
        assertNotNull(config.codeReviewAiUseCase(ai, config.codeReviewUseCase(reviews)));
    }

    @Test
    void seedRootAdminCreatesAdmin() throws Exception {
        IUserRepository users = config.userRepository(dataSource);
        AuthUseCase auth = config.authUseCase(users);

        ApplicationRunner runner = config.seedRootAdmin(auth, "admin", "admin123");
        runner.run(mock(ApplicationArguments.class));

        assertEquals(Role.ADMIN, users.findByUsername("admin").orElseThrow().getRole());
    }

    @Test
    void seedSampleReviewsFillsEmptyAdminOnlyOnce() throws Exception {
        IUserRepository users = config.userRepository(dataSource);
        AuthUseCase auth = config.authUseCase(users);
        auth.ensureRootAdmin("admin", "admin123");
        var useCase = config.codeReviewUseCase(config.codeReviewRepository(dataSource));
        int adminId = users.findByUsername("admin").orElseThrow().getId();
        ApplicationRunner runner = config.seedSampleReviews(users, useCase, " Admin ");

        runner.run(mock(ApplicationArguments.class));
        assertEquals(3, useCase.getReviews(adminId).size());
        assertEquals(java.util.List.of(40, 72, 92),
                useCase.getReviews(adminId).stream().map(r -> r.getScore()).sorted().toList());

        runner.run(mock(ApplicationArguments.class)); // sudah terisi: tidak menambah lagi
        assertEquals(3, useCase.getReviews(adminId).size());
    }

    @Test
    void mapsUploadsToStorageFolder(@TempDir Path dir) {
        FileStorage storage = config.fileStorage(dir.toString());
        WebMvcConfigurer configurer = config.uploadResourceConfigurer(storage);
        ResourceHandlerRegistry registry = mock(ResourceHandlerRegistry.class);
        ResourceHandlerRegistration registration = mock(ResourceHandlerRegistration.class);
        when(registry.addResourceHandler(anyString())).thenReturn(registration);

        configurer.addResourceHandlers(registry);

        verify(registry).addResourceHandler("/uploads/**");
        verify(registration).addResourceLocations(storage.resourceLocation());
    }
}
