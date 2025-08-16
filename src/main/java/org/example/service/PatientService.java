package org.example.service;

import org.example.domain.Patient;

import java.util.List;
import java.util.Optional;

public interface PatientService {
    List<Patient> findAll();
    Optional<Patient> findByNationalId(String nationalId);
    Patient register(Patient patient) throws DuplicatePatientException;

    class DuplicatePatientException extends Exception {
        public DuplicatePatientException(String msg) { super(msg); }
    }
}
