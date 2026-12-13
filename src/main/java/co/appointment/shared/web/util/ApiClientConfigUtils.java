package co.appointment.shared.web.util;

import co.appointment.shared.dto.OAuth2ConfigurationProperties;
import co.appointment.shared.dto.WebClient;
import co.appointment.shared.web.client.KeycloakAdminClient;
import co.appointment.shared.web.interceptor.CustomRequestInterceptor;
import co.appointment.shared.web.oauth2.AccessTokenRepository;
import co.appointment.shared.web.oauth2.client.OAuth2TokenClient;
import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

@SuppressWarnings({"HideUtilityClassConstructor"})
public class ApiClientConfigUtils {

    public static KeycloakAdminClient keycloakAdminClient(final WebClient webClient) {
        RestClient restClient = RestClient.builder()
                .baseUrl(webClient.getBaseUrl())
                .requestFactory(requestFactory(webClient.getConnectTimeOutMillis()))
                .requestInterceptor(new CustomRequestInterceptor(accessTokenRepository(webClient.getOauth2())))
                .build();
        RestClientAdapter adapter = RestClientAdapter.create(restClient);

        return HttpServiceProxyFactory.builderFor(adapter).build().createClient(KeycloakAdminClient.class);
    }

    private static AccessTokenRepository accessTokenRepository(final OAuth2ConfigurationProperties oauth2Config) {
        RestClient restClient =
                RestClient.builder().baseUrl(oauth2Config.getTokenUrl()).build();
        RestClientAdapter adapter = RestClientAdapter.create(restClient);

        OAuth2TokenClient tokenClient =
                HttpServiceProxyFactory.builderFor(adapter).build().createClient(OAuth2TokenClient.class);

        return new AccessTokenRepository(tokenClient, oauth2Config);
    }

    public static ClientHttpRequestFactory requestFactory(final int connectTimeoutInMillis) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(connectTimeoutInMillis))
                .build();
        return new JdkClientHttpRequestFactory(httpClient);
    }
}
