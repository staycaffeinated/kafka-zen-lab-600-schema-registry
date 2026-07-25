package zen.kafka.adapter.outbound.messaging;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import zen.kafka.adapter.outbound.messaging.topology.Schema;
import zen.kafka.domain.events.OrderEvent;

class OrderTopicRouterTest {

    OrderTopicRouter routerUnderTest = new OrderTopicRouter();

    @Test
    void shouldRouteToOrdersReceived() {
        routerUnderTest.route(OrderEvent.builder().build());
        assertThat(routerUnderTest.route(OrderEvent.builder().build())).isEqualTo(Schema.Topics.ORDERS_RECEIVED);
    }

    @Test
    void shouldReturnDeadLetterQueue() {
        assertThat(routerUnderTest.dlqTopic()).isEqualTo(Schema.Topics.ORDERS_DLQ);
    }
}
