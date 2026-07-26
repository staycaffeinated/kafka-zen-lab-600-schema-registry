package zen.kafka.adapter.inbound.web.orders;

import lombok.Builder;

@Builder
public record PublishOrdersRequest(int numberOfEvents) {}
