package zen.kafka.application.services;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import zen.kafka.application.port.inbound.EventSupplier;
import zen.kafka.application.port.inbound.MessageDeliveryUseCase;
import zen.kafka.application.port.outbound.EventPublisher;
import zen.kafka.domain.events.OrderEvent;

@Service
@RequiredArgsConstructor
@Slf4j
public class MessageDeliveryService implements MessageDeliveryUseCase {

    private final EventPublisher<OrderEvent> orderEventPublisher;
    private final EventSupplier<OrderEvent> orderEventSupplier;

    @Override
    public void publishMessages(int messageCount) {
        if (messageCount <= 0) return;
        for (int i = 0; i < messageCount; i++) {
            OrderEvent event = orderEventSupplier.nextEvent();
            orderEventPublisher.publish(event).whenComplete((result, ex) -> {
                if (ex != null) {
                    log.error("Failed to publish order event", ex);
                }
            });
        }
    }

}
