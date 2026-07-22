/*
* Copyright 2026 [CopyrightOwner]
*/

package zen.kafka.infrastructure.config;

import zen.kafka.infrastructure.utils.ResourceIdGenerator;
import zen.kafka.application.shared.port.outbound.ResourceIdSupplier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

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