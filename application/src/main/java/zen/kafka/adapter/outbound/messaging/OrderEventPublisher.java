package zen.kafka.adapter.outbound.messaging;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import zen.kafka.adapter.shared.avro.Order;
import zen.kafka.domain.events.OrderEvent;
import zen.kafka.application.port.outbound.EventPublisher;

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

    public void publish(OrderEvent orderEvent) {
        String topic = topicRouter.route(orderEvent);
        String key = orderEvent.orderId();
        Order order = orderMapper.map(orderEvent);
        log.info("Publishing order {}", order);
        messageProducer
                .send(topic, key, order)
                .thenAccept(result -> log.info("Order published successfully"))
                .exceptionally(ex -> {
                    log.error("Error publishing order", ex);
                    messageProducer.send(topicRouter.dlqTopic(), key, order).whenComplete((result, err) -> {
                        if (err != null) {
                            log.error(
                                    "CRITICAL: DLQ write failed for order {}: {}",
                                    orderEvent.orderId(),
                                    err.getMessage(),
                                    err);
                        }
                    });
                    return null;
                });
    }
}
