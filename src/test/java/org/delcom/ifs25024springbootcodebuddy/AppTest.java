package org.delcom.ifs25024springbootcodebuddy;

import org.delcom.ifs25024springbootcodebuddy.adapter.presenter.ReviewPresenter;
import org.delcom.ifs25024springbootcodebuddy.domain.repository.ICodeReviewRepository;
import org.delcom.ifs25024springbootcodebuddy.domain.repository.IUserRepository;
import org.delcom.ifs25024springbootcodebuddy.usecase.AuthUseCase;
import org.delcom.ifs25024springbootcodebuddy.usecase.CodeReviewUseCase;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

/** Smoke test: konteks Spring naik dengan profil test (H2) dan admin ter-seed. */
@SpringBootTest
@ActiveProfiles("test")
class AppTest {

    @Autowired
    private ICodeReviewRepository codeReviewRepository;

    @Autowired
    private IUserRepository userRepository;

    @Autowired
    private CodeReviewUseCase codeReviewUseCase;

    @Autowired
    private AuthUseCase authUseCase;

    @Autowired
    private ReviewPresenter reviewPresenter;

    @Test
    void contextLoadsAndWiresBeans() {
        assertNotNull(codeReviewRepository);
        assertNotNull(codeReviewUseCase);
        assertNotNull(reviewPresenter);
    }

    @Test
    void rootAdminIsSeeded() throws Exception {
        assertEquals("admin", authUseCase.login("admin", "admin").getUsername());
        assertNotNull(userRepository.findByUsername("admin").orElseThrow());
        int adminId = userRepository.findByUsername("admin").orElseThrow().getId();
        assertEquals(3, codeReviewUseCase.getReviews(adminId).size());
    }

    @Test
    void mainDelegatesToSpringApplicationRun() throws Exception {
        ConfigurableApplicationContext context = mock(ConfigurableApplicationContext.class);
        try (MockedStatic<SpringApplication> mocked = mockStatic(SpringApplication.class)) {
            mocked.when(() -> SpringApplication.run(eq(App.class), any(String[].class))).thenReturn(context);

            App.main(new String[]{"--server.port=0"});

            mocked.verify(() -> SpringApplication.run(eq(App.class), any(String[].class)));
        }
    }
}
