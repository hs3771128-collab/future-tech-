package com.futuretech.shared.infrastructure.config;

import com.futuretech.auth.infrastructure.persistence.UserRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Collection;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final UserRepository userRepository;

    public SecurityConfig(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Bean
    public UserDetailsService userDetailsService() {
        return email -> userRepository.findByEmailIgnoreCase(email)
                .map(user -> org.springframework.security.core.userdetails.User.builder()
                        .username(user.getEmail())
                        .password(user.getPassword())
                        .authorities(user.getRoles().stream()
                                .map(role -> "ROLE_" + role.getName().toUpperCase()) // Ensure ROLE_ prefix
                                .toArray(String[]::new))
                        .build())
                .orElseThrow(() -> new UsernameNotFoundException("User not found with email: " + email));
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf
                        .ignoringRequestMatchers("/api/**")  // Disable CSRF only for API endpoints
                )
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
                // FIX: Ensure the security context is explicitly saved to prevent redirect loops
                .securityContext(context -> context.requireExplicitSave(false))
                .authorizeHttpRequests(auth -> auth
                        // FIX: Removed the trailing comma and space from favicon.ico path
                        .requestMatchers("/", "/login", "/signup", "/favicon.ico", "/error").permitAll()
                        // Allow access to static resources
                        .requestMatchers("/css/**", "/js/**", "/images/**", "/webjars/**").permitAll()
                        // Allow Public API access for registration
                        .requestMatchers("/api/auth/**").permitAll()

                        // Role-based access
                        .requestMatchers("/student/**").hasRole("STUDENT")
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        // Canteen endpoints
                        .requestMatchers("/canteen/**").hasAnyRole("ADMIN", "CANTEEN_STAFF", "STUDENT")
                        // API endpoints - allow method-level security to handle authorization
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/students/**").hasAnyRole("ADMIN", "STAFF", "STUDENT")
                        .requestMatchers("/api/finance/**").hasAnyRole("ADMIN", "FINANCE", "STAFF")
                        .requestMatchers("/api/academics/**").hasAnyRole("ADMIN", "STAFF", "STUDENT")
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/login")                // Yeh aapke Controller ka @GetMapping("/login") hai
                        .loginProcessingUrl("/login")       // Yeh woh rasta hai jahan HTML form post hoga
                        .successHandler(customAuthenticationSuccessHandler())  // Use custom success handler
                        .failureUrl("/login?error=true")    // Agar galat password ho toh yahan bhejo
                        .permitAll()

                )
                .logout(logout -> logout
                        .logoutUrl("/logout")                           // POST endpoint for logout
                        .logoutSuccessUrl("/login?logout=true")         // Redirect after successful logout
                        .invalidateHttpSession(true)                    // Invalidate HTTP session
                        .clearAuthentication(true)                      // Clear authentication
                        .deleteCookies("JSESSIONID", "remember-me")     // Delete session cookies
                        .permitAll()
                )
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
                        .maximumSessions(1)                             // Only one session per user
                        .maxSessionsPreventsLogin(false)                // New login invalidates old session
                        .expiredUrl("/login?expired=true")              // Redirect if session expired
                )
                .headers(headers -> headers
                        .frameOptions(frame -> frame.sameOrigin())
                        .cacheControl(cache -> cache.disable())         // Prevent caching of secured pages
                );

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationSuccessHandler customAuthenticationSuccessHandler() {
        return new AuthenticationSuccessHandler() {
            @Override
            public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                                Authentication authentication) throws IOException, ServletException {

                Collection<? extends GrantedAuthority> authorities = authentication.getAuthorities();
                String redirectUrl = "/";

                System.out.println("=== Authentication Success Handler Called ===");
                System.out.println("User: " + authentication.getName());
                System.out.println("Authorities: " + authorities);

                // Clear existing session flags
                request.getSession().removeAttribute("userRole");

                // Optimized Role Check
                boolean isAdmin = authorities.stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
                boolean isStudent = authorities.stream().anyMatch(a -> a.getAuthority().equals("ROLE_STUDENT"));
                boolean isCanteen = authorities.stream().anyMatch(a -> a.getAuthority().equals("ROLE_CANTEEN_STAFF"));

                if (isAdmin) {
                    redirectUrl = "/admin/dashboard";
                    request.getSession().setAttribute("userRole", "ADMIN");
                } else if (isStudent) {
                    redirectUrl = "/student/dashboard";
                    request.getSession().setAttribute("userRole", "STUDENT");
                } else if (isCanteen) {
                    redirectUrl = "/canteen/menu";
                    request.getSession().setAttribute("userRole", "CANTEEN_STAFF");
                }

                System.out.println("Final redirect URL: " + redirectUrl);

                // FIX: Removed Thread.sleep (not allowed in production)
                // and used a standard redirect.
                if (!response.isCommitted()) {
                    response.sendRedirect(request.getContextPath() + redirectUrl);
                }
            }
        };
    }
}