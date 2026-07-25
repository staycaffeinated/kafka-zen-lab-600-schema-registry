package zen.kafka.adapter.outbound.messaging;

import java.util.concurrent.CompletableFuture;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import zen.kafka.adapter.shared.avro.Order;

@Component
@Slf4j
@RequiredArgsConstructor
public class KafkaSendProtocol implements SendOrderProtocol {

    private final KafkaTemplate<String, Order> kafkaTemplate;

    @Override
    public CompletableFuture<Void> send(String topic, String key, Order value) {
        return kafkaTemplate
                .send(topic, key, value)
                .thenAccept(result -> log.debug(
                        "Sent to {} partition {} offset {}",
                        topic,
                        result.getRecordMetadata().partition(),
                        result.getRecordMetadata().offset()));
    }

    @Override
    public void flush() {
        kafkaTemplate.flush();
    }

    @Override
    public CompletableFuture<Void> close() {
        kafkaTemplate.flush();
        return CompletableFuture.completedFuture(null);
    }
}
