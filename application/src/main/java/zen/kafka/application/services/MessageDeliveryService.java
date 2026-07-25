package zen.kafka.application.services;

import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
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
    private final ScheduledExecutorService scheduledExecutorService;
    private final EventSupplier<OrderEvent> orderEventSupplier;

    @Override
    public void publishMessages() {
        orderEventPublisher
                .publish(orderEventSupplier.nextEvent())
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish order event", ex);
                    }
                    scheduledExecutorService.schedule(this::publishMessages, 10, TimeUnit.SECONDS);
                });
    }
}
