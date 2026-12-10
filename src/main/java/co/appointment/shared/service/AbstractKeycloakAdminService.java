package co.appointment.shared.service;

import co.appointment.shared.record.KeycloakUserSummary;
import co.appointment.shared.web.client.KeycloakAdminClient;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;

@RequiredArgsConstructor
public abstract class AbstractKeycloakAdminService {

    private final KeycloakAdminClient keycloakAdminClient;

    public KeycloakUserSummary getUserInfo(final String userId) {
        ResponseEntity<KeycloakUserSummary> responseEntity = keycloakAdminClient.getUserInfo(userId);
        if (responseEntity.hasBody() && responseEntity.getStatusCode().is2xxSuccessful()) {
            return responseEntity.getBody();
        }
        throw new RuntimeException("No User found with id=[%s]".formatted(userId));
    }

    public KeycloakUserSummary getUserByEmail(final String email) {

        ResponseEntity<List<KeycloakUserSummary>> responseEntity =
                keycloakAdminClient.getUsers(Map.of("email", email, "exact", "true"));
        if (responseEntity.hasBody() && responseEntity.getStatusCode().is2xxSuccessful()) {
            List<KeycloakUserSummary> users = responseEntity.getBody();
            if (users != null && !users.isEmpty()) {
                return users.getFirst();
            }
        }
        throw new RuntimeException("No User found with email=[%s]".formatted(email));
    }
}
