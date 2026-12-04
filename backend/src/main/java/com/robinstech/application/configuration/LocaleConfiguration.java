package com.robinstech.application.configuration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;

import java.util.List;
import java.util.Locale;

/** 使用客戶端語言，未支援時使用繁體中文。 */
@Configuration
public class LocaleConfiguration {
    @Bean
    LocaleResolver localeResolver() {
        final var resolver = new AcceptHeaderLocaleResolver();
        resolver.setSupportedLocales(List.of(Locale.TAIWAN, Locale.CHINESE, Locale.ENGLISH));
        resolver.setDefaultLocale(Locale.TAIWAN);
        return resolver;
    }
}
