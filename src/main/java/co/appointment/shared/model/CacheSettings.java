package co.appointment.shared.model;

import lombok.Data;

@Data
public class CacheSettings {
    private String cacheName;
    private long maximumSize = 10;
    private int expireAfterWriteInMinutes = 5;
    private boolean recordStats = false;
}
