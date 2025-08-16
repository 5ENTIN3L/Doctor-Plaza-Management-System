package org.example.web;

import org.example.domain.Patient;
import org.example.service.AuditLogService;
import org.example.service.QueueService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/queues")
public class QueueController {

    private final QueueService queueService;
    private final AuditLogService auditLogService;

    public QueueController(QueueService queueService, AuditLogService auditLogService) {
        this.queueService = queueService;
        this.auditLogService = auditLogService;
    }

    @GetMapping("/{doctorId}")
    public ResponseEntity<?> list(@PathVariable Long doctorId) {
        try {
            List<Patient> res = queueService.listQueue(doctorId);
            return ResponseEntity.ok(res);
        } catch (QueueService.NotFoundException nf) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(nf.getMessage());
        }
    }

    public static class EnqueueRequest {
        public Long receptionistId;
        public String patientNationalId;
        public Boolean urgent; // optional
    }

    @PostMapping("/{doctorId}/enqueue")
    public ResponseEntity<?> enqueue(@PathVariable Long doctorId, @RequestBody EnqueueRequest req) {
        try {
            boolean urgent = req.urgent != null && req.urgent;
            Patient p = queueService.enqueue(doctorId, req.receptionistId, req.patientNationalId, urgent);
            return ResponseEntity.status(HttpStatus.CREATED).body(p);
        } catch (QueueService.NotFoundException nf) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(nf.getMessage());
        } catch (QueueService.UnauthorizedException ua) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(ua.getMessage());
        }
    }

    public static class DequeueRequest {
        public Long receptionistId;
    }

    @PostMapping("/{doctorId}/dequeue")
    public ResponseEntity<?> dequeue(@PathVariable Long doctorId, @RequestBody DequeueRequest req) {
        try {
            Patient p = queueService.dequeue(doctorId, req.receptionistId);
            return ResponseEntity.ok(p);
        } catch (QueueService.NotFoundException nf) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(nf.getMessage());
        } catch (QueueService.UnauthorizedException ua) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(ua.getMessage());
        }
    }

    public static class HandoverRequest {
        public Long fromReceptionistId;
        public Long toReceptionistId;
    }

    @PostMapping("/{doctorId}/handover")
    public ResponseEntity<?> handover(@PathVariable Long doctorId, @RequestBody HandoverRequest req) {
        try {
            queueService.handover(doctorId, req.fromReceptionistId, req.toReceptionistId);
            return ResponseEntity.noContent().build();
        } catch (QueueService.NotFoundException nf) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(nf.getMessage());
        } catch (QueueService.UnauthorizedException ua) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(ua.getMessage());
        }
    }

}
