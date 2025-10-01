package com.hospital.service;

import com.hospital.entity.Patient;
import com.hospital.entity.User;
import com.hospital.repository.PatientRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class PatientService {
    
    @Autowired
    private PatientRepository patientRepository;
    
    @Autowired
    private UserService userService;
    
    // Add createdBy field to track who added each patient
    public Patient savePatient(Patient patient) {
        // Set the creator when saving a new patient
        if (patient.getId() == null) {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            String username = auth.getName();
            
            // Track creator using address field temporarily
            Optional<User> currentUser = userService.findByUsername(username);
            if (currentUser.isPresent()) {
                // Append creator info to address
                String existingAddress = patient.getAddress() != null ? patient.getAddress() : "";
                if (existingAddress.isEmpty()) {
                    patient.setAddress("Created by: " + username);
                } else {
                    patient.setAddress(existingAddress + " (Created by: " + username + ")");
                }
            }
        }
        return patientRepository.save(patient);
    }
    
    public List<Patient> getAllPatients() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();
        Optional<User> currentUser = userService.findByUsername(username);
        
        if (currentUser.isPresent()) {
            User user = currentUser.get();
            switch (user.getRole()) {
                case ADMIN:
                    return patientRepository.findAll(); // Admin sees all patients
                case DOCTOR:
                    return patientRepository.findAll(); // Doctor sees all patients
                case PATIENT:
                    // Patient sees only patients they created
                    return getPatientsByCreator(username);
                default:
                    return List.of();
            }
        }
        return patientRepository.findAll();
    }
    
    // Get patients created by a specific user
    private List<Patient> getPatientsByCreator(String username) {
        return patientRepository.findAll().stream()
                .filter(patient -> patient.getAddress() != null && 
                       patient.getAddress().contains("Created by: " + username))
                .toList();
    }
    
    // Get patients for appointment booking (role-specific)
    public List<Patient> getPatientsForAppointmentBooking() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();
        Optional<User> currentUser = userService.findByUsername(username);
        
        if (currentUser.isPresent()) {
            User user = currentUser.get();
            switch (user.getRole()) {
                case ADMIN:
                    return patientRepository.findAll(); // Admin sees all patients
                case DOCTOR:
                    return patientRepository.findAll(); // Doctor sees all patients for appointments
                case PATIENT:
                    // Patient sees only patients they created for booking appointments
                    return getPatientsByCreator(username);
                default:
                    return List.of();
            }
        }
        return List.of();
    }
    
    public Optional<Patient> getPatientById(Long id) {
        return patientRepository.findById(id);
    }
    
    public Patient updatePatient(Patient patient) {
        return patientRepository.save(patient);
    }
    
    public void deletePatient(Long id) {
        patientRepository.deleteById(id);
    }
    
    public Optional<Patient> findByEmail(String email) {
        return patientRepository.findByEmail(email);
    }
    
    public Optional<Patient> findByPhone(String phone) {
        return patientRepository.findByPhone(phone);
    }
    
    public List<Patient> searchPatients(String searchTerm) {
        if (searchTerm == null || searchTerm.trim().isEmpty()) {
            return getAllPatients();
        }
        
        // Get all patients based on user role, then filter by search term
        List<Patient> allPatients = getAllPatients();
        return allPatients.stream()
                .filter(patient -> 
                    patient.getFirstName().toLowerCase().contains(searchTerm.toLowerCase()) ||
                    patient.getLastName().toLowerCase().contains(searchTerm.toLowerCase()) ||
                    patient.getEmail().toLowerCase().contains(searchTerm.toLowerCase()) ||
                    patient.getPhone().contains(searchTerm))
                .toList();
    }
    
    public List<Patient> getPatientsByGender(String gender) {
        List<Patient> allPatients = getAllPatients();
        return allPatients.stream()
                .filter(patient -> gender.equals(patient.getGender()))
                .toList();
    }
    
    public Long getTotalPatientCount() {
        return (long) getAllPatients().size(); // Count based on user's accessible patients
    }
    
    public boolean isEmailExists(String email) {
        return patientRepository.findByEmail(email).isPresent();
    }
    
    public boolean isPhoneExists(String phone) {
        return patientRepository.findByPhone(phone).isPresent();
    }
    
    public boolean isEmailExistsForOtherPatient(String email, Long patientId) {
        Optional<Patient> existingPatient = patientRepository.findByEmail(email);
        return existingPatient.isPresent() && !existingPatient.get().getId().equals(patientId);
    }
    
    public boolean isPhoneExistsForOtherPatient(String phone, Long patientId) {
        Optional<Patient> existingPatient = patientRepository.findByPhone(phone);
        return existingPatient.isPresent() && !existingPatient.get().getId().equals(patientId);
    }
    
    public boolean canUserModifyPatient(Long patientId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();
        Optional<User> currentUser = userService.findByUsername(username);
        Optional<Patient> patient = patientRepository.findById(patientId);
        
        if (currentUser.isPresent() && patient.isPresent()) {
            User user = currentUser.get();
            Patient p = patient.get();
            
            // Admin can modify any patient
            if (user.getRole() == User.Role.ADMIN) {
                return true;
            }
            
            // Doctors cannot modify patients
            if (user.getRole() == User.Role.DOCTOR) {
                return false;
            }
            
            // Patients can only modify patients they created
            if (user.getRole() == User.Role.PATIENT) {
                return p.getAddress() != null && p.getAddress().contains("Created by: " + username);
            }
        }
        return false;
    }
}