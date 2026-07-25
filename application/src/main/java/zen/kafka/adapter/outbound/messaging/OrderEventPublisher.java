package zen.kafka.adapter.outbound.messaging;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import zen.kafka.adapter.shared.avro.Order;
import zen.kafka.adapter.shared.avro.OrderStatus;
import zen.kafka.domain.events.OrderEvent;
import zen.kafka.domain.port.outbound.EventPublisher;

@Component
@Slf4j
public class OrderEventPublisher implements EventPublisher<OrderEvent> {

    private final SendOrderProtocol messageProducer;
    private final TopicRouter topicRouter;

    public OrderEventPublisher(SendOrderProtocol sendOrderProtocol, TopicRouter topicRouter) {
        this.messageProducer = sendOrderProtocol;
        this.topicRouter = topicRouter;
    }

    public void publish(OrderEvent orderEvent) {
        String topic = topicRouter.route(orderEvent);
        String key = orderEvent.orderId();
        Order order = mapToOrder(orderEvent);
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

    private Order mapToOrder(OrderEvent orderEvent) {
        OrderStatus status = mapOrderStatus(orderEvent.orderStatus());

        return Order.newBuilder()
                .setOrderId(orderEvent.orderId())
                .setCustomerId(orderEvent.currency())
                .setProductId(orderEvent.productId())
                .setQuantity(orderEvent.quantity())
                .setPrice(orderEvent.price())
                .setCurrency(orderEvent.currency())
                .setStatus(status)
                .build();
    }

    private OrderStatus mapOrderStatus(zen.kafka.domain.events.OrderStatus orderStatus) {
        return switch (orderStatus) {
            case PENDING -> OrderStatus.PENDING;
            case PAID -> OrderStatus.PAID;
            case SHIPPED -> OrderStatus.SHIPPED;
            case CANCELLED -> OrderStatus.CANCELLED;
            default -> throw new IllegalArgumentException("Unknown order status: " + orderStatus);
        };
    }
}
