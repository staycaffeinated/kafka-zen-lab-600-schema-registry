package zen.kafka.adapter.outbound.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import zen.kafka.adapter.shared.avro.Order;
import zen.kafka.adapter.shared.avro.OrderStatus;

@ExtendWith(MockitoExtension.class)
class KafkaSendProtocolTest {

    KafkaSendProtocol protocolUnderTest;

    @Mock
    KafkaTemplate<String, Order> mockKafkaTemplate;

    @BeforeEach
    void setUp() {
        protocolUnderTest = new KafkaSendProtocol(mockKafkaTemplate);
    }

    @Test
    @SuppressWarnings("unchecked")
    void shouldSendMessage() {
        var mockSendResult = mock(org.springframework.kafka.support.SendResult.class);
        var mockMetadata = mock(org.apache.kafka.clients.producer.RecordMetadata.class);
        when(mockSendResult.getRecordMetadata()).thenReturn(mockMetadata);
        when(mockMetadata.partition()).thenReturn(0);
        when(mockMetadata.offset()).thenReturn(0L);
        when(mockKafkaTemplate.send(any(), any(), any())).thenReturn(CompletableFuture.completedFuture(mockSendResult));

        Order avroOrder = Order.newBuilder()
                .setOrderId("order-1")
                .setCustomerId("customer-1")
                .setProductId("product-1")
                .setQuantity(1)
                .setPrice(BigDecimal.valueOf(9.99))
                .setStatus(OrderStatus.PENDING)
                .setCurrency("USD")
                .setCreatedAtMs(getTimestamp())
                .build();

        var response = protocolUnderTest.send("some-topic", "some-key", avroOrder);
        assertThat(response).isNotNull();
    }

    @Test
    void shouldFlush() {
        protocolUnderTest.flush();
        verify(mockKafkaTemplate, times(1)).flush();
    }

    @Test
    void shouldClose() {
        var response = protocolUnderTest.close();
        assertThat(response).isNotNull();
    }

    private long getTimestamp() {
        return Instant.parse("2026-07-04T10:00:00Z").getNano();
    }
}
