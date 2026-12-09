package com.badmintonhub.config;

import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.errors.TopicExistsException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

@Component
@ConditionalOnProperty(prefix = "badmintonhub.kafka", name = "enabled", havingValue = "true", matchIfMissing = true)
@ConditionalOnProperty(prefix = "badmintonhub.kafka", name = "auto-create-topics", havingValue = "true", matchIfMissing = true)
class KafkaTopicInitializer implements ApplicationListener<ApplicationReadyEvent> {

    private static final Logger LOGGER = LoggerFactory.getLogger(KafkaTopicInitializer.class);

    private final KafkaAdmin kafkaAdmin;
    private final String topic;
    private final int partitions;
    private final short replicas;

    KafkaTopicInitializer(
            final KafkaAdmin kafkaAdmin,
            @Value("${badmintonhub.kafka.lichdat-events-topic:badmintonhub.lichdat.events}") final String topic,
            @Value("${badmintonhub.kafka.lichdat-events-partitions:1}") final int partitions,
            @Value("${badmintonhub.kafka.lichdat-events-replicas:1}") final short replicas
    ) {
        this.kafkaAdmin = kafkaAdmin;
        this.topic = topic;
        this.partitions = partitions;
        this.replicas = replicas;
    }

    @Override
    public void onApplicationEvent(final ApplicationReadyEvent event) {
        try (AdminClient admin = AdminClient.create(kafkaAdmin.getConfigurationProperties())) {
            if (topicExists(admin)) {
                LOGGER.info("Kafka topic '{}' is ready.", topic);
                return;
            }

            LOGGER.warn("Kafka topic '{}' not found — creating (partitions={}, replicas={}).",
                    topic,
                    partitions,
                    replicas);
            createTopic(admin);

            for (int attempt = 1; attempt <= 12; attempt++) {
                if (topicExists(admin)) {
                    LOGGER.info("Kafka topic '{}' is visible in cluster metadata.", topic);
                    return;
                }
                Thread.sleep(5_000L);
            }

            logManualInstructions();
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            logManualInstructions();
        } catch (Exception exception) {
            LOGGER.error(
                    "Could not ensure Kafka topic '{}' (partitions={}, replicas={}): {}",
                    topic,
                    partitions,
                    replicas,
                    exception.getMessage(),
                    exception
            );
            logManualInstructions();
        }
    }

    private void createTopic(final AdminClient admin) throws Exception {
        try {
            admin.createTopics(Collections.singleton(new NewTopic(topic, partitions, replicas)))
                    .all()
                    .get(60, TimeUnit.SECONDS);
            LOGGER.info("Kafka topic '{}' created.", topic);
        } catch (ExecutionException exception) {
            if (exception.getCause() instanceof TopicExistsException) {
                LOGGER.info("Kafka topic '{}' already exists.", topic);
                return;
            }
            throw exception;
        }
    }

    private boolean topicExists(final AdminClient admin) throws Exception {
        final Set<String> names = admin.listTopics().names().get(30, TimeUnit.SECONDS);
        return names.contains(topic);
    }

    private void logManualInstructions() {
        LOGGER.error(
                "Outbox events cannot be published until topic '{}' exists. "
                        + "Aiven: Topics → Add topic → name={}, partitions={}, replication={}. "
                        + "If auto-create fails, set KAFKA_LICHDAT_EVENTS_REPLICAS to match your Aiven plan (often 2).",
                topic,
                topic,
                partitions,
                replicas
        );
    }
}
