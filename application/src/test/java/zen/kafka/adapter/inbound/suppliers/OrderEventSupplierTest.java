package zen.kafka.adapter.inbound.suppliers;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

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

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 10, 100})
    void shouldGenerateValidOrderEventWithQuantity(int quantity) {
        orderEventSupplier = new OrderEventSupplier();
        var listOfEvents = orderEventSupplier.nextEvents(quantity);
        assertThat(listOfEvents).isNotNull().hasSize(quantity);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, -10, -100})
    void shouldReturnEmptyListWhenQuantityIsNegative(int quantity) {
        orderEventSupplier = new OrderEventSupplier();
        var listOfEvents = orderEventSupplier.nextEvents(quantity);
        assertThat(listOfEvents).isEmpty();
    }
}
