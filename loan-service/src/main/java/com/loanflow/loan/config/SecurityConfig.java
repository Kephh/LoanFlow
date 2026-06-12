package com.loanflow.loan.config;

import com.loanflow.common.security.JwtAuthenticationFilter;
import com.loanflow.common.security.JwtUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Value("${jwt.secret}")
    private String jwtSecret;

    @Value("${jwt.expiration-ms:3600000}")
    private long jwtExpirationMs;

    @Bean
    public JwtUtil jwtUtil() {
        return new JwtUtil(jwtSecret, jwtExpirationMs);
    }

    @Bean
    public JwtAuthenticationFilter jwtAuthenticationFilter() {
        return new JwtAuthenticationFilter(jwtUtil());
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                // Swagger / OpenAPI
                .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                // Actuator health
                .requestMatchers("/actuator/health/**").permitAll()
                // Borrower endpoints
                .requestMatchers(HttpMethod.POST, "/api/v1/loans").hasRole("BORROWER")
                .requestMatchers(HttpMethod.GET, "/api/v1/loans/my").hasRole("BORROWER")
                // Loan Officer endpoints
                .requestMatchers(HttpMethod.GET, "/api/v1/loans").hasRole("LOAN_OFFICER")
                .requestMatchers(HttpMethod.PUT, "/api/v1/loans/*/review").hasRole("LOAN_OFFICER")
                .requestMatchers(HttpMethod.PUT, "/api/v1/loans/*/send-to-underwriting").hasRole("LOAN_OFFICER")
                // History — officers and underwriters
                .requestMatchers(HttpMethod.GET, "/api/v1/loans/*/history").hasAnyRole("LOAN_OFFICER", "UNDERWRITER")
                // Single loan view — any authenticated user (service layer enforces borrower scoping)
                .requestMatchers(HttpMethod.GET, "/api/v1/loans/*").authenticated()
                // Everything else
                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtAuthenticationFilter(), UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
