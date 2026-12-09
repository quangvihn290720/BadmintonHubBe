package com.badmintonhub.config;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.config.SslConfigs;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.kafka.autoconfigure.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.Map;

@Configuration
@Profile("prod-managed")
@ConditionalOnProperty(prefix = "badmintonhub.kafka", name = "enabled", havingValue = "true")
class ManagedKafkaConfiguration {

    @Bean
    @Primary
    KafkaAdmin managedKafkaAdmin(
            final KafkaProperties kafkaProperties,
            @Value("${AIVEN_KAFKA_AUTH_METHOD:mtls}") final String authMethod,
            @Value("${AIVEN_KAFKA_CA_CERT:}") final String caCertificate,
            @Value("${AIVEN_KAFKA_ACCESS_CERT:}") final String accessCertificate,
            @Value("${AIVEN_KAFKA_ACCESS_KEY:}") final String accessKey,
            @Value("${AIVEN_KAFKA_USERNAME:}") final String username,
            @Value("${AIVEN_KAFKA_PASSWORD:}") final String password
    ) {
        final Map<String, Object> properties = new HashMap<>(kafkaProperties.buildAdminProperties());
        applySecurityProperties(properties,
                authMethod,
                caCertificate,
                accessCertificate,
                accessKey,
                username,
                password);
        final KafkaAdmin admin = new KafkaAdmin(properties);
        admin.setAutoCreate(true);
        return admin;
    }

    @Bean
    @Primary
    ProducerFactory<String, String> managedKafkaProducerFactory(
            final KafkaProperties kafkaProperties,
            @Value("${AIVEN_KAFKA_AUTH_METHOD:mtls}") final String authMethod,
            @Value("${AIVEN_KAFKA_CA_CERT:}") final String caCertificate,
            @Value("${AIVEN_KAFKA_ACCESS_CERT:}") final String accessCertificate,
            @Value("${AIVEN_KAFKA_ACCESS_KEY:}") final String accessKey,
            @Value("${AIVEN_KAFKA_USERNAME:}") final String username,
            @Value("${AIVEN_KAFKA_PASSWORD:}") final String password
    ) {
        final Map<String, Object> properties = new HashMap<>(kafkaProperties.buildProducerProperties());
        properties.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, true);
        properties.put(ProducerConfig.MAX_IN_FLIGHT_REQUESTS_PER_CONNECTION, 1);
        applySecurityProperties(properties,
                authMethod,
                caCertificate,
                accessCertificate,
                accessKey,
                username,
                password);
        return new DefaultKafkaProducerFactory<>(properties);
    }

    @Bean
    @Primary
    KafkaTemplate<String, String> managedKafkaTemplate(final ProducerFactory<String, String> producerFactory) {
        return new KafkaTemplate<>(producerFactory);
    }

    @Bean
    @Primary
    ConsumerFactory<String, String> managedKafkaConsumerFactory(
            final KafkaProperties kafkaProperties,
            @Value("${AIVEN_KAFKA_AUTH_METHOD:mtls}") final String authMethod,
            @Value("${AIVEN_KAFKA_CA_CERT:}") final String caCertificate,
            @Value("${AIVEN_KAFKA_ACCESS_CERT:}") final String accessCertificate,
            @Value("${AIVEN_KAFKA_ACCESS_KEY:}") final String accessKey,
            @Value("${AIVEN_KAFKA_USERNAME:}") final String username,
            @Value("${AIVEN_KAFKA_PASSWORD:}") final String password
    ) {
        final Map<String, Object> properties = new HashMap<>(kafkaProperties.buildConsumerProperties());
        properties.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        properties.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        applySecurityProperties(properties,
                authMethod,
                caCertificate,
                accessCertificate,
                accessKey,
                username,
                password);
        return new DefaultKafkaConsumerFactory<>(properties);
    }

    @Bean
    @Primary
    ConcurrentKafkaListenerContainerFactory<String, String> kafkaListenerContainerFactory(
            final ConsumerFactory<String, String> consumerFactory
    ) {
        final ConcurrentKafkaListenerContainerFactory<String, String> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(consumerFactory);
        return factory;
    }

    private static void applySecurityProperties(
            final Map<String, Object> properties,
            final String authMethod,
            final String caCertificate,
            final String accessCertificate,
            final String accessKey,
            final String username,
            final String password
    ) {
        if ("sasl".equalsIgnoreCase(authMethod)) {
            properties.put("security.protocol", "SASL_SSL");
            properties.put("sasl.mechanism", "SCRAM-SHA-256");
            properties.put(
                    "sasl.jaas.config",
                    "org.apache.kafka.common.security.scram.ScramLoginModule required "
                            + "username=\"" + username + "\" password=\"" + password + "\";"
            );
            putPemTruststore(properties, caCertificate);
            return;
        }

        properties.put("security.protocol", "SSL");
        properties.put(SslConfigs.SSL_KEYSTORE_TYPE_CONFIG, "PEM");
        properties.put(SslConfigs.SSL_KEYSTORE_CERTIFICATE_CHAIN_CONFIG, normalizePem(accessCertificate));
        properties.put(SslConfigs.SSL_KEYSTORE_KEY_CONFIG, normalizePem(accessKey));
        putPemTruststore(properties, caCertificate);
    }

    private static void putPemTruststore(final Map<String, Object> properties, final String caCertificate) {
        properties.put(SslConfigs.SSL_TRUSTSTORE_TYPE_CONFIG, "PEM");
        properties.put(SslConfigs.SSL_TRUSTSTORE_CERTIFICATES_CONFIG, normalizePem(caCertificate));
    }

    private static String normalizePem(final String value) {
        if (!StringUtils.hasText(value)) {
            return value;
        }
        return value.replace("\\n", "\n");
    }
}
