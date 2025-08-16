package org.example.service;

import org.example.domain.MedicalRecord;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class InMemoryMedicalRecordService implements MedicalRecordService {

    private final RegistryService registryService;
    private final PatientService patientService;

    private final Map<Long, MedicalRecord> byId = new ConcurrentHashMap<>();
    private final Map<Long, List<Long>> recordsByPatient = new ConcurrentHashMap<>();
    private final AtomicLong idGen = new AtomicLong(5000);

    public InMemoryMedicalRecordService(RegistryService registryService, PatientService patientService) {
        this.registryService = registryService;
        this.patientService = patientService;
    }

    @Override
    public MedicalRecord create(Long patientId, Long doctorId, String content) throws NotFoundException {
        ensurePatientExists(patientId);
        ensureDoctorExists(doctorId);
        Long id = idGen.incrementAndGet();
        LocalDateTime now = LocalDateTime.now();
        MedicalRecord rec = new MedicalRecord(id, patientId, doctorId, content, now, now);
        byId.put(id, rec);
        recordsByPatient.computeIfAbsent(patientId, k -> Collections.synchronizedList(new ArrayList<>())).add(id);
        return rec;
    }

    @Override
    public MedicalRecord update(Long recordId, Long doctorId, String content) throws NotFoundException, ForbiddenException {
        MedicalRecord rec = byId.get(recordId);
        if (rec == null) throw new NotFoundException("Record not found: " + recordId);
        if (!Objects.equals(rec.getDoctorId(), doctorId)) {
            throw new ForbiddenException("Only the authoring doctor can update this record");
        }
        rec.setContent(content);
        rec.setUpdatedAt(LocalDateTime.now());
        return rec;
    }

    @Override
    public List<MedicalRecord> listByPatient(Long patientId) throws NotFoundException {
        ensurePatientExists(patientId);
        List<Long> ids = recordsByPatient.getOrDefault(patientId, Collections.emptyList());
        List<MedicalRecord> out = new ArrayList<>();
        for (Long id : ids) {
            MedicalRecord rec = byId.get(id);
            if (rec != null) out.add(rec);
        }
        return out;
    }

    private void ensurePatientExists(Long patientId) throws NotFoundException {
        boolean exists = patientService.findAll().stream().anyMatch(p -> Objects.equals(p.getId(), patientId));
        if (!exists) throw new NotFoundException("Patient not found: " + patientId);
    }

    private void ensureDoctorExists(Long doctorId) throws NotFoundException {
        boolean exists = registryService.getAllDoctors().stream().anyMatch(d -> Objects.equals(d.getId(), doctorId));
        if (!exists) throw new NotFoundException("Doctor not found: " + doctorId);
    }
}
