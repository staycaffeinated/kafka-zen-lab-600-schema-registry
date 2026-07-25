package zen.kafka.adapter.inbound.web.orders;

import lombok.Builder;

@Builder
public class SendOrdersRequest {
    private int numberOfEvents;

    public int getNumberOfEvents() {
        return numberOfEvents;
    }
}
