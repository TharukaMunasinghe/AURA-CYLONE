package com.auraceylon.auraceylon.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;
import org.springframework.security.web.savedrequest.RequestCache;
import org.springframework.security.web.savedrequest.SavedRequest;
import org.springframework.security.web.util.matcher.AndRequestMatcher;
import org.springframework.security.web.util.matcher.NegatedRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestHeaderRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    // Only remember the *original* URL when it's a top-level HTML navigation
    // (e.g. /trace/BATCH-2026-001). This prevents silent asset requests
    // like /favicon.ico, /images/x.jpg, or XHR calls from hijacking the
    // post-login redirect.
    private final RequestCache requestCache = buildHtmlNavigationRequestCache();

    private static RequestCache buildHtmlNavigationRequestCache() {
        HttpSessionRequestCache cache = new HttpSessionRequestCache();
        RequestMatcher htmlAccept = new RequestHeaderRequestMatcher("Accept", "text/html");
        RequestMatcher notFavicon = new NegatedRequestMatcher(new AntPathRequestMatcher("/favicon.ico"));
        RequestMatcher notStatic  = new NegatedRequestMatcher(new OrRequestMatcher(
                new AntPathRequestMatcher("/css/**"),
                new AntPathRequestMatcher("/js/**"),
                new AntPathRequestMatcher("/images/**"),
                new AntPathRequestMatcher("/uploads/**"),
                new AntPathRequestMatcher("/qr/**"),
                new AntPathRequestMatcher("/static/**")
        ));
        cache.setRequestMatcher(new AndRequestMatcher(htmlAccept, notFavicon, notStatic));
        return cache;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .requestCache(rc -> rc.requestCache(requestCache))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/", "/login", "/register",
                                "/support/**",
                                "/favicon.ico",
                                "/batches", "/batch/**",
                                "/trace", "/trace/**",
                                "/farmer/public/**",
                                "/shop/**",
                                "/uploads/**",
                                "/qr/**",
                                "/css/**", "/js/**", "/images/**", "/static/**",
                                "/error/**"
                        ).permitAll()
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .requestMatchers("/membership/**").authenticated()
                        .requestMatchers("/farmer/**").hasRole("FARMER")
                        .requestMatchers("/b2b/**").hasRole("BULK_BUYER")
                        .requestMatchers("/customer/**").hasRole("CUSTOMER")
                        .requestMatchers("/ads/**").authenticated()
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/login")
                        .loginProcessingUrl("/login")
                        .usernameParameter("email")
                        .passwordParameter("password")
                        // ── Success: return to the originally-requested
                        // protected page (e.g. a scanned /trace/BATCH-xxx URL)
                        // if one exists, otherwise land on the role dashboard.
                        .successHandler((request, response, authentication) -> {
                            SavedRequest saved = requestCache.getRequest(request, response);
                            if (saved != null) {
                                requestCache.removeRequest(request, response);
                                String target = saved.getRedirectUrl();
                                // Only follow the saved request if it clearly
                                // points to an HTML page — never jump straight
                                // to a static asset like /favicon.ico.
                                if (target != null && !target.matches(".*\\.(ico|png|jpg|jpeg|gif|svg|css|js|map|webp)(\\?.*)?$")) {
                                    response.sendRedirect(target);
                                    return;
                                }
                            }

                            String redirectUrl = "/";
                            for (var auth2 : authentication.getAuthorities()) {
                                String role = auth2.getAuthority();
                                if (role.equals("ROLE_ADMIN")) {
                                    redirectUrl = "/admin/dashboard";
                                    break;
                                } else if (role.equals("ROLE_FARMER")) {
                                    redirectUrl = "/farmer/dashboard";
                                    break;
                                } else if (role.equals("ROLE_BULK_BUYER")) {
                                    redirectUrl = "/b2b/dashboard";
                                    break;
                                } else if (role.equals("ROLE_CUSTOMER")) {
                                    // Customers land on the shop — their natural home
                                    redirectUrl = "/shop";
                                    break;
                                }
                            }
                            response.sendRedirect(redirectUrl);
                        })
                        // ── Failure: check if deactivated or just wrong password ──
                        // Check both exception and its cause since Spring Security
                        // sometimes wraps DisabledException inside another exception
                        .failureHandler((request, response, exception) -> {
                            boolean isDisabled =
                                    exception instanceof DisabledException ||
                                            (exception.getCause() instanceof DisabledException);

                            if (isDisabled) {
                                // Get the reason message from whichever level has it
                                String msg = exception instanceof DisabledException
                                        ? exception.getMessage()
                                        : exception.getCause().getMessage();
                                // Store in session so login page can display it
                                request.getSession().setAttribute("loginError", msg);
                                response.sendRedirect("/login?disabled=true");
                            } else {
                                response.sendRedirect("/login?error=true");
                            }
                        })
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout=true")
                        .permitAll()
                )
                .csrf(csrf -> csrf.disable());

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }
}