package in.finvault;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Component;
import org.springframework.core.annotation.Order;
import org.springframework.core.Ordered;
import org.springframework.web.filter.OncePerRequestFilter;

// Shared per-process ceilings for this small, single-instance simulator.
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
class DemoLimits extends OncePerRequestFilter {
    private long window = System.nanoTime();
    private int writes, logins;

    private synchronized boolean allowed(boolean auth) {
        long now = System.nanoTime();
        if (now - window >= TimeUnit.MINUTES.toNanos(1)) {
            window = now;
            writes = logins = 0;
        }
        return ++writes <= 120 && (!auth || ++logins <= 24);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws IOException, ServletException {
        if ("POST".equals(request.getMethod())) {
            String path = request.getRequestURI();
            if (!allowed(path.equals("/api/customers") || path.equals("/api/auth/login"))) {
                response.setHeader("Retry-After", "60");
                response.setStatus(429);
                return;
            }
        }
        chain.doFilter(request, response);
    }
}
