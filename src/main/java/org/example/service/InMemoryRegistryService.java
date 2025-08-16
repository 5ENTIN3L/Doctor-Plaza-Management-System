package org.example.service;

import org.example.domain.Doctor;
import org.example.domain.Receptionist;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class InMemoryRegistryService implements RegistryService {

    private final Map<Long, Doctor> doctors = new ConcurrentHashMap<>();
    private final Map<Long, Receptionist> receptionists = new ConcurrentHashMap<>();
    private final Map<Long, Set<Long>> receptionistToDoctors = new ConcurrentHashMap<>();

    private final AtomicLong idGen = new AtomicLong(0);

    @PostConstruct
    public void init() {
        seedSampleData();
    }

    @Override
    public List<Doctor> getAllDoctors() {
        return new ArrayList<>(doctors.values());
    }

    @Override
    public List<Receptionist> getAllReceptionists() {
        return new ArrayList<>(receptionists.values());
    }

    @Override
    public List<Doctor> getDoctorsForReceptionist(Long receptionistId) {
        Set<Long> docIds = receptionistToDoctors.getOrDefault(receptionistId, Collections.emptySet());
        List<Doctor> res = new ArrayList<>();
        for (Long id : docIds) {
            Doctor d = doctors.get(id);
            if (d != null) res.add(d);
        }
        return res;
    }

    @Override
    public Doctor getDoctorById(Long id) throws MedicalRecordService.NotFoundException {
        return getAllDoctors().stream()
                .filter(d -> d.getId().equals(id))
                .findFirst()
                .orElseThrow(() -> new MedicalRecordService.NotFoundException("Doctor not found with id: " + id));
    }

    @Override
    public void seedSampleData() {
        doctors.clear();
        receptionists.clear();
        receptionistToDoctors.clear();
        // Reset ID generator so IDs are stable across reseeds (1.. for doctors, then receptionists)
        idGen.set(0);

        Doctor d1 = new Doctor(nextId(), "Dr. Alice Carter", "Cardiology");
        Doctor d2 = new Doctor(nextId(), "Dr. Brian Lee", "Dermatology");
        Doctor d3 = new Doctor(nextId(), "Dr. Chen Wu", "Orthopedics");

        doctors.put(d1.getId(), d1);
        doctors.put(d2.getId(), d2);
        doctors.put(d3.getId(), d3);

        Receptionist r1 = new Receptionist(nextId(), "Rita");
        Receptionist r2 = new Receptionist(nextId(), "Sam");

        receptionists.put(r1.getId(), r1);
        receptionists.put(r2.getId(), r2);

        // Assignments: Rita -> Alice, Brian; Sam -> Chen and Alice (so handover demo works on doctor Alice)
        receptionistToDoctors.put(r1.getId(), new HashSet<>(Arrays.asList(d1.getId(), d2.getId())));
        receptionistToDoctors.put(r2.getId(), new HashSet<>(Arrays.asList(d3.getId(), d1.getId())));
    }

    private Long nextId() {
        return idGen.incrementAndGet();
    }
}
