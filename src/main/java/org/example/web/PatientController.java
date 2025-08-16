package org.example.web;

import org.example.domain.Patient;
import org.example.service.PatientService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/patients")
public class PatientController {

    private final PatientService patientService;

    public PatientController(PatientService patientService) {
        this.patientService = patientService;
    }

    @GetMapping
    public List<Patient> list() {
        return patientService.findAll();
    }

    @PostMapping
    public ResponseEntity<?> register(@RequestBody Patient patient) {
        try {
            Patient created = patientService.register(patient);
            return ResponseEntity.status(HttpStatus.CREATED).body(created);
        } catch (PatientService.DuplicatePatientException dup) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(dup.getMessage());
        } catch (IllegalArgumentException bad) {
            return ResponseEntity.badRequest().body(bad.getMessage());
        }
    }
}
