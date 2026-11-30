package com.auth.auth_service;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "spring.cloud.bootstrap.enabled=false",
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "spring.data.mongodb.uri=mongodb://localhost:27017/kalyan_vedic_test",
        "SECRET_KEY=testSuperSecretKeyForJwt1092387456"
})
class AuthServiceApplicationTests {

	@Test
	void contextLoads() {
	}

}
