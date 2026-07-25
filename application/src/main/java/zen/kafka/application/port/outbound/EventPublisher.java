package zen.kafka.application.port.outbound;

import java.util.concurrent.CompletableFuture;

public interface EventPublisher<T> {
    CompletableFuture<Void> publish(T event);
}
