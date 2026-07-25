package zen.kafka.domain.port.inbound;

public interface EventSupplier<T> {
    T nextEvent();
}
