/*
 * Copyright 2026 [CopyrightOwner]
 */

package zen.kafka.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import zen.kafka.application.shared.port.outbound.ResourceIdSupplier;
import zen.kafka.infrastructure.utils.ResourceIdGenerator;

/**
 * Configure application dependencies
 */
@Configuration
public class ResourceIdSupplierConfiguration {

    @Bean
    public ResourceIdSupplier resourceIdSupplier() {
        return new ResourceIdGenerator();
    }
}
