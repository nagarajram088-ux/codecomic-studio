package com.codecomic.config;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

@Configuration
public class SecurityAndWebConfig implements WebMvcConfigurer {

    private static final String CSP_POLICY =
        "default-src 'self'; "
        + "script-src 'self'; "
        + "style-src 'self' 'unsafe-inline' https://fonts.googleapis.com; "
        + "font-src 'self' https://fonts.gstatic.com data:; "
        + "img-src 'self' data: blob:; "
        + "connect-src 'self'; "
        + "object-src 'none'; "
        + "base-uri 'self'; "
        + "frame-ancestors 'none'; "
        + "form-action 'self'";

    @Value("${app.cors.allowed-origins:http://localhost:8080,http://127.0.0.1:8080}")
    private String allowedOrigins;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path externalFrontend = Path.of("../frontend").toAbsolutePath().normalize();
        if (Files.isDirectory(externalFrontend)) {
            registry.addResourceHandler("/**")
                .addResourceLocations(externalFrontend.toUri().toString(), "classpath:/static/");
        } else {
            registry.addResourceHandler("/**")
                .addResourceLocations("classpath:/static/");
        }
    }

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/").setViewName("forward:/index.html");
        registry.addViewController("/favicon.ico").setViewName("forward:/favicon.svg");
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        String[] origins = Arrays.stream(allowedOrigins.split(","))
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .toArray(String[]::new);
        if (origins.length == 0) {
            return;
        }
        registry.addMapping("/api/**")
            .allowedOriginPatterns(origins)
            .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
            .allowedHeaders("*")
            .maxAge(3600);
    }

    @Bean
    public FilterRegistrationBean<Filter> securityHeadersFilter() {
        FilterRegistrationBean<Filter> registration = new FilterRegistrationBean<>();
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE);
        registration.setFilter(new Filter() {
            @Override
            public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
                throws IOException, ServletException {
                if (response instanceof HttpServletResponse httpResp) {
                    httpResp.setHeader("Content-Security-Policy", CSP_POLICY);
                    httpResp.setHeader("Strict-Transport-Security", "max-age=31536000; includeSubDomains");
                    httpResp.setHeader("X-Content-Type-Options", "nosniff");
                    httpResp.setHeader("X-Frame-Options", "DENY");
                    httpResp.setHeader("Referrer-Policy", "strict-origin-when-cross-origin");
                    httpResp.setHeader("Permissions-Policy", "camera=(), microphone=(), geolocation=()");
                    if (request instanceof HttpServletRequest httpReq && httpReq.getRequestURI().startsWith("/api/")) {
                        httpResp.setHeader("Cache-Control", "no-store");
                    }
                }
                chain.doFilter(request, response);
            }
        });
        return registration;
    }
}
