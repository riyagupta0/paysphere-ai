package com.payflow.auth.jwt;

import com.payflow.auth.AuthPrincipal;
import com.payflow.common.tenant.TenantContext;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.UUID;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Stateless per-request authentication from the Bearer access token. Authorities
 * are read from the token's {@code perms} claim, so no DB lookup is needed on the
 * hot path. An invalid/expired token simply results in no authentication (the entry
 * point then returns 401 for protected routes).
 *
 * <p>Instantiated directly in {@code SecurityConfig} (not a Spring bean) so it lives
 * only in the security filter chain and is never auto-registered or pulled into
 * {@code @WebMvcTest} slices.
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;

    public JwtAuthenticationFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    @SuppressWarnings("unchecked")
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (StringUtils.hasText(header) && header.startsWith("Bearer ")
                && SecurityContextHolder.getContext().getAuthentication() == null) {
            String token = header.substring(7);
            try {
                Claims claims = jwtService.parse(token);
                UUID userId = UUID.fromString(claims.getSubject());
                String email = claims.get("email", String.class);
                String org = claims.get("org", String.class);
                UUID organizationId = org == null ? null : UUID.fromString(org);
                List<String> perms = claims.get("perms", List.class);
                var authorities = (perms == null ? List.<String>of() : perms).stream()
                        .map(SimpleGrantedAuthority::new)
                        .toList();
                var authentication = new UsernamePasswordAuthenticationToken(
                        new AuthPrincipal(userId, email, organizationId), null, authorities);
                authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authentication);
                // Establish the tenant for this request from the SIGNED claim.
                if (organizationId != null) {
                    TenantContext.set(organizationId);
                }
            } catch (JwtException | IllegalArgumentException ex) {
                // Invalid token → leave unauthenticated; protected routes return 401.
                SecurityContextHolder.clearContext();
            }
        }
        try {
            filterChain.doFilter(request, response);
        } finally {
            TenantContext.clear();
        }
    }
}
