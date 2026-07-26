package zen.kafka.application.services;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import zen.kafka.application.port.inbound.EventSupplier;
import zen.kafka.application.port.outbound.EventPublisher;
import zen.kafka.domain.events.OrderEvent;

@ExtendWith(MockitoExtension.class)
class MessageDeliveryServiceTest {

    MessageDeliveryService serviceUnderTest;

    @Mock
    EventSupplier<OrderEvent> mockSupplier;

    @Mock
    EventPublisher<OrderEvent> mockPublisher;

    @BeforeEach
    void setUp() {
        serviceUnderTest = new MessageDeliveryService(mockPublisher, mockSupplier);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3})
    void shouldPublishGivenNumberOfMessages(int messageCount) {
        when(mockPublisher.publish(any())).thenReturn(CompletableFuture.completedFuture(null));
        serviceUnderTest.publishMessages(messageCount);

        verify(mockSupplier, times(messageCount)).nextEvent();
        verify(mockPublisher, times(messageCount)).publish(any());
    }

    @ParameterizedTest
    @ValueSource(ints = {-20, -1, 0})
    void shouldNotPublishMessagesWhenCountIsInvalid(int messageCount) {
        serviceUnderTest.publishMessages(messageCount);

        verify(mockSupplier, times(0)).nextEvent();
        verify(mockPublisher, times(0)).publish(any());
    }

    @org.junit.jupiter.api.Test
    void shouldHandlePublishFailureGracefully() {
        var failure = new RuntimeException("Kafka unavailable");
        when(mockPublisher.publish(any()))
                .thenReturn(CompletableFuture.failedFuture(failure));

        org.junit.jupiter.api.Assertions.assertDoesNotThrow(
                () -> serviceUnderTest.publishMessages(1));

        verify(mockPublisher, times(1)).publish(any());
    }
}
