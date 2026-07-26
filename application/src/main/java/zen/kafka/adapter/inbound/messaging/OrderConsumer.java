package zen.kafka.adapter.inbound.messaging;

import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import zen.kafka.adapter.outbound.messaging.topology.Schema;
import zen.kafka.adapter.shared.avro.Order;

@Component
@Slf4j
public class OrderConsumer {

    @KafkaListener(topics = Schema.Topics.ORDERS_RECEIVED)
    public void handleOrder(ConsumerRecord<String, Order> record) {
        log.info("Received order.orderId {}", record.value().getOrderId());
    }
}
