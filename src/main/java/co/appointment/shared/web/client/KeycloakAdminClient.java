package co.appointment.shared.web.client;

import co.appointment.shared.record.KeycloakUserSummary;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;

public interface KeycloakAdminClient {

    @GetExchange(value = "/users/{id}")
    ResponseEntity<KeycloakUserSummary> getUserInfo(@PathVariable("id") String userId);
}
