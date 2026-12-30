package com.edify.api.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .headers(headers -> headers
                        .frameOptions(frame -> frame.deny())
                        .contentTypeOptions(Customizer.withDefaults())
                        .referrerPolicy(ref -> ref.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER))
                        .httpStrictTransportSecurity(hsts -> hsts
                                .includeSubDomains(true)
                                .maxAgeInSeconds(31536000))
                        .permissionsPolicyHeader(perm -> perm.policy("camera=(), microphone=(), geolocation=()"))
                        .crossOriginOpenerPolicy(coop -> coop.policy(
                                org.springframework.security.web.header.writers.CrossOriginOpenerPolicyHeaderWriter
                                        .CrossOriginOpenerPolicy.SAME_ORIGIN))
                        .crossOriginResourcePolicy(corp -> corp.policy(
                                org.springframework.security.web.header.writers.CrossOriginResourcePolicyHeaderWriter
                                        .CrossOriginResourcePolicy.SAME_SITE)))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/actuator/health/**", "/actuator/info").permitAll()
                        .requestMatchers("/actuator/**").hasRole("ADMIN")
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").hasRole("ADMIN")
                        .requestMatchers("/api/v1/auth/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/subscription/plans").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/payments/sepay/webhook").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/payments/sepay/create").hasRole("STUDENT")
                        .requestMatchers(HttpMethod.GET, "/api/v1/payments/orders/**").hasRole("STUDENT")
                        .requestMatchers(HttpMethod.GET, "/api/v1/me/subscription", "/api/v1/me/payments").hasRole("STUDENT")
                        .requestMatchers("/api/v1/me/preferences", "/api/v1/me/bookmarks/**", "/api/v1/me/vocabulary-review/**", "/api/v1/me/recommendations").hasRole("STUDENT")
                        .requestMatchers("/api/v1/me/preferences/onboarding", "/api/v1/me/currency/**", "/api/v1/me/avatar/**").hasRole("STUDENT")
                        .requestMatchers("/api/v1/me/placement/**").hasRole("STUDENT")
                        .requestMatchers("/api/v1/staff/placement/**").hasAnyRole("STAFF", "ADMIN")
                        .requestMatchers("/api/v1/admin/placement/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/v1/avatar/items/**").hasRole("STUDENT")
                        .requestMatchers("/api/v1/me/activities", "/api/v1/me/progress", "/api/v1/me/dashboard", "/api/v1/me/ranking-summary").hasRole("STUDENT")
                        .requestMatchers("/api/v1/users/search", "/api/v1/me/friends/**", "/api/v1/leaderboard/**").hasRole("STUDENT")
                        .requestMatchers(
                                "/api/v1/me/vocabularies/*/bookmark/toggle",
                                "/api/v1/me/vocabulary-sessions/**",
                                "/api/v1/me/vocabulary-quiz/**").hasRole("STUDENT")
                        .requestMatchers(HttpMethod.GET, "/api/v1/admin/payments/**", "/api/v1/admin/subscriptions").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/v1/admin/reports/**").hasRole("ADMIN")
                        .requestMatchers("/api/v1/staff/import/**").hasAnyRole("STAFF", "ADMIN")
                        .requestMatchers("/api/v1/staff/avatar-items/**").hasAnyRole("STAFF", "ADMIN")
                        .requestMatchers("/api/v1/admin/avatar-items/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/v1/vocabulary").hasRole("STUDENT")
                        .requestMatchers(HttpMethod.GET, "/api/v1/vocabulary/*").hasRole("STUDENT")
                        .requestMatchers(HttpMethod.POST, "/api/v1/vocabulary/*/learned").hasRole("STUDENT")
                        .requestMatchers(HttpMethod.GET, "/api/v1/grammar-lessons/**").hasRole("STUDENT")
                        .requestMatchers(HttpMethod.POST, "/api/v1/grammar-lessons/*/complete").hasRole("STUDENT")
                        .requestMatchers(HttpMethod.GET, "/api/v1/listening-lessons/**").hasRole("STUDENT")
                        .requestMatchers(HttpMethod.POST, "/api/v1/listening-lessons/*/attempts").hasRole("STUDENT")
                        .requestMatchers(HttpMethod.GET, "/api/v1/reading-lessons/**").hasRole("STUDENT")
                        .requestMatchers(HttpMethod.POST, "/api/v1/reading-lessons/*/attempts").hasRole("STUDENT")
                        .requestMatchers(HttpMethod.GET, "/api/v1/quizzes/**").hasRole("STUDENT")
                        .requestMatchers(HttpMethod.POST, "/api/v1/quizzes/*/attempts").hasRole("STUDENT")
                        .requestMatchers(HttpMethod.POST, "/api/v1/admin/content/*/publish-all").hasRole("ADMIN")
                        .requestMatchers("/api/v1/admin/content/*/*/publish").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/admin/content/*/*").hasRole("ADMIN")
                        .requestMatchers("/api/v1/admin/**").hasAnyRole("STAFF", "ADMIN")
                        .requestMatchers("/api/v1/me", "/api/v1/dashboard", "/api/v1/progress/me").hasRole("STUDENT")
                        .requestMatchers("/api/v1/**").authenticated()
                        .anyRequest().permitAll())
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
