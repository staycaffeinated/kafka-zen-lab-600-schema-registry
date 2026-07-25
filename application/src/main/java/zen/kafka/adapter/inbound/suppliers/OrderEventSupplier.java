package zen.kafka.adapter.inbound.suppliers;

import java.math.BigDecimal;
import java.util.UUID;
import net.datafaker.Faker;
import org.springframework.stereotype.Component;
import zen.kafka.domain.events.OrderEvent;
import zen.kafka.domain.events.OrderStatus;
import zen.kafka.domain.port.inbound.EventSupplier;

@Component
public class OrderEventSupplier implements EventSupplier<OrderEvent> {

    private final Faker faker = new Faker();

    @Override
    public OrderEvent nextEvent() {
        return OrderEvent.builder()
                .orderId(UUID.randomUUID().toString())
                .orderStatus(OrderStatus.PENDING)
                .price(BigDecimal.valueOf(faker.number().numberBetween(10, 100)))
                .currency("USD")
                .customerId(UUID.randomUUID().toString())
                .productId(UUID.randomUUID().toString())
                .quantity(faker.number().numberBetween(1, 12))
                .build();
    }
}
