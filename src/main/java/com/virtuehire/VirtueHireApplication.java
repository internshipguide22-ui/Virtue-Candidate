package com.virtuehire;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@SpringBootApplication
public class VirtueHireApplication implements WebMvcConfigurer {

    public static void main(String[] args) {
        SpringApplication.run(VirtueHireApplication.class, args);
    }

    // Serve uploaded files from backend folder
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations("file:E:/eclipse/virtuehire-backend/uploads/");
    }
}