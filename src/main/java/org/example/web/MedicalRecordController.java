package org.example.web;

import org.example.domain.MedicalRecord;
import org.example.service.MedicalRecordService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class MedicalRecordController {

    private final MedicalRecordService service;

    public MedicalRecordController(MedicalRecordService service) {
        this.service = service;
    }

    public static class CreateRecordRequest {
        public Long patientId;
        public Long doctorId; // author
        public String content;
    }

    @PostMapping("/api/records")
    public ResponseEntity<?> create(@RequestBody CreateRecordRequest req) {
        try {
            MedicalRecord rec = service.create(req.patientId, req.doctorId, req.content);
            return ResponseEntity.status(HttpStatus.CREATED).body(rec);
        } catch (MedicalRecordService.NotFoundException nf) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(nf.getMessage());
        }
    }

    public static class UpdateRecordRequest {
        public Long doctorId; // must be the author
        public String content;
    }

    @PutMapping("/api/records/{id}")
    public ResponseEntity<?> update(@PathVariable("id") Long id, @RequestBody UpdateRecordRequest req) {
        try {
            MedicalRecord rec = service.update(id, req.doctorId, req.content);
            return ResponseEntity.ok(rec);
        } catch (MedicalRecordService.NotFoundException nf) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(nf.getMessage());
        } catch (MedicalRecordService.ForbiddenException fb) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(fb.getMessage());
        }
    }

    @GetMapping("/api/patients/{patientId}/records")
    public ResponseEntity<?> byPatient(@PathVariable Long patientId) {
        try {
            List<MedicalRecord> list = service.listByPatient(patientId);
            return ResponseEntity.ok(list);
        } catch (MedicalRecordService.NotFoundException nf) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(nf.getMessage());
        }
    }
}
