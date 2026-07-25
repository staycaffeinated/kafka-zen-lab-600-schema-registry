package zen.kafka.application.port.inbound;

public interface MessageDeliveryUseCase {
    void publishMessages(int numberOfEvents);
}
