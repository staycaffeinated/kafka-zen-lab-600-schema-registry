package zen.kafka.adapter.inbound.web.orders;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.testcontainers.shaded.com.fasterxml.jackson.core.JsonProcessingException;
import org.testcontainers.shaded.com.fasterxml.jackson.databind.json.JsonMapper;
import zen.kafka.application.port.inbound.MessageDeliveryUseCase;
import zen.kafka.infrastructure.advice.GlobalExceptionHandler;

@WebMvcTest(OrderController.class)
@AutoConfigureMockMvc
@ContextConfiguration(
        classes = {OrderController.class, GlobalExceptionHandler.class, OrderControllerIntegrationTest.TestConfig.class
        })
class OrderControllerIntegrationTest {

    @TestConfiguration
    static class TestConfig {
        @Bean
        JsonMapper jsonMapper() {
            return JsonMapper.builder().build();
        }
    }

    @Autowired
    JsonMapper jsonMapper;

    @Autowired
    MockMvcTester mockMvcTester;

    @MockitoBean
    MessageDeliveryUseCase messageDeliveryUseCase;

    @Nested
    class PublishUseCases {
        @Test
        void shouldPublishOrder() throws JsonProcessingException {
            PublishOrdersRequest request = new PublishOrdersRequest(1);
            submitPublishRequest(request).assertThat().hasStatusOk();
        }
    }

    protected MvcTestResult submitPublishRequest(PublishOrdersRequest payload) throws JsonProcessingException {
        return mockMvcTester
                .post()
                .uri("/orders/publish")
                .accept(MediaType.APPLICATION_JSON, MediaType.APPLICATION_PROBLEM_JSON)
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonMapper.writeValueAsString(payload))
                .exchange();
    }
}
