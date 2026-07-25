package zen.kafka.adapter.inbound.suppliers;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.datafaker.Faker;
import org.springframework.stereotype.Component;
import zen.kafka.application.port.inbound.EventSupplier;
import zen.kafka.domain.events.OrderEvent;

@Component
public class OrderEventSupplier implements EventSupplier<OrderEvent> {

    private final Faker faker = new Faker();

    @Override
    public OrderEvent nextEvent() {
        return OrderEvent.builder()
                .orderId(UUID.randomUUID().toString())
                .orderStatus(OrderEvent.OrderStatus.PENDING)
                .price(BigDecimal.valueOf(faker.number().numberBetween(10, 100)))
                .currency("USD")
                .customerId(UUID.randomUUID().toString())
                .productId(UUID.randomUUID().toString())
                .quantity(faker.number().numberBetween(1, 12))
                .build();
    }

    @Override
    public List<OrderEvent> nextEvents(int count) {
        if (count <= 0) return List.of();
        List<OrderEvent> events = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            events.add(nextEvent());
        }
        return events;
    }


}
