package org.delcom.ifs25024springbootcodebuddy.framework.auth;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;
import java.io.IOException;
import java.util.Locale;
import java.util.Set;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Header performa dan keamanan:
 * <ul>
 *   <li>/VAADIN/build/** (nama file ber-hash, tidak pernah berubah isinya) diberi cache 1 tahun + immutable;</li>
 *   <li>/icons/** diberi cache 1 hari;</li>
 *   <li>semua respons: nosniff, SAMEORIGIN (anti-clickjacking), Referrer-Policy.</li>
 * </ul>
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class WebOptimizationFilter extends OncePerRequestFilter {

    private static final String IMMUTABLE = "public, max-age=31536000, immutable";
    private static final String ONE_DAY = "public, max-age=86400";
    private static final Set<String> LOCKED_HEADERS = Set.of("cache-control", "expires", "pragma");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("X-Frame-Options", "SAMEORIGIN");
        response.setHeader("Referrer-Policy", "strict-origin-when-cross-origin");

        String path = request.getRequestURI().substring(request.getContextPath().length());
        String cache = cacheControlFor(path);
        if (cache == null) {
            chain.doFilter(request, response);
            return;
        }
        response.setHeader("Cache-Control", cache);
        chain.doFilter(request, new FixedCacheResponse(response));
    }

    /** Menentukan nilai Cache-Control untuk path aset statis; null bila path bukan aset yang di-cache. */
    private static String cacheControlFor(String path) {
        if (path.startsWith("/VAADIN/build/")) {
            return IMMUTABLE;
        }
        if (path.startsWith("/icons/")) {
            return ONE_DAY;
        }
        return null;
    }

    /** Mencegah servlet statis menimpa Cache-Control yang sudah ditetapkan. */
    private static final class FixedCacheResponse extends HttpServletResponseWrapper {

        FixedCacheResponse(HttpServletResponse response) {
            super(response);
        }

        @Override
        public void setHeader(String name, String value) {
            if (!locked(name)) {
                super.setHeader(name, value);
            }
        }

        @Override
        public void addHeader(String name, String value) {
            if (!locked(name)) {
                super.addHeader(name, value);
            }
        }

        @Override
        public void setDateHeader(String name, long date) {
            if (!locked(name)) {
                super.setDateHeader(name, date);
            }
        }

        @Override
        public void addDateHeader(String name, long date) {
            if (!locked(name)) {
                super.addDateHeader(name, date);
            }
        }

        private static boolean locked(String name) {
            return LOCKED_HEADERS.contains(name.toLowerCase(Locale.ROOT));
        }
    }
}
