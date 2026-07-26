package zen.kafka.adapter.inbound.web.orders;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SendOrdersRequestTest {

    @Test
    void shouldCreateSendOrdersRequest() {
        PublishOrdersRequest request =
                PublishOrdersRequest.builder().numberOfEvents(10).build();
        assertThat(request.numberOfEvents()).isEqualTo(10);
    }

    @Test
    void whenEventsNotSpecified_shouldHaveZeroEvents() {
        PublishOrdersRequest request = PublishOrdersRequest.builder().build();
        assertThat(request.numberOfEvents()).isZero();
    }
}
