package com.whatsapp.ai;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(
                    "/webhook/**",
                    "/swagger-ui/**",
                    "/v3/api-docs/**",
                    "/api/payments/**",
                        "/api/orders/**",
                    "/api/categories/**",
                    "/api/products/**"
                ).permitAll()
                .anyRequest().authenticated()
            );
        return http.build();
    }
}