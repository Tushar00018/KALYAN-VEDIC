package com.service.serviceMgmt.config;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CloudinaryConfig {

    @Bean
    public Cloudinary cloudinary() {
        return new Cloudinary(
                ObjectUtils.asMap(
                        "cloud_name", "dt6osnwe3",
                        "api_key", "591974653978787",
                        "api_secret", "NrH90G8YSDAP5cbrVhPFlf_n900"
                )
        );
    }
}
