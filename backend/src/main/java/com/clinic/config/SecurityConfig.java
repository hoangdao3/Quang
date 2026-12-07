package com.clinic.config;

import com.service.sys_srv.service.JwtService;
import com.service.sys_srv.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.OncePerRequestFilter;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, JwtService jwtService,
            UserRepository users, AuthenticationProvider authenticationProvider,
            @Value("${app.frontend-url}") String frontendUrl) throws Exception {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(List.of(frontendUrl, "http://127.0.0.1:4200"));
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("*"));
        cors.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource corsSource = new UrlBasedCorsConfigurationSource();
        corsSource.registerCorsConfiguration("/**", cors);
        OncePerRequestFilter jwtFilter = new OncePerRequestFilter() {
            @Override
            protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                    FilterChain chain) throws ServletException, IOException {
                String header = request.getHeader("Authorization");
                if (header != null && header.startsWith("Bearer ")) {
                    try {
                        String token = header.substring(7);
                        String email = jwtService.extractUsername(token);
                        var user = users.findByEmail(email).orElseThrow();
                        if (!user.isActive() || !jwtService.isTokenValid(token)) throw new IllegalArgumentException();
                        var auth = new UsernamePasswordAuthenticationToken(email, null, jwtService.extractAuthorities(token));
                        SecurityContextHolder.getContext().setAuthentication(auth);
                    } catch (Exception e) {
                        SecurityContextHolder.clearContext();
                        response.sendError(401, "Invalid or expired token");
                        return;
                    }
                }
                chain.doFilter(request, response);
            }
        };
        return http.cors(c -> c.configurationSource(corsSource))
            .csrf(c -> c.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authenticationProvider(authenticationProvider)
            .exceptionHandling(e -> e.authenticationEntryPoint((req, res, ex) -> res.sendError(401)))
            .authorizeHttpRequests(a -> a
                .requestMatchers("/auth/login", "/auth/register/patient", "/swagger-ui/**", "/swagger-ui.html",
                        "/v3/api-docs/**", "/actuator/health", "/ws-chat/**", "/uploads/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/branches", "/branches/simple", "/users/doctors", "/users/doctors/simple",
                        "/doctor-profiles/specialties", "/slots/**", "/services/simple", "/products/simple",
                        "/products/categories", "/products/{id}", "/api/v1/payment/vnpay-return*").permitAll()
                .requestMatchers(HttpMethod.POST, "/products/search").permitAll()
                .requestMatchers(HttpMethod.POST, "/products").hasAuthority("admin")
                .requestMatchers(HttpMethod.PUT, "/products/**").hasAuthority("admin")
                .requestMatchers(HttpMethod.DELETE, "/products/**").hasAuthority("admin")
                .requestMatchers(HttpMethod.PATCH, "/inventory/**").hasAnyAuthority("admin", "staff")
                .requestMatchers("/bills/*/mark-paid", "/bills/staff-purchase").hasAnyAuthority("admin", "staff")
                .requestMatchers(HttpMethod.GET, "/users/getId", "/users/{id}").authenticated()
                .requestMatchers(HttpMethod.POST, "/users/avatar").authenticated()
                .requestMatchers("/auth/register/staff", "/users/**", "/reports/**").hasAuthority("admin")
                .requestMatchers("/api/forecast/**").hasAnyAuthority("admin", "staff")
                .anyRequest().authenticated())
            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class).build();
    }
}
