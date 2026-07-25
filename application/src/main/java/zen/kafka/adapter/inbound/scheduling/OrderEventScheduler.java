package zen.kafka.adapter.inbound.scheduling;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import zen.kafka.application.port.inbound.MessageDeliveryUseCase;

@Component
@Slf4j
public class OrderEventScheduler {

    private final MessageDeliveryUseCase messageDeliveryUseCase;
    private final int messageCount;

    public OrderEventScheduler(
            MessageDeliveryUseCase messageDeliveryUseCase,
            @Value("${application.scheduler.messageCount:10}") int messageCount) {
        this.messageDeliveryUseCase = messageDeliveryUseCase;
        this.messageCount = messageCount;
    }

    @Scheduled(fixedRateString = "${application.scheduler.fixedRateMs:5000}")
    public void publishScheduledEvents() {
        log.debug("Publishing {} scheduled order events", messageCount);
        messageDeliveryUseCase.publishMessages(messageCount);
    }
}
