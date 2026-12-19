package com.moviemate.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Serves the standalone frontend/ directory directly from Spring Boot on :8080,
 * so the whole app runs cleanly on a single origin with zero extra servers needed.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path frontendPath = resolveFrontendDir();
        if (frontendPath != null) {
            String location = frontendPath.toUri().toString();
            registry.addResourceHandler("/**")
                    .addResourceLocations(location, "classpath:/static/");
        }
    }

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/").setViewName("forward:/index.html");
    }

    private Path resolveFrontendDir() {
        Path sibling = Paths.get("../frontend").toAbsolutePath().normalize();
        if (Files.isDirectory(sibling)) {
            return sibling;
        }
        Path child = Paths.get("frontend").toAbsolutePath().normalize();
        if (Files.isDirectory(child)) {
            return child;
        }
        return null;
    }
}
