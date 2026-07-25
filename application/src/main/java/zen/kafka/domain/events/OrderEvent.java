package zen.kafka.domain.events;

import java.math.BigDecimal;
import lombok.Builder;

@Builder
public record OrderEvent(
        String orderId,
        String customerId,
        String productId,
        int quantity,
        BigDecimal price,
        String currency,
        OrderStatus orderStatus) {

    /*
     * To avoid name collisions with the Avro-generated OrderStatus class,
     * this "inner class" approach is used.
     */
    public enum OrderStatus {
        PENDING("PENDING"),
        CANCELLED("CANCELLED"),
        SHIPPED("SHIPPED"),
        PAID("PAID");

        private final String textValue;

        OrderStatus(String textValue) {
            this.textValue = textValue;
        }

        public String textValue() {
            return textValue;
        }
    }
}
