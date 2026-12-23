package com.buildpc.common.security;

import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.security.autoconfigure.actuate.web.servlet.EndpointRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.servlet.HandlerExceptionResolver;

@Configuration(proxyBeanMethods = false)
@EnableMethodSecurity
class SecurityConfig {

    @Bean
    SecurityFilterChain apiSecurity(HttpSecurity http,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver errors) throws Exception {
        return http
                .authorizeHttpRequests(requests -> requests
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(EndpointRequest.toAnyEndpoint()).permitAll()
                        .requestMatchers("/api/docs/**", "/api/openapi/**", "/api/swagger-ui/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/status", "/api/v1/shop-info",
                                "/api/v1/categories", "/api/v1/brands",
                                "/api/v1/images/{name}", "/api/v1/products", "/api/v1/products/{slug}",
                                "/api/v1/products/{slug}/reviews",
                                "/api/v1/categories/{slug}/filters", "/api/v1/search/suggestions",
                                "/api/v1/shipping/quote", "/api/v1/builder/parts",
                                "/api/v1/builder/suggestions", "/api/v1/builds/shared/{code}",
                                "/api/v1/promotions", "/api/v1/articles", "/api/v1/articles/{slug}",
                                "/api/v1/banners").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/builder/check", "/api/v1/builder/recommend",
                                "/api/v1/contact",
                                "/api/v1/marketing/unsubscribe",
                                "/api/v1/webhooks/payments/{provider}",
                                "/api/v1/webhooks/shipping/{carrier}").permitAll()
                        .requestMatchers("/api/v1/fake-gateway/{reference}",
                                "/api/v1/fake-carrier/{trackingCode}").permitAll()
                        // Why: a browser cannot send a header here, so the token comes as the first message.
                        .requestMatchers(HttpMethod.GET, "/api/v1/chat").permitAll()
                        .requestMatchers("/api/v1/cart", "/api/v1/cart/items", "/api/v1/cart/items/{variantId}")
                        .permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/login", "/api/v1/auth/refresh",
                                "/api/v1/auth/logout", "/api/v1/auth/register", "/api/v1/auth/register/confirm",
                                "/api/v1/auth/password/forgot", "/api/v1/auth/password/reset").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(server -> server
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(authorities()))
                        .authenticationEntryPoint((request, response, ex) ->
                                errors.resolveException(request, response, null, ex)))
                .exceptionHandling(handling -> handling
                        .authenticationEntryPoint((request, response, ex) ->
                                errors.resolveException(request, response, null, ex))
                        .accessDeniedHandler((request, response, ex) ->
                                errors.resolveException(request, response, null, ex)))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // Why: access tokens travel in a header; endpoints that read a cookie use WebOriginGuard.
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .build();
    }

    private static JwtAuthenticationConverter authorities() {
        var permissions = new JwtGrantedAuthoritiesConverter();
        permissions.setAuthoritiesClaimName(AccessTokenClaims.PERMISSIONS);
        permissions.setAuthorityPrefix("");
        var converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(permissions);
        return converter;
    }
}
