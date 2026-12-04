package com.robinstech.application.configuration;

import com.robinstech.application.dao.repository.UserAccountRepository;
import com.robinstech.application.base.dto.ResponseDto;
import com.robinstech.application.enums.ErrorCodeEnum;
import com.robinstech.application.worker.account.GuestTokenWorker;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.MessageSource;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.web.servlet.LocaleResolver;

/** 共用身分驗證；正式部署需搭配 TLS 與適合的身分服務。 */
@Configuration
public class SecurityConfiguration {
    @Bean
    PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }

    @Bean
    UserDetailsService users(final UserAccountRepository accounts) {
        return username -> accounts.findById(username)
                .map(account -> User.withUsername(account.getUsername()).password(account.getPasswordHash())
                        .roles("MEMBER").build())
                .orElseThrow(() -> new UsernameNotFoundException("Account not found"));
    }

    // TODO: 正式部署時整合身分服務並啟用 TLS、限流與密鑰管理。
    @Bean
    SecurityFilterChain security(final HttpSecurity http, final GuestTokenWorker guestService,
                                 final ObjectMapper objectMapper, final MessageSource messageSource,
                                 final LocaleResolver localeResolver) throws Exception {
        final AuthenticationEntryPoint entryPoint = (request, response, exception) -> {
            response.setStatus(401);
            response.setHeader("WWW-Authenticate", "Basic realm=\"Lottery\"");
            response.setContentType("application/json;charset=UTF-8");
            objectMapper.writeValue(response.getOutputStream(),
                    ResponseDto.failure(ErrorCodeEnum.UNAUTHENTICATED.getCode(), messageSource.getMessage(
                            ErrorCodeEnum.UNAUTHENTICATED.getCode(), null, ErrorCodeEnum.UNAUTHENTICATED.getCode(),
                            localeResolver.resolveLocale(request))));
        };
        return http.csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth.requestMatchers("/", "/index.html", "/assets/**", "/favicon.ico", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/accounts/access", "/api/identity/guest").permitAll()
                        .requestMatchers("/api/**").authenticated()
                        .anyRequest().denyAll())
                .addFilterBefore(new GuestAuthenticationFilter(guestService), BasicAuthenticationFilter.class)
                .exceptionHandling(errors -> errors.authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler((request, response, exception) -> {
                            response.setStatus(403);
                            response.setContentType("application/json;charset=UTF-8");
                            objectMapper.writeValue(response.getOutputStream(),
                                    ResponseDto.failure(ErrorCodeEnum.FORBIDDEN.getCode(), messageSource.getMessage(
                                            ErrorCodeEnum.FORBIDDEN.getCode(), null, ErrorCodeEnum.FORBIDDEN.getCode(),
                                            localeResolver.resolveLocale(request))));
                        }))
                .httpBasic(basic -> basic.authenticationEntryPoint(entryPoint)).build();
    }
}
