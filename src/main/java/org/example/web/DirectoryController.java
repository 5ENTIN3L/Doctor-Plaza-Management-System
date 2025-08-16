package org.example.web;

import org.example.domain.Doctor;
import org.example.domain.Receptionist;
import org.example.service.RegistryService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class DirectoryController {

    private final RegistryService registryService;

    public DirectoryController(RegistryService registryService) {
        this.registryService = registryService;
    }

    @GetMapping("/doctors")
    public List<Doctor> getDoctors() {
        return registryService.getAllDoctors();
    }

    @GetMapping("/receptionists")
    public List<Receptionist> getReceptionists() {
        return registryService.getAllReceptionists();
    }

    @GetMapping("/receptionists/{id}/doctors")
    public List<Doctor> getDoctorsForReceptionist(@PathVariable("id") Long id) {
        return registryService.getDoctorsForReceptionist(id);
    }

    @PostMapping("/seed")
    public ResponseEntity<Void> reseed() {
        registryService.seedSampleData();
        return ResponseEntity.noContent().build();
    }
}
