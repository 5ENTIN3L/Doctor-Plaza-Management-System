package org.example.service;

import org.example.domain.MedicalRecord;

import java.util.List;

public interface MedicalRecordService {
    MedicalRecord create(Long patientId, Long doctorId, String content) throws NotFoundException;
    MedicalRecord update(Long recordId, Long doctorId, String content) throws NotFoundException, ForbiddenException;
    List<MedicalRecord> listByPatient(Long patientId) throws NotFoundException;

    class NotFoundException extends Exception { public NotFoundException(String m){super(m);} }
    class ForbiddenException extends Exception { public ForbiddenException(String m){super(m);} }
}
