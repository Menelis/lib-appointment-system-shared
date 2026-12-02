package co.appointment.shared.event;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ErrorEvent implements DomainEvent {
    private UUID eventId;
    private String errorMessage;
    private Object event;
    private String sourceTopic;
    private Integer partition;
    private Long offset;

    @Override
    public UUID getEventId() {
        if (eventId == null) {
            return UUID.randomUUID();
        }
        return eventId;
    }
}
