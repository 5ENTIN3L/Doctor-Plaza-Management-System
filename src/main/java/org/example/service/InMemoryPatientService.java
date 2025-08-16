package org.example.service;

import org.example.domain.Patient;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class InMemoryPatientService implements PatientService {

    private final Map<Long, Patient> patientsById = new ConcurrentHashMap<>();
    private final Map<String, Long> idByNationalId = new ConcurrentHashMap<>();
    private final AtomicLong idGen = new AtomicLong(1000);

    @Override
    public List<Patient> findAll() {
        return new ArrayList<>(patientsById.values());
    }

    @Override
    public Optional<Patient> findByNationalId(String nationalId) {
        Long id = idByNationalId.get(nationalId);
        if (id == null) return Optional.empty();
        return Optional.ofNullable(patientsById.get(id));
    }

    @Override
    public Patient register(Patient patient) throws DuplicatePatientException {
        if (patient.getNationalId() == null || patient.getNationalId().isBlank()) {
            throw new IllegalArgumentException("nationalId is required");
        }
        if (idByNationalId.containsKey(patient.getNationalId())) {
            throw new DuplicatePatientException("Patient with nationalId already exists: " + patient.getNationalId());
        }
        Long id = idGen.incrementAndGet();
        Patient toSave = new Patient(id, patient.getFullName(), patient.getNationalId(), patient.getPhone());
        patientsById.put(id, toSave);
        idByNationalId.put(patient.getNationalId(), id);
        return toSave;
    }
}
