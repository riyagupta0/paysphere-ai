package com.payflow.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * PHASE 0 security configuration.
 *
 * <p>The API is stateless (no sessions, CSRF disabled). Until JWT authentication
 * is introduced in Phase 2, endpoints are permitted so the skeleton is runnable
 * and Swagger/Actuator are reachable. This bean is REPLACED by real JWT + RBAC
 * enforcement in Phase 2 &mdash; it is intentionally permissive only at this stage.
 */
@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> {})
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll());
        return http.build();
    }
}
