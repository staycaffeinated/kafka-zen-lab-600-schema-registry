package zen.kafka.adapter.outbound.messaging;

import org.springframework.stereotype.Component;
import zen.kafka.adapter.outbound.messaging.topology.Schema;
import zen.kafka.domain.events.OrderEvent;

@Component
public class OrderTopicRouter implements TopicRouter {
    @Override
    public String route(OrderEvent orderEvent) {
        return Schema.Topics.ORDERS_RECEIVED;
    }

    @Override
    public String dlqTopic() {
        return Schema.Topics.ORDERS_DLQ;
    }
}
