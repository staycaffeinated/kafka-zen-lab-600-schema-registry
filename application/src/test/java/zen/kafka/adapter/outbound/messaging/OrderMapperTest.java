package zen.kafka.adapter.outbound.messaging;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import zen.kafka.adapter.shared.avro.Order;
import zen.kafka.adapter.shared.avro.OrderStatus;
import zen.kafka.domain.events.OrderEvent;

class OrderMapperTest {

    OrderMapper mapper = new OrderMapper();

    @ParameterizedTest
    @EnumSource(OrderEvent.OrderStatus.class)
    void shouldMapOrderEventToOrder(OrderEvent.OrderStatus domainStatus) {
        OrderEvent orderEvent = OrderEvent.builder()
                .orderId("order-1")
                .customerId("customer-1")
                .productId("product-1")
                .orderStatus(domainStatus)
                .price(BigDecimal.valueOf(9.99))
                .quantity(12)
                .currency("USD")
                .build();

        Order order = mapper.map(orderEvent);
        assertThat(order.getOrderId()).isEqualTo("order-1");
        assertThat(order.getCustomerId()).isEqualTo("customer-1");
        assertThat(order.getProductId()).isEqualTo("product-1");
        assertThat(order.getCreatedAtMs()).isPositive();
        assertThat(order.getPrice()).isEqualTo(BigDecimal.valueOf(9.99));
        assertThat(order.getQuantity()).isEqualTo(12);
        assertThat(order.getCurrency()).isEqualTo("USD");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.valueOf(domainStatus.name()));
    }
}
