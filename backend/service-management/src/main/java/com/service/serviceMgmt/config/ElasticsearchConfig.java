package com.service.serviceMgmt.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.elasticsearch.client.ClientConfiguration;
import org.springframework.data.elasticsearch.client.elc.ElasticsearchConfiguration;
import org.springframework.data.elasticsearch.config.EnableElasticsearchAuditing;

import java.time.Duration;

/**
 * Elasticsearch client configuration — only activated when ELASTIC_ENABLED=true.
 *
 * <p>When ELASTIC_ENABLED is false (the default), this bean is never created.
 * Spring Data ES repositories are also disabled via
 * {@code spring.data.elasticsearch.repositories.enabled=false} in bootstrap.yml,
 * so the application starts cleanly even if the Elastic Cloud subscription has
 * lapsed or the cluster is unreachable.
 *
 * <p>All ES operations in ServiceApplicationService use {@code Optional<>} injection
 * and fall back to MongoDB when the ES beans are absent.
 */
@Slf4j
@Configuration
@ConditionalOnProperty(name = "elastic.enabled", havingValue = "true")
@EnableElasticsearchAuditing(modifyOnCreate = true)
public class ElasticsearchConfig extends ElasticsearchConfiguration {

    @Value("${elastic.uri:http://localhost:9200}")
    private String elasticUri;

    @Value("${elastic.username:elastic}")
    private String username;

    @Value("${elastic.password:}")
    private String password;

    @Override
    public ClientConfiguration clientConfiguration() {
        // Strip the scheme — ClientConfiguration.builder() expects host:port
        String hostAndPort = elasticUri
                .replace("https://", "")
                .replace("http://", "");

        boolean useHttps = elasticUri.startsWith("https://");

        log.info("Configuring Elasticsearch client: host={}, https={}", hostAndPort, useHttps);

        // connectedTo() returns MaybeSecureClientConfigurationBuilder which exposes usingSsl()
        ClientConfiguration.MaybeSecureClientConfigurationBuilder builder =
                ClientConfiguration.builder().connectedTo(hostAndPort);

        ClientConfiguration.TerminalClientConfigurationBuilder terminal =
                useHttps ? builder.usingSsl() : builder;

        if (username != null && !username.isBlank() && password != null && !password.isBlank()) {
            terminal = terminal.withBasicAuth(username, password);
        }

        return terminal
                .withConnectTimeout(Duration.ofSeconds(3))
                .withSocketTimeout(Duration.ofSeconds(5))
                .build();
    }
}
