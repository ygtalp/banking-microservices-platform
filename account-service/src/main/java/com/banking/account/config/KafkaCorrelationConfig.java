package com.banking.account.config;

import org.apache.kafka.clients.producer.ProducerInterceptor;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.header.Headers;
import org.slf4j.MDC;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;

import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Configuration for Kafka correlation ID propagation.
 * Adds correlation IDs to Kafka message headers.
 */
@Configuration
public class KafkaCorrelationConfig {

    /**
     * Producer interceptor to add correlation ID to message headers
     */
    public static class CorrelationIdProducerInterceptor implements ProducerInterceptor<Object, Object> {

        private static final String CORRELATION_ID_HEADER = "X-Correlation-ID";
        private static final String REQUEST_ID_HEADER = "X-Request-ID";

        @Override
        public ProducerRecord<Object, Object> onSend(ProducerRecord<Object, Object> record) {
            Headers headers = record.headers();

            // Get correlation ID from MDC
            String correlationId = MDC.get("correlationId");
            if (correlationId != null && !correlationId.isEmpty()) {
                headers.add(CORRELATION_ID_HEADER, correlationId.getBytes(StandardCharsets.UTF_8));
            }

            // Get request ID from MDC
            String requestId = MDC.get("requestId");
            if (requestId != null && !requestId.isEmpty()) {
                headers.add(REQUEST_ID_HEADER, requestId.getBytes(StandardCharsets.UTF_8));
            }

            return record;
        }

        @Override
        public void onAcknowledgement(RecordMetadata metadata, Exception exception) {
            // No-op
        }

        @Override
        public void close() {
            // No-op
        }

        @Override
        public void configure(Map<String, ?> configs) {
            // No-op
        }
    }
}
