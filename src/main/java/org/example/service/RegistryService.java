package org.example.service;

import org.example.domain.Doctor;
import org.example.domain.Receptionist;

import java.util.List;

public interface RegistryService {
    List<Doctor> getAllDoctors();
    List<Receptionist> getAllReceptionists();
    List<Doctor> getDoctorsForReceptionist(Long receptionistId);
    Doctor getDoctorById(Long id) throws MedicalRecordService.NotFoundException;

    void seedSampleData();
}
