package zen.kafka.adapter.inbound.web.orders;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SendOrdersRequestTest {

    @Test
    void shouldCreateSendOrdersRequest() {
        SendOrdersRequest request =
                SendOrdersRequest.builder().numberOfEvents(10).build();
        assertThat(request.numberOfEvents()).isEqualTo(10);
    }

    @Test
    void whenEventsNotSpecified_shouldHaveZeroEvents() {
        SendOrdersRequest request = SendOrdersRequest.builder().build();
        assertThat(request.numberOfEvents()).isZero();
    }
}
