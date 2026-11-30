package com.example.modu.common.security;

import com.example.modu.common.api.RequestIdFilter;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

@Configuration
public class SecurityConfig {
    // F03 replaces this closed placeholder with database-backed authentication.
    @Bean
    UserDetailsService userDetailsService() {
        return username -> {
            throw new UsernameNotFoundException("계정 기능은 아직 구현되지 않았습니다.");
        };
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(authorize -> authorize
                .requestMatchers("/api/v1/system/status", "/actuator/health", "/v3/api-docs/**",
                        "/swagger-ui.html", "/swagger-ui/**").permitAll()
                .anyRequest().denyAll());
        http.httpBasic(AbstractHttpConfigurer::disable);
        http.formLogin(AbstractHttpConfigurer::disable);
        http.exceptionHandling(exceptions -> exceptions
                .authenticationEntryPoint((request, response, error) -> writeError(response,
                        HttpServletResponse.SC_UNAUTHORIZED, "UNAUTHORIZED", "인증이 필요합니다.",
                        RequestIdFilter.getRequestId(request)))
                .accessDeniedHandler((request, response, error) -> writeError(response,
                        HttpServletResponse.SC_FORBIDDEN, "FORBIDDEN", "접근 권한이 없습니다.",
                        RequestIdFilter.getRequestId(request))));
        return http.build();
    }

    private void writeError(HttpServletResponse response, int status, String code, String message,
                            String requestId) throws java.io.IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"error\":{\"code\":\"" + code + "\",\"message\":\""
                + message + "\",\"requestId\":\"" + requestId + "\",\"details\":{}}}");
    }
}
