package zen.kafka.adapter.outbound.messaging;

import java.util.concurrent.CompletableFuture;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import zen.kafka.adapter.shared.avro.Order;
import zen.kafka.application.port.outbound.EventPublisher;
import zen.kafka.domain.events.OrderEvent;

@Component
@Slf4j
public class OrderEventPublisher implements EventPublisher<OrderEvent> {

    private final SendOrderProtocol messageProducer;
    private final TopicRouter topicRouter;

    private final OrderMapper orderMapper;

    public OrderEventPublisher(SendOrderProtocol sendOrderProtocol, TopicRouter topicRouter, OrderMapper orderMapper) {
        this.messageProducer = sendOrderProtocol;
        this.topicRouter = topicRouter;
        this.orderMapper = orderMapper;
    }

    public CompletableFuture<Void> publish(OrderEvent orderEvent) {
        String topic = topicRouter.route(orderEvent);
        String key = orderEvent.orderId();
        Order order = orderMapper.map(orderEvent);
        log.info("Publishing order {}", order);
        return messageProducer
                .send(topic, key, order)
                .thenAccept(result -> log.info("Order published successfully to {}", topic))
                .exceptionallyCompose(primaryEx -> {
                    log.error("Error publishing order to {}, attempting DLQ", topic, primaryEx);
                    return messageProducer
                            .send(topicRouter.dlqTopic(), key, order)
                            .<Void>handle((result, dlqEx) -> {
                                RuntimeException failure =
                                        new RuntimeException("Publish failed for order: " + key, primaryEx);
                                if (dlqEx != null) {
                                    log.error("CRITICAL: DLQ write failed for order {}", key, dlqEx);
                                    failure.addSuppressed(dlqEx);
                                } else {
                                    log.warn("Order {} routed to DLQ", key);
                                }
                                throw failure;
                            });
                });
    }
}
