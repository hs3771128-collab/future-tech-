package com.futuretech.shared.infrastructure.config;

import com.futuretech.auth.domain.Role;
import com.futuretech.auth.domain.User;
import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;

import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private static final Logger log = LoggerFactory.getLogger(SecurityConfig.class);

    private final UserRepository userRepository;
    private final JwtTokenProvider jwtTokenProvider;
    private final AuthorityMapper authorityMapper;
    private final ObjectMapper objectMapper;

    public SecurityConfig(UserRepository userRepository, JwtTokenProvider jwtTokenProvider,
                          AuthorityMapper authorityMapper, ObjectMapper objectMapper) {
        this.userRepository = userRepository;
        this.jwtTokenProvider = jwtTokenProvider;
        this.authorityMapper = authorityMapper;
        this.objectMapper = objectMapper;
    }

    @Bean
    public UserDetailsService userDetailsService() {
        return email -> userRepository.findByEmailIgnoreCase(email)
                .map(user -> org.springframework.security.core.userdetails.User.builder()
                        .username(user.getEmail())
                        .password(user.getPassword())
                        .authorities(authorityMapper.getAuthorities(user.getRoles()))
                        .build())
                .orElseThrow(() -> new UsernameNotFoundException("User not found with email: " + email));
    }

    @Bean
    public JwtCookieFilter jwtCookieFilter() {
        return new JwtCookieFilter(jwtTokenProvider, userRepository, authorityMapper);
    }

    @Bean
    public JwtAuthFilter jwtAuthFilter() {
        return new JwtAuthFilter(jwtTokenProvider, userRepository, authorityMapper, objectMapper);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf
                        .ignoringRequestMatchers("/api/**", "/lecturer/**", "/student/**",
                                "/generator/**", "/counselor/**", "/logout")
                )
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )
                .addFilterBefore(jwtCookieFilter(), UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(jwtAuthFilter(), UsernamePasswordAuthenticationFilter.class)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/index", "/login", "/signup", "/favicon.ico", "/error").permitAll()
                        .requestMatchers("/css/**", "/js/**", "/images/**", "/webjars/**").permitAll()
                        .requestMatchers("/api/auth/**", "/api/auth/session/**", "/api/public/**").permitAll()
                        .requestMatchers("/swagger-ui/**", "/v3/api-docs/**").permitAll()

                        // Web (Thymeleaf) routes
                        .requestMatchers("/lecturer/**").hasRole("LECTURER")
                        .requestMatchers("/student/**").hasAuthority("profile:read")
                        .requestMatchers("/admin/**").hasAnyAuthority("student:write", "enrollment:approve", "finance:manage", "canteen:manage", "academics:write")
                        .requestMatchers("/canteen/**").hasAuthority("canteen:read")
                        .requestMatchers("/finance/**").hasRole("FINANCE")
                        .requestMatchers("/generator/**").hasRole("LEAD_GENERATOR")
                        .requestMatchers("/counselor/**").hasRole("ADMISSION_COUNSELOR")
                        .requestMatchers("/helpdesk/**").hasRole("HELPDESK")

                        // Android REST API routes (defense-in-depth)
                        .requestMatchers("/api/generator/**").hasRole("LEAD_GENERATOR")
                        .requestMatchers("/api/counselor/**").hasRole("ADMISSION_COUNSELOR")
                        .requestMatchers("/api/lecturer/**").hasRole("LECTURER")
                        .requestMatchers("/api/admin/leadmgmt/**").hasAuthority("admin:write")
                        .requestMatchers("/api/admin/crm/**").hasAuthority("crm:read")
                        .requestMatchers("/api/admin/testimonials/**").hasAuthority("user:write")
                        .requestMatchers("/api/admin/features/**").hasAuthority("user:write")
                        .requestMatchers("/api/admin/students/**").hasAuthority("admin:write")
                        .requestMatchers("/api/finance/**").hasAuthority("finance:read")
                        .requestMatchers("/api/academics/**").hasAuthority("academics:read")
                        .requestMatchers("/api/canteen/**").hasAuthority("canteen:read")
                        .requestMatchers("/api/support/**").authenticated()
                        .requestMatchers("/api/notifications/**").authenticated()
                        .requestMatchers("/api/students/**").hasAuthority("student:read")
                        .requestMatchers("/api/student/**").hasAuthority("profile:read")
                        .requestMatchers("/api/testimonials/**").authenticated()
                        .requestMatchers("/api/uploads/**").authenticated()
                        .requestMatchers("/api/exams/**").authenticated()
                        .requestMatchers("/api/attendance/**").authenticated()
                        .requestMatchers("/api/lecturers/**").hasAuthority("student:write")
                        .requestMatchers("/api/public/**").permitAll()

                        // Fallback
                        .requestMatchers("/api/**").authenticated()
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/login")
                        .loginProcessingUrl("/login")
                        .successHandler(jwtAuthenticationSuccessHandler())
                        .failureUrl("/login?error=true")
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutRequestMatcher(new AntPathRequestMatcher("/logout"))
                        .logoutSuccessUrl("/login?logout=true")
                        .addLogoutHandler((request, response, authentication) -> {
                            Cookie cookie = new Cookie("jwt_token", null);
                            cookie.setPath("/");
                            cookie.setHttpOnly(true);
                            cookie.setMaxAge(0);
                            response.addCookie(cookie);
                            log.info("JWT cookie cleared on logout");
                        })
                        .permitAll()
                )
                .headers(headers -> headers
                        .frameOptions(frame -> frame.sameOrigin())
                        .cacheControl(cache -> cache.disable())
                );

        return http.build();
    }

    @Bean
    public AuthenticationSuccessHandler jwtAuthenticationSuccessHandler() {
        return (request, response, authentication) -> {
            Collection<? extends GrantedAuthority> authorities = authentication.getAuthorities();
            String redirectUrl = "/";

            boolean isAdmin = authorities.stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
            boolean isStudent = authorities.stream().anyMatch(a -> a.getAuthority().equals("ROLE_STUDENT"));
            boolean isLecturer = authorities.stream().anyMatch(a -> a.getAuthority().equals("ROLE_LECTURER"));
            boolean isCanteen = authorities.stream().anyMatch(a -> a.getAuthority().equals("ROLE_CANTEEN_STAFF"));
            boolean isFinance = authorities.stream().anyMatch(a -> a.getAuthority().equals("ROLE_FINANCE"));
            boolean isLeadGenerator = authorities.stream().anyMatch(a -> a.getAuthority().equals("ROLE_LEAD_GENERATOR"));
            boolean isAdmissionCounselor = authorities.stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMISSION_COUNSELOR"));
            boolean isHelpdesk = authorities.stream().anyMatch(a -> a.getAuthority().equals("ROLE_HELPDESK"));

            if (isAdmin) redirectUrl = "/admin/dashboard";
            else if (isStudent) redirectUrl = "/student/dashboard";
            else if (isLecturer) redirectUrl = "/lecturer/dashboard";
            else if (isFinance) redirectUrl = "/finance/dashboard";
            else if (isCanteen) redirectUrl = "/canteen/dashboard";
            else if (isLeadGenerator) redirectUrl = "/generator/dashboard";
            else if (isAdmissionCounselor) redirectUrl = "/counselor/dashboard";
            else if (isHelpdesk) redirectUrl = "/helpdesk/dashboard";

            String email = authentication.getName();
            userRepository.findByEmailIgnoreCase(email).ifPresent(user -> {
                Set<String> roleNames = user.getRoles().stream().map(Role::getName).collect(Collectors.toSet());
                String token = jwtTokenProvider.generateToken(
                        user.getId(), user.getEmail(), roleNames.stream().toList());

                Cookie jwtCookie = new Cookie("jwt_token", token);
                jwtCookie.setPath("/");
                jwtCookie.setHttpOnly(true);
                jwtCookie.setMaxAge((int) (86400000 / 1000));
                response.addCookie(jwtCookie);

                log.info("JWT cookie set for user: {}", email);
            });

            if (!response.isCommitted()) {
                response.sendRedirect(request.getContextPath() + redirectUrl);
            }
        };
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
