package zen.kafka.application.services;

import static org.assertj.core.api.Assertions.assertThat;
import static zen.kafka.infrastructure.profiles.SpringProfiles.TEST;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.ByteArrayDeserializer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import zen.kafka.adapter.outbound.messaging.topology.Schema;
import zen.kafka.application.port.inbound.EventSupplier;
import zen.kafka.application.port.outbound.EventPublisher;
import zen.kafka.domain.events.OrderEvent;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@EmbeddedKafka(
        partitions = 1,
        topics = {Schema.Topics.ORDERS_RECEIVED, Schema.Topics.ORDERS_VALIDATED, Schema.Topics.ORDERS_DLQ},
        bootstrapServersProperty = "spring.kafka.bootstrap-servers")
@ActiveProfiles(TEST)
@TestPropertySource(
        properties = {
            "spring.kafka.producer.properties.schema.registry.url=mock://test",
            "spring.kafka.consumer.properties.schema.registry.url=mock://test",
            "application.scheduler.messageCount=0"
        })
class MessageDeliveryServiceIntegrationTest {

    @Autowired
    EmbeddedKafkaBroker broker;

    @Autowired
    EventPublisher<OrderEvent> eventPublisher;

    @Autowired
    EventSupplier<OrderEvent> eventSupplier;

    MessageDeliveryService messageDeliveryService;

    @BeforeEach
    void setUp() {
        messageDeliveryService = new MessageDeliveryService(eventPublisher, eventSupplier);
    }

    @Test
    void shouldPublishOrderEvent() {
        TopicPartition tp = new TopicPartition(Schema.Topics.ORDERS_RECEIVED, 0);
        Consumer<String, byte[]> consumer = buildConsumer();
        consumer.assign(List.of(tp));
        Map<TopicPartition, Long> endOffsets = consumer.endOffsets(List.of(tp));
        consumer.seek(tp, endOffsets.getOrDefault(tp, 0L));

        eventPublisher.publish(eventSupplier.nextEvent()).join();

        ConsumerRecords<String, byte[]> records =
                KafkaTestUtils.getRecords(consumer, Duration.ofSeconds(5));
        assertThat(records.count()).isEqualTo(1);
        consumer.close();
    }

    private Consumer<String, byte[]> buildConsumer() {
        Map<String, Object> props = new HashMap<>();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, broker.getBrokersAsString());
        props.put(ConsumerConfig.GROUP_ID_CONFIG, "test-group");
        props.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, "true");
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "latest");
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, ByteArrayDeserializer.class);
        return new DefaultKafkaConsumerFactory<String, byte[]>(props).createConsumer();
    }
}
