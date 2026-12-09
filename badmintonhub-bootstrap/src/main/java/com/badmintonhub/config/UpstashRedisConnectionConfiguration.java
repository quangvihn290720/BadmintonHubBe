package com.badmintonhub.config;

import io.lettuce.core.RedisURI;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.data.redis.autoconfigure.LettuceClientConfigurationBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.RedisPassword;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceClientConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.util.StringUtils;

@Configuration
@Profile("prod-managed")
@ConditionalOnProperty(prefix = "badmintonhub.redis", name = "enabled", havingValue = "true")
class UpstashRedisConnectionConfiguration {

    private static final Logger LOGGER = LoggerFactory.getLogger(UpstashRedisConnectionConfiguration.class);

    @Bean
    @Primary
    RedisConnectionFactory upstashRedisConnectionFactory(
            @Value("${SPRING_DATA_REDIS_URL:${spring.data.redis.url:}}") final String redisUrl,
            final ObjectProvider<LettuceClientConfigurationBuilderCustomizer> customizers
    ) {
        if (!StringUtils.hasText(redisUrl)) {
            throw new IllegalStateException(
                    "SPRING_DATA_REDIS_URL is required for prod-managed (Upstash). "
                            + "Copy the full rediss:// URL from Upstash console."
            );
        }

        final String normalized = normalizeUpstashUrl(redisUrl);
        final RedisURI uri = RedisURI.create(normalized);

        final LettuceClientConfiguration.LettuceClientConfigurationBuilder builder =
                LettuceClientConfiguration.builder();
        if (uri.isSsl()) {
            builder.useSsl();
        }
        customizers.orderedStream().forEach(customizer -> customizer.customize(builder));

        final RedisStandaloneConfiguration standalone = new RedisStandaloneConfiguration();
        standalone.setHostName(uri.getHost());
        standalone.setPort(uri.getPort());
        if (StringUtils.hasText(uri.getUsername())) {
            standalone.setUsername(uri.getUsername());
        }
        if (uri.getPassword() != null && uri.getPassword().length > 0) {
            standalone.setPassword(RedisPassword.of(new String(uri.getPassword())));
        }

        final LettuceConnectionFactory factory = new LettuceConnectionFactory(standalone, builder.build());
        factory.setValidateConnection(true);
        factory.afterPropertiesSet();

        LOGGER.info(
                "Upstash Redis configured: host={}, port={}, ssl={}, user={}",
                uri.getHost(),
                uri.getPort(),
                uri.isSsl(),
                uri.getUsername()
        );
        return factory;
    }

    static String normalizeUpstashUrl(final String redisUrl) {
        final String trimmed = redisUrl.trim();
        if (trimmed.contains("upstash.io") && trimmed.startsWith("redis://")) {
            LOGGER.warn("Upstash URL uses redis:// — upgrading to rediss:// (TLS required)");
            return "rediss://" + trimmed.substring("redis://".length());
        }
        return trimmed;
    }
}
