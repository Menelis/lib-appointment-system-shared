package co.appointment.shared.dto;

import lombok.Data;

@Data
public class WebClient {
    private String baseUrl;
    private int connectTimeOutMillis;
    private OAuth2ConfigurationProperties oauth2;
}
