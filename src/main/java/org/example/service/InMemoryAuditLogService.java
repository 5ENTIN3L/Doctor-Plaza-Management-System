package org.example.service;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
public class InMemoryAuditLogService implements AuditLogService {

    private final List<AuditEntry> entries = new CopyOnWriteArrayList<>();

    @Override
    public void log(String userId, String actionType, String targetId, String details) {
        entries.add(new AuditEntry(Instant.now(), userId, actionType, targetId, details));
    }

    @Override
    public List<AuditEntry> list() {
        return Collections.unmodifiableList(new ArrayList<>(entries));
    }
}
