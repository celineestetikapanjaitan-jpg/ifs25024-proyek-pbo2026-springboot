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

    private static final String HOME_PATH = "/";
    private static final String LOGIN_PATH = "/login";
    private static final String REGISTER_PATH = "/register";
    private static final String LOGIN_ACTION = "/auth/login";
    private static final String REGISTER_ACTION = "/auth/register";
    private static final Set<String> PROTECTED_PATHS = Set.of(HOME_PATH, "/profile", "/users", "/user-reviews");

    private final AuthUseCase authUseCase;

    public AuthPageFilter(AuthUseCase authUseCase) {
        this.authUseCase = authUseCase;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        boolean handled = switch (request.getMethod()) {
            case "GET" -> request.getParameter("v-r") == null && showPage(request, response, path);
            case "POST" -> submitForm(request, response, path);
            default -> false;
        };
        if (!handled) {
            chain.doFilter(request, response);
        }
    }

    /** Menampilkan halaman statis atau mengalihkan; false bila path ini bukan urusan filter. */
    private boolean showPage(HttpServletRequest request, HttpServletResponse response, String path)
            throws IOException {
        boolean authenticated = AuthSession.isAuthenticated(request);
        if (LOGIN_PATH.equals(path) || REGISTER_PATH.equals(path)) {
            if (authenticated) {
                redirect(request, response, HOME_PATH);
            } else if (LOGIN_PATH.equals(path)) {
                html(response, AuthPages.loginPage(null, "1".equals(request.getParameter("registered"))));
            } else {
                html(response, AuthPages.registerPage(null));
            }
            return true;
        }
        if (PROTECTED_PATHS.contains(path) && !authenticated) {
            redirect(request, response, LOGIN_PATH);
            return true;
        }
        return false;
    }

    private boolean submitForm(HttpServletRequest request, HttpServletResponse response, String path)
            throws IOException {
        if (LOGIN_ACTION.equals(path)) {
            request.setCharacterEncoding(StandardCharsets.UTF_8.name());
            login(request, response);
            return true;
        }
        if (REGISTER_ACTION.equals(path)) {
            request.setCharacterEncoding(StandardCharsets.UTF_8.name());
            register(request, response);
            return true;
        }
        return false;
    }

    private void login(HttpServletRequest request, HttpServletResponse response) throws IOException {
        try {
            User user = authUseCase.login(request.getParameter("username"), request.getParameter("password"));
            AuthSession.login(request, response, user);
            seeOther(request, response, HOME_PATH);
        } catch (ValidationException e) {
            html(response, AuthPages.loginPage(e.getMessage(), false));
        }
    }

    private void register(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String password = request.getParameter("password");
        try {
            if (password == null || !password.equals(request.getParameter("confirm"))) {
                throw new ValidationException("Konfirmasi password tidak sama");
            }
            authUseCase.register(request.getParameter("username"), password, request.getParameter("fullName"));
            seeOther(request, response, LOGIN_PATH + "?registered=1");
        } catch (ValidationException e) {
            html(response, AuthPages.registerPage(e.getMessage()));
        }
    }

    private static void redirect(HttpServletRequest request, HttpServletResponse response, String target)
            throws IOException {
        response.sendRedirect(request.getContextPath() + target);
    }

    private static void seeOther(HttpServletRequest request, HttpServletResponse response, String target) {
        response.setStatus(HttpServletResponse.SC_SEE_OTHER);
        response.setHeader("Location", request.getContextPath() + target);
    }

    private static void html(HttpServletResponse response, String body) throws IOException {
        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType("text/html;charset=UTF-8");
        response.setHeader("Cache-Control", "private, no-cache");
        response.setHeader("Content-Security-Policy", AuthPages.CONTENT_SECURITY_POLICY);
        response.getWriter().write(body);
    }
}
