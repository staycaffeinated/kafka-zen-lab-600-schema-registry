package zen.kafka.adapter.outbound.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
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
        publisherUnderTest = new OrderEventPublisher(mockSendOrderProtocol, mockTopicRouter, new OrderMapper());
    }

    @Test
    void shouldPublishOrderEvent() throws Exception {
        when(mockSendOrderProtocol.send(any(), any(), any(Order.class)))
                .thenReturn(CompletableFuture.completedFuture(null));

        publisherUnderTest.publish(aPendingOrderEvent()).get();

        verify(mockSendOrderProtocol, times(1)).send(eq(Schema.Topics.ORDERS_RECEIVED), any(), any(Order.class));
    }

    @Test
    void shouldRouteToDlqOnPrimaryFailure() {
        when(mockSendOrderProtocol.send(eq(Schema.Topics.ORDERS_RECEIVED), any(), any(Order.class)))
                .thenReturn(CompletableFuture.failedFuture(new RuntimeException("Kafka unavailable")));
        when(mockTopicRouter.dlqTopic()).thenReturn(Schema.Topics.ORDERS_DLQ);
        when(mockSendOrderProtocol.send(eq(Schema.Topics.ORDERS_DLQ), any(), any(Order.class)))
                .thenReturn(CompletableFuture.completedFuture(null));

        var result = publisherUnderTest.publish(aPendingOrderEvent());

        assertThatThrownBy(result::get)
                .isInstanceOf(ExecutionException.class)
                .cause()
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Publish failed for order");
        verify(mockSendOrderProtocol, times(1)).send(eq(Schema.Topics.ORDERS_DLQ), any(), any(Order.class));
    }

    @Test
    void shouldPropagateExceptionWhenBothPrimaryAndDlqFail() {
        when(mockSendOrderProtocol.send(eq(Schema.Topics.ORDERS_RECEIVED), any(), any(Order.class)))
                .thenReturn(CompletableFuture.failedFuture(new RuntimeException("Kafka unavailable")));
        when(mockTopicRouter.dlqTopic()).thenReturn(Schema.Topics.ORDERS_DLQ);
        when(mockSendOrderProtocol.send(eq(Schema.Topics.ORDERS_DLQ), any(), any(Order.class)))
                .thenReturn(CompletableFuture.failedFuture(new RuntimeException("DLQ also unavailable")));

        var result = publisherUnderTest.publish(aPendingOrderEvent());

        assertThatThrownBy(result::get)
                .isInstanceOf(ExecutionException.class)
                .cause()
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Publish failed for order")
                .satisfies(ex -> {
                    assertThat(ex.getSuppressed()).hasSize(1);
                    assertThat(ex.getSuppressed()[0]).hasMessageContaining("DLQ also unavailable");
                });
    }

    /* ------------------------------------------------------------------
     * HELPERS
     * ------------------------------------------------------------------ */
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
