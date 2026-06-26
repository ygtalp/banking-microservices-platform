package com.banking.notification.config;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.slf4j.MDC;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.KafkaListenerConfigurer;
import org.springframework.kafka.config.KafkaListenerEndpointRegistrar;
import org.springframework.kafka.listener.MessageListenerContainer;
import org.springframework.kafka.listener.adapter.RecordFilterStrategy;

import java.nio.charset.StandardCharsets;

/**
 * Configuration to extract correlation IDs from Kafka message headers
 * and add them to MDC for distributed tracing.
 */
@Configuration
public class KafkaConsumerCorrelationConfig implements KafkaListenerConfigurer {

    private static final String CORRELATION_ID_HEADER = "X-Correlation-ID";
    private static final String REQUEST_ID_HEADER = "X-Request-ID";

    @Override
    public void configureKafkaListeners(KafkaListenerEndpointRegistrar registrar) {
        // Configuration is done via aspect instead
    }

    /**
     * Extract correlation ID from Kafka message headers and add to MDC.
     * This should be called at the beginning of each @KafkaListener method.
     */
    public static void setupMDCFromKafkaHeaders(ConsumerRecord<?, ?> record) {
        // Extract correlation ID
        Header correlationHeader = record.headers().lastHeader(CORRELATION_ID_HEADER);
        if (correlationHeader != null) {
            String correlationId = new String(correlationHeader.value(), StandardCharsets.UTF_8);
            MDC.put("correlationId", correlationId);
        }

        // Extract request ID
        Header requestHeader = record.headers().lastHeader(REQUEST_ID_HEADER);
        if (requestHeader != null) {
            String requestId = new String(requestHeader.value(), StandardCharsets.UTF_8);
            MDC.put("requestId", requestId);
        }
    }

    /**
     * Clear MDC after processing Kafka message.
     * This should be called in a finally block after processing.
     */
    public static void clearMDC() {
        MDC.remove("correlationId");
        MDC.remove("requestId");
    }
}
