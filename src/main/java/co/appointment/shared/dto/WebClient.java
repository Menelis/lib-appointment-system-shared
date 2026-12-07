package co.appointment.shared.dto;

import java.util.Map;
import lombok.Data;

@Data
public class WebClient {
    private String baseUrl;
    private Map<String, String> properties;
}
