package com.service.serviceMgmt.config;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.config.EnableMongoAuditing;

@Configuration
@EnableCaching
@EnableMongoAuditing(modifyOnCreate = true)
public class AuditingAndCacheConfig {
}
