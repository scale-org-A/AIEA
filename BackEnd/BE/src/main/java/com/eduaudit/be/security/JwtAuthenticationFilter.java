package com.eduaudit.be.security;

import com.eduaudit.be.common.logging.SecurityAuditLogger;
import com.eduaudit.be.domain.user.UserRole;
import io.jsonwebtoken.Claims;
import com.eduaudit.be.common.exception.AppException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    public static final String AUTH_FAILURE_AUDIT_LOGGED_ATTR = "authFailureAuditLogged";

    private final JwtProvider jwtProvider;
    private final UserDetailsServiceImpl userDetailsService;
    private final TokenBlacklistService tokenBlacklistService;
    private final SecurityAuditLogger securityAuditLogger;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String token = extractToken(request);
        if (token != null) {
            try {
                Claims claims = jwtProvider.parseToken(token);
                Long userId = parseUserId(claims.getSubject());
                UserRole role = parseRole(claims.get("role", String.class));
                String email = claims.get("email", String.class);

                if (tokenBlacklistService.isTokenBlacklisted(token)) {
                    securityAuditLogger.logBlacklistedTokenAccess(role, userId, email, token);
                    request.setAttribute(AUTH_FAILURE_AUDIT_LOGGED_ATTR, Boolean.TRUE);
                    filterChain.doFilter(request, response);
                    return;
                }

                if (userId == null) {
                    securityAuditLogger.logInvalidTokenAccess(token, "INVALID_TOKEN_SUBJECT");
                    request.setAttribute(AUTH_FAILURE_AUDIT_LOGGED_ATTR, Boolean.TRUE);
                    filterChain.doFilter(request, response);
                    return;
                }

                UserDetails userDetails = userDetailsService.loadUserByUsername(String.valueOf(userId));
                UsernamePasswordAuthenticationToken auth =
                        new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
                auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(auth);
            } catch (UsernameNotFoundException e) {
                // Token subject exists but the user no longer exists in DB (e.g. data reset).
                SecurityContextHolder.clearContext();
                securityAuditLogger.logInvalidTokenAccess(token, "USER_NOT_FOUND");
                request.setAttribute(AUTH_FAILURE_AUDIT_LOGGED_ATTR, Boolean.TRUE);
                log.debug("JWT authentication failed: {}", e.getMessage());
            } catch (AppException e) {
                SecurityContextHolder.clearContext();
                securityAuditLogger.logInvalidTokenAccess(token, e.getErrorCode().name());
                request.setAttribute(AUTH_FAILURE_AUDIT_LOGGED_ATTR, Boolean.TRUE);
                log.debug("JWT authentication failed: {}", e.getMessage());
            }
        }
        filterChain.doFilter(request, response);
    }

    private String extractToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (StringUtils.hasText(header) && header.startsWith("Bearer ")) {
            return header.substring(7);
        }
        return null;
    }

    private Long parseUserId(String value) {
        try {
            return Long.parseLong(value);
        } catch (Exception e) {
            return null;
        }
    }

    private UserRole parseRole(String value) {
        try {
            return StringUtils.hasText(value) ? UserRole.from(value) : null;
        } catch (Exception e) {
            return null;
        }
    }
}
