package zen.kafka.domain.events;

public enum OrderStatus {
    PENDING("PENDING"),
    PAID("PAID"),
    SHIPPED("SHIPPED"),
    CANCELLED("CANCELLED");

    private final String printValue;

    OrderStatus(String status) {
        this.printValue = status;
    }

    public String printValue() {
        return this.printValue;
    }

    public static OrderStatus fromPrintValue(String printValue) {
        for (OrderStatus orderStatus : values()) {
            if (orderStatus.printValue().equals(printValue)) {
                return orderStatus;
            }
        }
        throw new IllegalArgumentException("Invalid OrderStatus value: " + printValue);
    }
}
