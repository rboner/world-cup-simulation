package com.wcsim.api;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Forward client-side React Router paths to index.html so a page refresh
 * doesn't 404. /api/* and /ws/* are excluded — they hit their real handlers.
 */
@Configuration
public class SpaFallbackController implements WebMvcConfigurer {

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        // Top-level routes (avoid greedy match — /api and /ws keep their handlers).
        registry.addViewController("/").setViewName("forward:/index.html");
        registry.addViewController("/bracket").setViewName("forward:/index.html");
        registry.addViewController("/groups").setViewName("forward:/index.html");
        registry.addViewController("/teams/{id:[0-9]+}").setViewName("forward:/index.html");
        registry.addViewController("/match/{id:[0-9]+}").setViewName("forward:/index.html");
    }
}
