package org.example.service;

import org.example.domain.Patient;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;

@Service
public class InMemoryQueueService implements QueueService {

    private final RegistryService registryService;
    private final PatientService patientService;
    private final AuditLogService auditLogService;

    private final Map<Long, Deque<Patient>> queues = new ConcurrentHashMap<>(); // doctorId -> queue
    private final Map<Long, Long> activeReceptionistByDoctor = new ConcurrentHashMap<>(); // lock: doctorId -> receptionistId

    public InMemoryQueueService(RegistryService registryService, PatientService patientService, AuditLogService auditLogService) {
        this.registryService = registryService;
        this.patientService = patientService;
        this.auditLogService = auditLogService;
    }

    @Override
    public List<Patient> listQueue(Long doctorId) throws NotFoundException {
        ensureDoctorExists(doctorId);
        Deque<Patient> q = queues.getOrDefault(doctorId, new ConcurrentLinkedDeque<>());
        return new ArrayList<>(q);
    }

    @Override
    public Patient enqueue(Long doctorId, Long receptionistId, String patientNationalId, boolean urgent) throws NotFoundException, UnauthorizedException {
        ensureDoctorExists(doctorId);
        ensureReceptionistExists(receptionistId);
        ensureReceptionistAssignedToDoctor(receptionistId, doctorId);
        ensureHandoverAllows(receptionistId, doctorId);
        Patient patient = patientService.findByNationalId(patientNationalId)
                .orElseThrow(() -> new NotFoundException("Patient not found by nationalId: " + patientNationalId));
        Deque<Patient> q = queues.computeIfAbsent(doctorId, id -> new ConcurrentLinkedDeque<>());
        if (urgent) q.addFirst(patient); else q.addLast(patient);
        auditLogService.log(String.valueOf(receptionistId), "ENQUEUE" + (urgent ? "_URGENT" : ""), "doctor:" + doctorId, "patientNID:" + patientNationalId);
        return patient;
    }

    @Override
    public Patient dequeue(Long doctorId, Long receptionistId) throws NotFoundException, UnauthorizedException {
        ensureDoctorExists(doctorId);
        ensureReceptionistExists(receptionistId);
        ensureReceptionistAssignedToDoctor(receptionistId, doctorId);
        ensureHandoverAllows(receptionistId, doctorId);
        Deque<Patient> q = queues.computeIfAbsent(doctorId, id -> new ConcurrentLinkedDeque<>());
        Patient p = q.pollFirst();
        if (p == null) throw new NotFoundException("Queue is empty for doctorId=" + doctorId);
        auditLogService.log(String.valueOf(receptionistId), "DEQUEUE", "doctor:" + doctorId, "patientId:" + (p.getId() == null ? "unknown" : p.getId().toString()));
        return p;
    }

    @Override
    public void handover(Long doctorId, Long fromReceptionistId, Long toReceptionistId) throws NotFoundException, UnauthorizedException {
        ensureDoctorExists(doctorId);
        ensureReceptionistExists(fromReceptionistId);
        ensureReceptionistExists(toReceptionistId);
        ensureReceptionistAssignedToDoctor(fromReceptionistId, doctorId);
        ensureReceptionistAssignedToDoctor(toReceptionistId, doctorId);
        Long current = activeReceptionistByDoctor.get(doctorId);
        if (current != null && !Objects.equals(current, fromReceptionistId)) {
            throw new UnauthorizedException("Handover denied: current active receptionist is " + current);
        }
        activeReceptionistByDoctor.put(doctorId, toReceptionistId);
        auditLogService.log(String.valueOf(fromReceptionistId), "HANDOVER", "doctor:" + doctorId, "to:" + toReceptionistId);
    }

    private void ensureHandoverAllows(Long receptionistId, Long doctorId) throws UnauthorizedException {
        Long current = activeReceptionistByDoctor.get(doctorId);
        if (current != null && !Objects.equals(current, receptionistId)) {
            throw new UnauthorizedException("Queue editing locked by receptionist " + current + " for doctor " + doctorId);
        }
    }

    private void ensureDoctorExists(Long doctorId) throws NotFoundException {
        boolean exists = registryService.getAllDoctors().stream().anyMatch(d -> Objects.equals(d.getId(), doctorId));
        if (!exists) throw new NotFoundException("Doctor not found: " + doctorId);
    }

    private void ensureReceptionistExists(Long receptionistId) throws NotFoundException {
        boolean exists = registryService.getAllReceptionists().stream().anyMatch(r -> Objects.equals(r.getId(), receptionistId));
        if (!exists) throw new NotFoundException("Receptionist not found: " + receptionistId);
    }

    private void ensureReceptionistAssignedToDoctor(Long receptionistId, Long doctorId) throws UnauthorizedException {
        boolean assigned = registryService.getDoctorsForReceptionist(receptionistId).stream().anyMatch(d -> Objects.equals(d.getId(), doctorId));
        if (!assigned) throw new UnauthorizedException("Receptionist " + receptionistId + " is not assigned to doctor " + doctorId);
    }
}
