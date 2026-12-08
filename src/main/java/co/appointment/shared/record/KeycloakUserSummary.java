package co.appointment.shared.record;

import java.util.List;
import java.util.Map;

public record KeycloakUserSummary(
        String id,
        String username,
        String firstName,
        String lastName,
        String email,
        boolean enabled,
        Map<String, List<String>> attributes) {}
