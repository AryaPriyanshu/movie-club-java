package com.movieclub.api.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import java.nio.file.Path;

@Configuration
public class UploadConfig implements WebMvcConfigurer {
    @Override public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path uploads = Path.of("uploads").toAbsolutePath().normalize();
        registry.addResourceHandler("/uploads/**").addResourceLocations(uploads.toUri().toString().replaceAll("/?$", "/"));
    }
}
