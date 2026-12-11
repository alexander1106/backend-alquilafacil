package com.gaslac.arrendamientos.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.gaslac.arrendamientos.service.FotoStorageService;

import lombok.RequiredArgsConstructor;

/**
 * Sirve las fotos subidas (carpeta uploads) en /uploads/**.
 */
@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {

    private final FotoStorageService fotoStorage;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {

        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(fotoStorage.getBaseDir().toUri().toString());
    }
}
