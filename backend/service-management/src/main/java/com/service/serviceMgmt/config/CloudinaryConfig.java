package com.service.serviceMgmt.config;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CloudinaryConfig {

    @Value("${cloudinary.name}")
    private String CLOUD_NAME;

    @Value("${cloudinary.key}")
    private String KEY;

    @Value("${cloudinary.secret}")
    private String SECRET;

    @Bean
    public Cloudinary cloudinary() {
        return new Cloudinary(
                ObjectUtils.asMap(
                        "cloud_name", CLOUD_NAME,
                        "api_key", KEY,
                        "api_secret", SECRET
                )
        );
    }
}
