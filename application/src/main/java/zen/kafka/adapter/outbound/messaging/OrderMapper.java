package zen.kafka.adapter.outbound.messaging;

import org.springframework.stereotype.Component;
import zen.kafka.adapter.shared.avro.Order;
import zen.kafka.adapter.shared.avro.OrderStatus;
import zen.kafka.domain.events.OrderEvent;
import zen.kafka.domain.shared.Mapper;

@Component
public class OrderMapper implements Mapper<OrderEvent, Order> {

    public Order map(OrderEvent orderEvent) {
        OrderStatus status = mapOrderStatus(orderEvent.orderStatus());

        return Order.newBuilder()
                .setOrderId(orderEvent.orderId())
                .setCustomerId(orderEvent.customerId())
                .setProductId(orderEvent.productId())
                .setQuantity(orderEvent.quantity())
                .setPrice(orderEvent.price())
                .setCurrency(orderEvent.currency())
                .setStatus(status)
                .setCreatedAtMs(System.currentTimeMillis())
                .build();
    }

    private OrderStatus mapOrderStatus(OrderEvent.OrderStatus orderStatus) {
        return switch (orderStatus) {
            case PENDING -> OrderStatus.PENDING;
            case PAID -> OrderStatus.PAID;
            case SHIPPED -> OrderStatus.SHIPPED;
            case CANCELLED -> OrderStatus.CANCELLED;
            default -> throw new IllegalArgumentException("Unknown order status: " + orderStatus);
        };
    }
}
