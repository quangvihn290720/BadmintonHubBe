package com.badmintonhub.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
@ConditionalOnProperty(prefix = "badmintonhub.kafka", name = "enabled", havingValue = "true", matchIfMissing = true)
class KafkaTopicConfiguration {

    @Bean
    @ConditionalOnProperty(prefix = "badmintonhub.kafka", name = "auto-create-topics", havingValue = "true", matchIfMissing = true)
    NewTopic lichdatEventsTopic(
            @Value("${badmintonhub.kafka.lichdat-events-topic:badmintonhub.lichdat.events}") final String topic,
            @Value("${badmintonhub.kafka.lichdat-events-partitions:1}") final int partitions,
            @Value("${badmintonhub.kafka.lichdat-events-replicas:1}") final short replicas
    ) {
        return TopicBuilder.name(topic)
                .partitions(partitions)
                .replicas(replicas)
                .build();
    }
}
