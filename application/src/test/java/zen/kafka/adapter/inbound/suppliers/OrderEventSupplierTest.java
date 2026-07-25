package zen.kafka.adapter.inbound.suppliers;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class OrderEventSupplierTest {

    OrderEventSupplier orderEventSupplier;

    @Test
    void shouldGenerateValidOrderEvent() {
        orderEventSupplier = new OrderEventSupplier();
        var orderEvent = orderEventSupplier.nextEvent();
        assertThat(orderEvent).isNotNull();
        assertThat(orderEvent.orderId()).isNotNull();
        assertThat(orderEvent.productId()).isNotNull();
        assertThat(orderEvent.customerId()).isNotNull();
        assertThat(orderEvent.quantity()).isBetween(1, 100);
        assertThat(orderEvent.price()).isPositive();
        assertThat(orderEvent.currency()).isEqualTo("USD");
    }
}
