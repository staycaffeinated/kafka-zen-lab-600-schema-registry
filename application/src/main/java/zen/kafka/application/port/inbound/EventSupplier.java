package zen.kafka.application.port.inbound;

public interface EventSupplier<T> {
    T nextEvent();
}
