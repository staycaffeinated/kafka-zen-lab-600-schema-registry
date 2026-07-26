package zen.kafka.adapter.inbound.web.orders;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import zen.kafka.application.port.inbound.MessageDeliveryUseCase;

@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
@Slf4j
public class OrderController {

    private final MessageDeliveryUseCase messageDeliveryUseCase;

    @Operation(summary = "Publish 1..N OrderEvent messages")
    @ApiResponses(value = {@ApiResponse(responseCode = "200", description = "Publish some events")})
    @PostMapping(value = "/publish")
    public ResponseEntity<@NonNull Void> sendSingleEvent(@RequestBody PublishOrdersRequest request) {
        messageDeliveryUseCase.publishMessages(request.numberOfEvents());
        return ResponseEntity.ok().build();
    }
}
