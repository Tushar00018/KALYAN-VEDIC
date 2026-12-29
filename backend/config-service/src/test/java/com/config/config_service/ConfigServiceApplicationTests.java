package com.config.config_service;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "GIT_URI=https://github.com/Tushar00018/config-server.git",
        "GIT_USERNAME=test",
        "GIT_TOKEN=test",
        "CONFIG_CLONE_ON_START=false",
        "management.otlp.tracing.export.enabled=false"
})
class ConfigServiceApplicationTests {

	@Test
	void contextLoads() {
	}

}
