package co.appointment.shared.util;

import co.appointment.shared.event.DomainEvent;
import co.appointment.shared.event.DomainEventMessage;
import co.appointment.shared.event.ErrorEvent;
import co.appointment.shared.infastructure.AbstractKafkaPublisher;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerRecord;

@SuppressWarnings({"HideUtilityClassConstructor"})
public class KafkaUtils {

    public static Map<String, Object> headersToMap(final ConsumerRecord<String, byte[]> record) {
        Map<String, Object> headers = new HashMap<>();
        if (record == null || record.headers() == null) {
            return headers;
        }
        record.headers().forEach(header -> headers.put(header.key(), header.value()));
        return headers;
    }

    public static <T extends DomainEvent, U extends AbstractKafkaPublisher> void sendDLTEvent(
            final T event,
            final String dltTopic,
            final U kafkaProducerService,
            final String eventType,
            final Exception exception,
            final ConsumerRecord<String, byte[]> record) {

        DomainEventMessage<ErrorEvent> domainEventMessage = DomainEventMessage.<ErrorEvent>builder()
                .eventType(eventType)
                .event(ErrorEvent.builder()
                        .eventId(UUID.randomUUID())
                        .event(event)
                        .errorMessage(exception.getMessage())
                        .sourceTopic(record.topic())
                        .partition(record.partition())
                        .offset(record.offset())
                        .build())
                .build();

        kafkaProducerService.publish(dltTopic, domainEventMessage, headersToMap(record));
    }
}
