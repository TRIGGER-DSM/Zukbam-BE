package com.example.zukbambe.global.config;

import com.example.zukbambe.domain.user.domain.enums.Role;
import com.example.zukbambe.global.error.exception.ZukBamException;
import com.example.zukbambe.global.security.jwt.JwtFilter;
import com.example.zukbambe.global.security.jwt.JwtParser;
import com.example.zukbambe.global.security.jwt.exception.ForbiddenException;
import com.example.zukbambe.global.security.jwt.exception.UnauthorizedException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtParser jwtParser;

    @Bean
    @Order(2)
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .formLogin(AbstractHttpConfigurer::disable)
            .httpBasic(AbstractHttpConfigurer::disable)
            .logout(AbstractHttpConfigurer::disable)
            .cors(Customizer.withDefaults())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

            .authorizeHttpRequests(authorize -> authorize
                .requestMatchers("/error").permitAll()
                .requestMatchers("/auth/**").permitAll()
                .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/problems", "/problems/*").permitAll()
                .requestMatchers(HttpMethod.POST, "/problems").hasRole(Role.TEACHER.name())
                .requestMatchers(HttpMethod.PUT, "/problems/*").hasRole(Role.TEACHER.name())
                .requestMatchers(HttpMethod.DELETE, "/problems/*").hasRole(Role.TEACHER.name())
                .requestMatchers(HttpMethod.GET, "/categories").permitAll()
                .requestMatchers(HttpMethod.POST, "/categories").hasRole(Role.TEACHER.name())
                .requestMatchers(HttpMethod.PUT, "/categories/*").hasRole(Role.TEACHER.name())
                .requestMatchers(HttpMethod.DELETE, "/categories/*").hasRole(Role.TEACHER.name())
                .requestMatchers(HttpMethod.GET, "/problem-ranks").permitAll()
                .requestMatchers(HttpMethod.PUT, "/problem-ranks/*").hasRole(Role.TEACHER.name())
                .requestMatchers(HttpMethod.GET, "/notices", "/notices/*").permitAll()
                .requestMatchers(HttpMethod.POST, "/notices").hasRole(Role.TEACHER.name())
                .requestMatchers(HttpMethod.PUT, "/notices/*").hasRole(Role.TEACHER.name())
                .requestMatchers(HttpMethod.DELETE, "/notices/*").hasRole(Role.TEACHER.name())
                // 선생님 관리 화면(대시보드, 학생 성취도, 그룹 관리)
                .requestMatchers(HttpMethod.GET, "/solutions/statistics").hasRole(Role.TEACHER.name())
                .requestMatchers(HttpMethod.GET, "/students").hasRole(Role.TEACHER.name())
                .requestMatchers(HttpMethod.GET, "/groups").hasRole(Role.TEACHER.name())
                .requestMatchers(HttpMethod.POST, "/groups/*/members").hasRole(Role.TEACHER.name())
                .anyRequest().authenticated()
            )

            .exceptionHandling(exception -> exception
                .authenticationEntryPoint((request, response, e) -> {
                    if (request.getAttribute(JwtFilter.EXCEPTION_ATTRIBUTE) instanceof ZukBamException tokenException) {
                        throw tokenException;
                    }
                    throw new UnauthorizedException();
                })
                .accessDeniedHandler((request, response, e) -> {
                    throw new ForbiddenException();
                })
            )

            .addFilterBefore(new JwtFilter(jwtParser), UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
