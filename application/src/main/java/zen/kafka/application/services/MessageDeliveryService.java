package zen.kafka.application.services;

import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import zen.kafka.application.port.inbound.EventSupplier;
import zen.kafka.application.port.inbound.MessageDeliveryUseCase;
import zen.kafka.application.port.outbound.EventPublisher;
import zen.kafka.domain.events.OrderEvent;

@Service
@RequiredArgsConstructor
public class MessageDeliveryService implements MessageDeliveryUseCase {

    private final EventPublisher<OrderEvent> orderEventPublisher;
    private final ScheduledExecutorService scheduledExecutorService;
    private final EventSupplier<OrderEvent> orderEventSupplier;

    @Override
    public void publishMessages() {
        orderEventPublisher.publish(orderEventSupplier.nextEvent());
        scheduledExecutorService.schedule(this::publishMessages, 10, TimeUnit.SECONDS);
    }
}
