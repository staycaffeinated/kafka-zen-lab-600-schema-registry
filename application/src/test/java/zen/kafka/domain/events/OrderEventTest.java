package zen.kafka.domain.events;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class OrderEventTest {

    @Test
    void shouldCreateOrderEventWithValidValues() {
        var orderEvent = OrderEvent.builder()
                .orderId("order-123")
                .currency("USD")
                .quantity(10)
                .customerId("customer-123")
                .productId("product-123")
                .currency("USD")
                .price(BigDecimal.TEN)
                .orderStatus(OrderEvent.OrderStatus.PENDING)
                .build();
        assertThat(orderEvent).isNotNull();
        assertThat(orderEvent.orderId()).isEqualTo("order-123");
        assertThat(orderEvent.customerId()).isEqualTo("customer-123");
        assertThat(orderEvent.productId()).isEqualTo("product-123");
        assertThat(orderEvent.currency()).isEqualTo("USD");
        assertThat(orderEvent.quantity()).isEqualTo(10);
        assertThat(orderEvent.price()).isEqualTo(BigDecimal.TEN);
        assertThat(orderEvent.orderStatus()).isEqualTo(OrderEvent.OrderStatus.PENDING);
    }

    @ParameterizedTest
    @EnumSource(OrderEvent.OrderStatus.class)
    void shouldCreateWithGivenOrderStatus(OrderEvent.OrderStatus orderStatus) {
        var orderEvent = OrderEvent.builder().orderStatus(orderStatus).build();
        assertThat(orderEvent).isNotNull();
        assertThat(orderEvent.orderStatus()).isEqualTo(orderStatus);
    }

    @Nested
    class OrderStatusTest {
        @Test
        void shouldReturnCorrectTextValue() {
            var orderStatus = OrderEvent.OrderStatus.CANCELLED;
            assertThat(orderStatus.textValue()).isEqualTo("CANCELLED");
        }
    }
}
