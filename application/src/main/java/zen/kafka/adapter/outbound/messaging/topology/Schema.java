package zen.kafka.adapter.outbound.messaging.topology;

/*
 * This class enumerates the Topics and State Stores used by the application.
 * If you prefer another style of tracking your Topics and State Stores, you can
 * delete this class and replace it with your own.  The example topics and stores
 * given below are simply examples.
 *
 * The structure of this class is inspired by some example code from Confluent.
 */

@SuppressWarnings({"java:S2386" // false positive; ALL_TOPICS cannot be `protected`
})
public class Schema {

    public static final String[] ALL_TOPICS = {Topics.ORDERS_RECEIVED, Topics.ORDERS_VALIDATED, Topics.ORDERS_DLQ};

    // These are the example topics. Change these to match your application.
    public static class Topics {
        public static final String ORDERS_RECEIVED = "example-app.orders.received";
        public static final String ORDERS_VALIDATED = "example-app.orders.validated";
        public static final String ORDERS_DLQ = "example-app.items.dlq";

        private Topics() {
            // sealed
        }
    }

    // These are the state stores used by the application.
    public static class Stores {
        public static final String ITEMS_STORE = "example-app.items.store";

        private Stores() {
            // sealed
        }
    }

    private Schema() {
        // sealed
    }
}
