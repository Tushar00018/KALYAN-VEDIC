package com.service.serviceMgmt;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.data.elasticsearch.config.EnableElasticsearchAuditing;
import org.springframework.data.mongodb.config.EnableMongoAuditing;

@EnableCaching
@SpringBootApplication
@EnableElasticsearchAuditing(modifyOnCreate = true)
@EnableMongoAuditing(modifyOnCreate = true)
public class ServiceManagementApplication {

	public static void main(String[] args) {
		SpringApplication.run(ServiceManagementApplication.class, args);
	}

}
