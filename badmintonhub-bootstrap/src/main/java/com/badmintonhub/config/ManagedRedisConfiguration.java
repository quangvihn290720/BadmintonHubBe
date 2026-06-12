package com.badmintonhub.config;

import io.lettuce.core.ClientOptions;
import io.lettuce.core.SocketOptions;
import io.lettuce.core.TimeoutOptions;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.data.redis.autoconfigure.LettuceClientConfigurationBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.time.Duration;

@Configuration
@Profile("prod-managed")
@ConditionalOnProperty(prefix = "badmintonhub.redis", name = "enabled", havingValue = "true")
class ManagedRedisConfiguration {

    @Bean
    LettuceClientConfigurationBuilderCustomizer upstashLettuceCustomizer() {
        return builder -> builder
                .commandTimeout(Duration.ofSeconds(5))
                .clientOptions(ClientOptions.builder()
                        .socketOptions(SocketOptions.builder()
                                .connectTimeout(Duration.ofSeconds(5))
                                .keepAlive(true)
                                .build())
                        .timeoutOptions(TimeoutOptions.enabled(Duration.ofSeconds(5)))
                        .autoReconnect(true)
                        .build());
    }
}
