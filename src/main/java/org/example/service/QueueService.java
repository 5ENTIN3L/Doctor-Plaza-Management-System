package org.example.service;

import org.example.domain.Patient;

import java.util.List;

public interface QueueService {
    List<Patient> listQueue(Long doctorId) throws NotFoundException;

    // Enqueue with optional urgent flag; if urgent == true, add to front of the queue
    Patient enqueue(Long doctorId, Long receptionistId, String patientNationalId, boolean urgent)
            throws NotFoundException, UnauthorizedException;

    Patient dequeue(Long doctorId, Long receptionistId) throws NotFoundException, UnauthorizedException;

    // Receptionist handover: transfer active control for a doctor's queue from 'fromReceptionistId' to 'toReceptionistId'
    void handover(Long doctorId, Long fromReceptionistId, Long toReceptionistId)
            throws NotFoundException, UnauthorizedException;

    class NotFoundException extends Exception {
        public NotFoundException(String msg) { super(msg); }
    }
    class UnauthorizedException extends Exception {
        public UnauthorizedException(String msg) { super(msg); }
    }
}
