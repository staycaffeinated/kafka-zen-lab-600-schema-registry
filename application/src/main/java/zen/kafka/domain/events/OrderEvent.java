package zen.kafka.domain.events;

import java.math.BigDecimal;
import lombok.Builder;

@Builder
public record OrderEvent(
        String orderId,
        String customerId,
        String productId,
        int quantity,
        BigDecimal price,
        String currency,
        OrderStatus orderStatus) {}
