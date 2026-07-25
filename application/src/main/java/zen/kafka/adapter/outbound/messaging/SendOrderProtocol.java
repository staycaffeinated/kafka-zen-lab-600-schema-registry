package zen.kafka.adapter.outbound.messaging;

import java.util.concurrent.CompletableFuture;
import zen.kafka.adapter.shared.avro.Order;

public interface SendOrderProtocol {

    CompletableFuture<Void> send(String topic, String key, Order value);

    void flush();

    CompletableFuture<Void> close();
}
