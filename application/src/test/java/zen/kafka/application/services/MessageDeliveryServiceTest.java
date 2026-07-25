package zen.kafka.application.services;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ScheduledExecutorService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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

    @Mock
    ScheduledExecutorService scheduler;

    @BeforeEach
    void setUp() {
        when(mockPublisher.publish(any())).thenReturn(CompletableFuture.completedFuture(null));
        serviceUnderTest = new MessageDeliveryService(mockPublisher, scheduler, mockSupplier);
    }

    @Test
    void shouldPublishMessages() {
        serviceUnderTest.publishMessages();

        verify(mockSupplier, times(1)).nextEvent();
        verify(mockPublisher, times(1)).publish(any());
    }
}
