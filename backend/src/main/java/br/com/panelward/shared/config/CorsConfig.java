package br.com.panelward.shared.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration(proxyBeanMethods = false)
@Profile({"local", "test"})
public class CorsConfig implements WebMvcConfigurer{

    @Override
    public void addCorsMappings(CorsRegistry registry){

        registry.addMapping("/api/**")
            .allowedOrigins(
                "http://localhost:4200"
            )
            .allowedMethods(
                "GET",
                "POST",
                "PUT",
                "DELETE",
                "OPTIONS"
            )
            .allowedHeaders(
                "Content-Type",
                "Accept",
                "Authorization"
            )
            .exposedHeaders(
                "X-Request-Id"
            )
            .allowCredentials(false)
            .maxAge(3600);
    }

}
