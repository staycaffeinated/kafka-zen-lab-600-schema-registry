package zen.kafka.application.port.outbound;

public interface EventPublisher<T> {
    void publish(T event);
}
