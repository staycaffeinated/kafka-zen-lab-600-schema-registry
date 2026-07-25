package zen.kafka.adapter.outbound.messaging;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import zen.kafka.adapter.outbound.messaging.topology.Schema;
import zen.kafka.adapter.shared.avro.Order;
import zen.kafka.domain.events.OrderEvent;

@ExtendWith(MockitoExtension.class)
class OrderEventPublisherTest {

    OrderEventPublisher publisherUnderTest;

    @Mock
    SendOrderProtocol mockSendOrderProtocol;

    @Mock
    TopicRouter mockTopicRouter;

    @BeforeEach
    void setUp() {
        when(mockTopicRouter.route(any())).thenReturn(Schema.Topics.ORDERS_RECEIVED);
        when(mockSendOrderProtocol.send(any(), any(), any(Order.class)))
                .thenReturn(CompletableFuture.completedFuture(null));

        publisherUnderTest = new OrderEventPublisher(mockSendOrderProtocol, mockTopicRouter, new OrderMapper());
    }

    @Test
    void shouldPublishOrderEvent() {
        // Given
        var event = aPendingOrderEvent();

        // When
        publisherUnderTest.publish(event);

        // Then
        verify(mockSendOrderProtocol, times(1)).send(eq(Schema.Topics.ORDERS_RECEIVED), any(), any(Order.class));
    }

    /* ---
     * HELPERS
     */
    OrderEvent aPendingOrderEvent() {
        return OrderEvent.builder()
                .orderId("order-123")
                .productId("product-123")
                .customerId("customer-123")
                .orderStatus(OrderEvent.OrderStatus.PENDING)
                .price(BigDecimal.ONE)
                .quantity(12)
                .currency("USD")
                .build();
    }
}
