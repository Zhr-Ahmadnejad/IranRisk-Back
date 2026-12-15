package ir.riskstrategy.security;

import ir.riskstrategy.common.error.ApiErrorWriter;
import ir.riskstrategy.common.error.ErrorCode;
import ir.riskstrategy.config.IranRiskProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private final IranRiskProperties properties;
    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final OriginCsrfFilter originCsrfFilter;
    private final ApiErrorWriter errorWriter;

    public SecurityConfig(
            IranRiskProperties properties,
            JwtAuthenticationFilter jwtAuthenticationFilter,
            OriginCsrfFilter originCsrfFilter,
            ApiErrorWriter errorWriter
    ) {
        this.properties = properties;
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.originCsrfFilter = originCsrfFilter;
        this.errorWriter = errorWriter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // Stateless bearer API. The refresh cookie is protected by OriginCsrfFilter,
                // which requires the exact panel Origin and a custom request header.
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .headers(headers -> {
                    headers.contentTypeOptions(content -> {});
                    headers.frameOptions(HeadersConfigurer.FrameOptionsConfig::deny);
                    headers.referrerPolicy(referrer -> referrer.policy(
                            org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN
                    ));
                    if (properties.getSecurity().isHstsEnabled()) {
                        headers.httpStrictTransportSecurity(hsts -> hsts.includeSubDomains(true).maxAgeInSeconds(31_536_000));
                    } else {
                        headers.httpStrictTransportSecurity(HeadersConfigurer.HstsConfig::disable);
                    }
                })
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/admin/v1/auth/login").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/admin/v1/auth/refresh").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/admin/v1/auth/logout").permitAll()
                        .requestMatchers("/error").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/public/**").permitAll()
                        .requestMatchers("/api/admin/**").hasRole("SUPER_ADMIN")
                        .anyRequest().denyAll()
                )
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint((request, response, authException) ->
                                errorWriter.write(request, response, HttpStatus.UNAUTHORIZED, ErrorCode.UNAUTHORIZED, "Authentication is required."))
                        .accessDeniedHandler((request, response, accessDeniedException) ->
                                errorWriter.write(request, response, HttpStatus.FORBIDDEN, ErrorCode.FORBIDDEN, "Access denied."))
                )
                .addFilterBefore(originCsrfFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        List<String> publicOrigins = java.util.stream.Stream.concat(
        properties.getSecurity().getCors().publicOriginList().stream(),
        properties.getSecurity().getCors().originList().stream()
).distinct().toList();
        if (!publicOrigins.isEmpty()) {
            CorsConfiguration publicApi = new CorsConfiguration();
            publicApi.setAllowedOrigins(publicOrigins);
            publicApi.setAllowedMethods(List.of("GET", "OPTIONS"));
            publicApi.setAllowedHeaders(List.of("Authorization","Content-Type", "Accept"));
            publicApi.setAllowCredentials(false);
            publicApi.setMaxAge(3600L);
            source.registerCorsConfiguration("/api/public/**", publicApi);
        }
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(properties.getSecurity().getCors().originList());
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type", properties.getSecurity().getCsrfHeader()));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
