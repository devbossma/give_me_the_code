package dev.saberlabs.give_me_the_code.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Reads {@code Authorization: Bearer <token>}, and if it names a real user and is still valid,
 * authenticates the request. An invalid/expired/missing token is not an error here: the request
 * simply stays unauthenticated, and {@code SecurityConfig}'s authorization rule plus its 401
 * entry point decide what happens next, the same separation of concerns Spring Security expects.
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    /**
     * {@code OncePerRequestFilter} skips itself on a servlet ASYNC dispatch by default. A
     * controller returning {@code CompletableFuture} (the daily-challenge cache-miss fallback)
     * triggers exactly that dispatch to write its response once the future completes, and
     * Spring Security's own async-context bridging ({@code WebAsyncManagerIntegrationFilter})
     * only covers {@code Callable}-based async, not {@code CompletableFuture}. Without this
     * override, that second dispatch runs with no authentication at all and gets rejected by
     * the 401 entry point, authenticated or not.
     */
    @Override
    protected boolean shouldNotFilterAsyncDispatch() {
        return false;
    }

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final AppUserDetailsService userDetailsService;

    public JwtAuthenticationFilter(JwtService jwtService, AppUserDetailsService userDetailsService) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith(BEARER_PREFIX)) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = header.substring(BEARER_PREFIX.length());
        String username = jwtService.extractUsername(token);
        if (username != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            UserDetails userDetails = userDetailsService.loadUserByUsername(username);
            if (jwtService.isValid(token, username)) {
                var authToken = new UsernamePasswordAuthenticationToken(
                        userDetails, null, userDetails.getAuthorities());
                authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authToken);
            }
        }
        filterChain.doFilter(request, response);
    }
}
