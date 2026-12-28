package com.grioteproject.platform.shared.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * Which routes are open, and how a caller proves who they are: a bearer access token this API
 * signed at sign-in. The refresh token travels in an HttpOnly cookie that only the
 * {@code /api/auth} routes read.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final String[] corsOrigins;

    public SecurityConfig(@Value("${app.cors.allowed-origins:http://localhost:5173}") String origins) {
        this.corsOrigins = origins.split(",");
    }

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, JwtRoleConverter roleConverter,
                                    SecurityErrorWriter errors) throws Exception {
        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            // No CSRF token: writes are authorised by a bearer header a foreign site cannot set,
            // and the one cookie (the refresh token) is SameSite=Strict and only read on /api/auth.
            .csrf(csrf -> csrf.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            // Rejections happen in this chain, never in a controller, so the error body has
            // to be written here or the client gets a bare status and an empty response.
            .exceptionHandling(handling -> handling
                    .authenticationEntryPoint(errors)
                    .accessDeniedHandler(errors))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/actuator/health/**", "/actuator/prometheus", "/error").permitAll()
                .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()

                .requestMatchers(HttpMethod.PUT, "/api/auth/change-password").authenticated()
                .requestMatchers("/api/auth/**").permitAll()

                // Every admin method also carries @PreAuthorize; these matchers are the second
                // lock, so a method someone forgets to annotate is still not an open door.
                .requestMatchers("/api/stats/**", "/api/analytics/**", "/api/depots/stats/**").hasRole("ADMIN")
                .requestMatchers("/api/announcements/admin/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PATCH, "/api/depots/*/approve", "/api/depots/*/reject", "/api/depots/*/request-changes",
                        "/api/depots/*/archive", "/api/depots/*/unarchive").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PATCH, "/api/articles/*/approve", "/api/articles/*/reject",
                        "/api/articles/*/archive", "/api/articles/*/unarchive").hasRole("ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/articles").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PATCH, "/api/articles/*", "/api/articles/*/submit").hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/articles/*").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/comments/reported").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PATCH, "/api/comments/*/dismiss-reports").hasRole("ADMIN")
                // A member who does not find their field or keyword adds it; the back office reviews what was added.
                .requestMatchers(HttpMethod.POST, "/api/categories/proposals", "/api/tags/proposals", "/api/institutions/proposals").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/categories", "/api/tags", "/api/institutions").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PATCH, "/api/categories/*", "/api/tags/*", "/api/institutions/*").hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/categories/*", "/api/tags/*", "/api/institutions/*").hasRole("ADMIN")

                // The public side: reading what has been published is what brings people in.
                .requestMatchers(HttpMethod.GET, "/api/categories", "/api/tags", "/api/institutions").permitAll()
                // What describes a thesis is public; its full text, the download, asks for a signed-in member.
                .requestMatchers(HttpMethod.GET, "/api/depots", "/api/depots/*", "/api/depots/*/documents").permitAll()
                // The browser saves a document from a plain link, which carries a signed ticket instead of the token.
                .requestMatchers(HttpMethod.GET, "/api/depots/*/documents/*/file").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/announcements", "/api/announcements/*").permitAll()
                .requestMatchers("/api/announcements/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/articles/mine").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/articles", "/api/articles/count", "/api/articles/*",
                        "/api/articles/*/comments").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/authors/*").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/files/*").permitAll()
                // Every visitor needs the changed texts and pictures; the library and the writes are the team's.
                .requestMatchers(HttpMethod.GET, "/api/seo/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/site").permitAll()
                .requestMatchers("/api/site", "/api/site/**").hasRole("ADMIN")

                // A member's own account is theirs; every other /api/users route is the back office's.
                .requestMatchers("/api/users/me", "/api/users/me/**").authenticated()
                .requestMatchers("/api/users", "/api/users/**").hasRole("ADMIN")

                .anyRequest().authenticated())
            // The resource server keeps its own pair, or a bad token would answer with the
            // bare bearer-token default instead of the body every other failure uses.
            .oauth2ResourceServer(oauth -> oauth
                    .jwt(jwt -> jwt.jwtAuthenticationConverter(roleConverter))
                    .authenticationEntryPoint(errors)
                    .accessDeniedHandler(errors));

        return http.build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of(corsOrigins));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        // The refresh token is a cookie: the browser sends it only if the answer allows credentials.
        config.setAllowCredentials(true);
        config.setMaxAge(86_400L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
