package com.pcmc.bwg.security;

import com.pcmc.bwg.entity.enums.UserStatus;
import com.pcmc.bwg.repository.AdminRepository;
import com.pcmc.bwg.repository.AppUserRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    private final JwtService jwtService;
    private final AdminRepository adminRepository;
    private final AppUserRepository appUserRepository;

    public JwtAuthenticationFilter(JwtService jwtService, AdminRepository adminRepository,
                                    AppUserRepository appUserRepository) {
        this.jwtService = jwtService;
        this.adminRepository = adminRepository;
        this.appUserRepository = appUserRepository;
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                     @NonNull HttpServletResponse response,
                                     @NonNull FilterChain filterChain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7);
            try {
                Claims claims = jwtService.parseClaims(token);
                String subject = claims.getSubject();
                String role = claims.get("role", String.class);

                if (isAccountStillActive(subject, role)) {
                    List<GrantedAuthority> authorities = List.of(new SimpleGrantedAuthority("ROLE_" + role));
                    var authToken = new UsernamePasswordAuthenticationToken(subject, null, authorities);
                    SecurityContextHolder.getContext().setAuthentication(authToken);
                } else {
                    log.warn("Rejected request, account for subject {} (role {}) is no longer active", subject, role);
                    SecurityContextHolder.clearContext();
                }
            } catch (JwtException | IllegalArgumentException ex) {
                log.warn("Rejected request with invalid or expired JWT: {}", ex.getMessage());
                SecurityContextHolder.clearContext();
            }
        }
        filterChain.doFilter(request, response);
    }

    /**
     * Re-checks the account's current status on every request instead of only
     * at login - otherwise deactivating a Survey Officer (or an Admin) has no
     * effect until their already-issued JWT naturally expires (up to
     * app.jwt.expiration-minutes later).
     */
    private boolean isAccountStillActive(String subject, String role) {
        try {
            long id = Long.parseLong(subject);
            if ("ADMIN".equals(role)) {
                return adminRepository.findById(id).map(a -> a.isActive()).orElse(false);
            }
            if ("SURVEY_OFFICER".equals(role)) {
                return appUserRepository.findById(id)
                        .map(u -> u.getStatus() == UserStatus.ACTIVE)
                        .orElse(false);
            }
            return false;
        } catch (NumberFormatException ex) {
            return false;
        }
    }
}
