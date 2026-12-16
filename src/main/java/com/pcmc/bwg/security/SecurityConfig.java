package com.pcmc.bwg.security;

import com.pcmc.bwg.config.FileStorageProperties;
import com.pcmc.bwg.repository.AdminRepository;
import com.pcmc.bwg.repository.AppUserRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtService jwtService;
    private final RestAuthenticationEntryPoint restAuthenticationEntryPoint;
    private final FileStorageProperties fileStorageProperties;
    private final AdminRepository adminRepository;
    private final AppUserRepository appUserRepository;

    public SecurityConfig(JwtService jwtService,
                           RestAuthenticationEntryPoint restAuthenticationEntryPoint,
                           FileStorageProperties fileStorageProperties,
                           AdminRepository adminRepository,
                           AppUserRepository appUserRepository) {
        this.jwtService = jwtService;
        this.restAuthenticationEntryPoint = restAuthenticationEntryPoint;
        this.fileStorageProperties = fileStorageProperties;
        this.adminRepository = adminRepository;
        this.appUserRepository = appUserRepository;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        String filesPattern = fileStorageProperties.getBaseUrl() + "/**";

        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(eh -> eh.authenticationEntryPoint(restAuthenticationEntryPoint))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/**").permitAll()
                        .requestMatchers("/api/otp/**").permitAll()
                        .requestMatchers("/api/internal/**").permitAll() // own API-key check inside SurveyIngestController
                        .requestMatchers(filesPattern).permitAll()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated()
                )
                .addFilterBefore(new JwtAuthenticationFilter(jwtService, adminRepository, appUserRepository),
                        UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(new RateLimitingFilter(), JwtAuthenticationFilter.class);

        return http.build();
    }
}
