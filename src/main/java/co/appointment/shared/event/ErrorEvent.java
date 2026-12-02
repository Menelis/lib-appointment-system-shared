package co.appointment.shared.event;

import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ErrorEvent implements DomainEvent {
    private UUID eventId;
    private String errorMessage;
    private Object event;

    @Override
    public UUID getEventId() {
        if (eventId == null) {
            return UUID.randomUUID();
        }
        return eventId;
    }
}
