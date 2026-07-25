package zen.kafka.adapter.outbound.messaging;

import zen.kafka.domain.events.OrderEvent;

public interface TopicRouter {
    String route(OrderEvent orderEvent);

    String dlqTopic();
}
