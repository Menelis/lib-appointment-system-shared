package co.appointment.shared.dto;

import java.util.List;
import lombok.Data;

@Data
public class ResourceServerProperties {
    private String[] protectedPaths;
    private String[] whitelistedPaths;
    private List<String> allowedRoles;
    private List<IdentityProvider> identityProviders;

    @Data
    public static class IdentityProvider {
        private String issuerUri;
        private List<String> audiences = List.of();
    }
}
