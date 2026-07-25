package zen.kafka.domain.port.outbound;

public interface EventPublisher<T> {
    void publish(T event);
}
