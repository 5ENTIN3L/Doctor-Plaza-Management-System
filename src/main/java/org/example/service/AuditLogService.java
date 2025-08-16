package org.example.service;

import java.time.Instant;
import java.util.List;

public interface AuditLogService {
    void log(String userId, String actionType, String targetId, String details);
    List<AuditEntry> list();

    class AuditEntry {
        private Instant timestamp;
        private String userId;
        private String actionType;
        private String targetId;
        private String details;

        public AuditEntry() {}

        public AuditEntry(Instant timestamp, String userId, String actionType, String targetId, String details) {
            this.timestamp = timestamp;
            this.userId = userId;
            this.actionType = actionType;
            this.targetId = targetId;
            this.details = details;
        }

        public Instant getTimestamp() { return timestamp; }
        public void setTimestamp(Instant timestamp) { this.timestamp = timestamp; }
        public String getUserId() { return userId; }
        public void setUserId(String userId) { this.userId = userId; }
        public String getActionType() { return actionType; }
        public void setActionType(String actionType) { this.actionType = actionType; }
        public String getTargetId() { return targetId; }
        public void setTargetId(String targetId) { this.targetId = targetId; }
        public String getDetails() { return details; }
        public void setDetails(String details) { this.details = details; }
    }
}
