package com.biblioteca.principal.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Basic Auth con UN solo usuario que sale de variables de entorno (APP_USER y APP_PASS).
 * Sin roles, sin tabla de usuarios y sin JWT.
 *  - GET  -> públicos (catálogo)
 *  - resto (POST...) -> requieren credenciales: sin credenciales o con credenciales malas = 401
 */
@Configuration
@EnableWebSecurity
public class SecurityConfiguration {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(sesion -> sesion.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/error").permitAll()
                        .requestMatchers(HttpMethod.GET, "/**").permitAll()
                        .anyRequest().authenticated())
                .httpBasic(Customizer.withDefaults());
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public UserDetailsService userDetailsService(@Value("${app.auth.user}") String usuario,
                                                 @Value("${app.auth.pass}") String password,
                                                 PasswordEncoder encoder) {
        if (usuario.isBlank() || password.isBlank()) {
            throw new IllegalStateException(
                    "Faltan las variables de entorno APP_USER y APP_PASS (credenciales del Basic Auth).");
        }
        return new InMemoryUserDetailsManager(
                User.withUsername(usuario).password(encoder.encode(password)).build());
    }
}
