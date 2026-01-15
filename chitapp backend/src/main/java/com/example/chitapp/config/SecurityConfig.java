package com.example.chitapp.config;

import com.example.chitapp.service.CustomUserDetailsService;
import com.example.chitapp.util.JwtAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private final CustomUserDetailsService userDetailsService;
    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public SecurityConfig(CustomUserDetailsService userDetailsService,
                          JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.userDetailsService = userDetailsService;
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()

                        // 1. SPECIFIC PROTECTED ROUTE FIRST
                        .requestMatchers("/api/auth/change-password").authenticated()

                        // 2. PUBLIC AUTH ROUTES SECOND
                        .requestMatchers("/api/auth/login",
                                "/api/auth/register",
                                "/api/auth/forgot-password",
                                "/api/auth/reset-password").permitAll()

                        // 3. SHARED ROUTES ✅ ADD THIS LINE ONLY!
                        .requestMatchers("/api/admin/my-plans").hasAnyRole("ADMIN", "MEMBER")
                        .requestMatchers("/api/admin/memberships/**").hasAnyRole("ADMIN", "MEMBER")
                        .requestMatchers("/api/admin/auctions/request").hasAnyRole("ADMIN", "MEMBER")
                        .requestMatchers("/api/admin/installments/*/request-payment").hasAnyRole("ADMIN", "MEMBER")
                        .requestMatchers("/api/admin/notifications/member/**").hasAnyRole("ADMIN", "MEMBER")  // ✅ NEW LINE!

                        // 4. ADMIN ONLY
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")

                        // 5. MEMBER ONLY
                        .requestMatchers("/api/member/**").hasRole("MEMBER")

                        .anyRequest().authenticated()
                )
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();

        // Allow the React Frontend
//        config.setAllowedOriginPatterns(List.of("http://localhost:5173"));
        config.setAllowedOriginPatterns(List.of(
                "http://localhost:5173",
                "http://10.53.194.1:5173"
        ));


        // Methods allowed
        config.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS"));

        // Headers allowed - using "*" is okay for dev, but specific is better
        config.setAllowedHeaders(List.of("*"));

        // Allow Cookies/Auth headers
        config.setAllowCredentials(true);

        // ✅ CRITICAL FOR PDF/EXCEL DOWNLOADS
        // This allows Axios to read the filename from headers
        config.setExposedHeaders(Arrays.asList(
                "Content-Disposition",
                "Content-Type",
                "Authorization",
                "X-Suggested-Filename"
        ));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    public AuthenticationManager authenticationManager() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return new ProviderManager(provider);
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}