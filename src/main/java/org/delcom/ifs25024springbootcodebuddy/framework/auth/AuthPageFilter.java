package org.delcom.ifs25024springbootcodebuddy.framework.auth;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.User;
import org.delcom.ifs25024springbootcodebuddy.domain.exception.ValidationException;
import org.delcom.ifs25024springbootcodebuddy.usecase.AuthUseCase;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Melayani /login dan /register sebagai HTML statis yang ringan (tanpa bundle Vaadin), memproses
 * form POST ke /auth/login dan /auth/register, dan mengalihkan pengunjung anonim dari path
 * terproteksi ke /login. Permintaan Vaadin (parameter v-r) dan path lain diteruskan apa adanya.
 * Setelah login, aplikasi Vaadin dimuat seperti biasa lewat redirect ke "/".
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class AuthPageFilter extends OncePerRequestFilter {

    private static final Set<String> PROTECTED_PATHS = Set.of("/", "/profile", "/users", "/user-reviews");

    private final AuthUseCase authUseCase;

    public AuthPageFilter(AuthUseCase authUseCase) {
        this.authUseCase = authUseCase;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        boolean get = "GET".equals(request.getMethod());
        boolean post = "POST".equals(request.getMethod());
        boolean pageLoad = get && request.getParameter("v-r") == null;

        if (pageLoad && ("/login".equals(path) || "/register".equals(path))) {
            if (AuthSession.isAuthenticated(request)) {
                response.sendRedirect(request.getContextPath() + "/");
            } else if ("/login".equals(path)) {
                html(response, AuthPages.loginPage(null, null, "1".equals(request.getParameter("registered"))));
            } else {
                html(response, AuthPages.registerPage(null, null, null));
            }
            return;
        }
        if (pageLoad && PROTECTED_PATHS.contains(path) && !AuthSession.isAuthenticated(request)) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        if (post && "/auth/login".equals(path)) {
            handleLogin(request, response);
            return;
        }
        if (post && "/auth/register".equals(path)) {
            handleRegister(request, response);
            return;
        }
        chain.doFilter(request, response);
    }

    private void handleLogin(HttpServletRequest request, HttpServletResponse response) throws IOException {
        request.setCharacterEncoding(StandardCharsets.UTF_8.name());
        String username = request.getParameter("username");
        try {
            User user = authUseCase.login(username, request.getParameter("password"));
            AuthSession.login(request, response, user);
            response.setStatus(HttpServletResponse.SC_SEE_OTHER);
            response.setHeader("Location", request.getContextPath() + "/");
        } catch (ValidationException e) {
            html(response, AuthPages.loginPage(username, e.getMessage(), false));
        }
    }

    private void handleRegister(HttpServletRequest request, HttpServletResponse response) throws IOException {
        request.setCharacterEncoding(StandardCharsets.UTF_8.name());
        String fullName = request.getParameter("fullName");
        String username = request.getParameter("username");
        String password = request.getParameter("password");
        try {
            if (password == null || !password.equals(request.getParameter("confirm"))) {
                throw new ValidationException("Konfirmasi password tidak sama");
            }
            authUseCase.register(username, password, fullName);
            response.setStatus(HttpServletResponse.SC_SEE_OTHER);
            response.setHeader("Location", request.getContextPath() + "/login?registered=1");
        } catch (ValidationException e) {
            html(response, AuthPages.registerPage(fullName, username, e.getMessage()));
        }
    }

    private static void html(HttpServletResponse response, String body) throws IOException {
        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType("text/html;charset=UTF-8");
        response.setHeader("Cache-Control", "private, no-cache");
        response.setHeader("Content-Security-Policy", AuthPages.CONTENT_SECURITY_POLICY);
        response.getWriter().write(body);
    }
}
