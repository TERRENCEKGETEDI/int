package com.mrms.bl.config;

import com.mrms.bl.security.JwtAuthenticationFilter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity // THIS REPLACES YOUR NODE.JS ROLE MIDDLEWARE
public class SecurityConfig {

    @Autowired
    private JwtAuthenticationFilter jwtAuthFilter;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(10);
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                // 1. Disable CSRF (Crucial for Postman and testing POST requests)
                .csrf(csrf -> csrf.disable())

                // 2. Handle CORS (So your frontend can talk to the backend)
                .cors(cors -> cors.disable())

                // 3. Set Session to Stateless
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                // 4. Handle Unauthorized and Forbidden exceptions
                .exceptionHandling(exceptions -> exceptions
                        // Catch users who aren't logged in at all (401)
                        .authenticationEntryPoint((request, response, authException) -> {
                            response.sendRedirect("/login");
                        })
                        // Catch users who are logged in but lack the right role (403)
                        .accessDeniedHandler((request, response, accessDeniedException) -> {
                            response.sendRedirect("/login?error=forbidden");
                        })
                )

                // 5. Configure route protections
                .authorizeHttpRequests(auth -> auth
                        // Allow static assets
                        .requestMatchers("/css/**", "/js/**", "/images/**").permitAll()

                        // Public pages (error included to show custom 403 pages if needed)
                        .requestMatchers("/", "/index", "/login", "/register", "/error").permitAll()

                        // Allow the API endpoints inside the AuthController
                        .requestMatchers("/auth/**").permitAll()

                        // Protect the rest of the MRMS system
                        .anyRequest().authenticated()
                )
                // Add your custom JWT filter
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}