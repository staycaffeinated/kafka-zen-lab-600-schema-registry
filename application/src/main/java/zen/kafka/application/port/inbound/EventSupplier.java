package zen.kafka.application.port.inbound;

import java.util.List;

public interface EventSupplier<T> {
    T nextEvent();

    List<T> nextEvents(int count);
}
