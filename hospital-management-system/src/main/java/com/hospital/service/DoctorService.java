package com.hospital.service;

import com.hospital.entity.Doctor;
import com.hospital.entity.User;
import com.hospital.repository.DoctorRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class DoctorService {
    
    @Autowired
    private DoctorRepository doctorRepository;
    
    @Autowired
    private UserService userService;
    
    // Save doctor with creator tracking
    public Doctor saveDoctor(Doctor doctor) {
        // Set the creator when saving a new doctor
        if (doctor.getId() == null) {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            String username = auth.getName();
            
            // Track creator using qualification field temporarily
            Optional<User> currentUser = userService.findByUsername(username);
            if (currentUser.isPresent()) {
                String existingQualification = doctor.getQualification() != null ? doctor.getQualification() : "";
                if (existingQualification.isEmpty()) {
                    doctor.setQualification("Created by: " + username);
                } else {
                    doctor.setQualification(existingQualification + " (Created by: " + username + ")");
                }
            }
        }
        return doctorRepository.save(doctor);
    }
    
    public List<Doctor> getAllDoctors() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();
        Optional<User> currentUser = userService.findByUsername(username);
        
        if (currentUser.isPresent()) {
            User user = currentUser.get();
            switch (user.getRole()) {
                case ADMIN:
                    return doctorRepository.findAll(); // Admin sees all doctors
                case PATIENT:
                    return doctorRepository.findAll(); // Patient sees all doctors
                case DOCTOR:
                    // Doctor sees only doctor they added (themselves)
                    return getDoctorsByCreator(username);
                default:
                    return List.of();
            }
        }
        return doctorRepository.findAll();
    }
    
    // Get doctors created by a specific user
    private List<Doctor> getDoctorsByCreator(String username) {
        return doctorRepository.findAll().stream()
                .filter(doctor -> doctor.getQualification() != null && 
                       doctor.getQualification().contains("Created by: " + username))
                .toList();
    }
    
    // Get doctors for appointment booking (role-specific)
    public List<Doctor> getDoctorsForAppointmentBooking() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();
        Optional<User> currentUser = userService.findByUsername(username);
        
        if (currentUser.isPresent()) {
            User user = currentUser.get();
            switch (user.getRole()) {
                case ADMIN:
                    return doctorRepository.findByIsAvailable(true); // Admin sees all available doctors
                case PATIENT:
                    return doctorRepository.findByIsAvailable(true); // Patient sees all available doctors for booking
                case DOCTOR:
                    // Doctor sees only their own profile for appointment booking (they book for themselves)
                    return getDoctorsByCreator(username).stream()
                            .filter(doctor -> Boolean.TRUE.equals(doctor.getIsAvailable()))
                            .toList();
                default:
                    return List.of();
            }
        }
        return List.of();
    }
    
    // Get available doctors for appointment booking
    public List<Doctor> getAvailableDoctorsForAppointmentBooking() {
        return getDoctorsForAppointmentBooking();
    }
    
    public Optional<Doctor> getDoctorById(Long id) {
        return doctorRepository.findById(id);
    }
    
    public Doctor updateDoctor(Doctor doctor) {
        return doctorRepository.save(doctor);
    }
    
    public void deleteDoctor(Long id) {
        doctorRepository.deleteById(id);
    }
    
    public Optional<Doctor> findByEmail(String email) {
        return doctorRepository.findByEmail(email);
    }
    
    public Optional<Doctor> findByLicenseNumber(String licenseNumber) {
        return doctorRepository.findByLicenseNumber(licenseNumber);
    }
    
    public List<Doctor> getDoctorsBySpecialization(String specialization) {
        List<Doctor> allDoctors = getAllDoctors();
        return allDoctors.stream()
                .filter(doctor -> specialization.equalsIgnoreCase(doctor.getSpecialization()))
                .toList();
    }
    
    public List<Doctor> getAvailableDoctors() {
        List<Doctor> allDoctors = getAllDoctors();
        return allDoctors.stream()
                .filter(doctor -> Boolean.TRUE.equals(doctor.getIsAvailable()))
                .toList();
    }
    
    public List<Doctor> searchDoctors(String searchTerm) {
        if (searchTerm == null || searchTerm.trim().isEmpty()) {
            return getAllDoctors();
        }
        
        List<Doctor> allDoctors = getAllDoctors();
        return allDoctors.stream()
                .filter(doctor -> 
                    doctor.getFirstName().toLowerCase().contains(searchTerm.toLowerCase()) ||
                    doctor.getLastName().toLowerCase().contains(searchTerm.toLowerCase()) ||
                    doctor.getSpecialization().toLowerCase().contains(searchTerm.toLowerCase()) ||
                    doctor.getEmail().toLowerCase().contains(searchTerm.toLowerCase()))
                .toList();
    }
    
    public List<String> getAllSpecializations() {
        return List.of("Cardiology", "Dermatology", "Pediatrics", "Neurology", "Orthopedics", 
                      "Oncology", "Psychiatry", "General Medicine", "Surgery", "Radiology");
    }
    
    public Long getTotalDoctorCount() {
        return (long) getAllDoctors().size();
    }
    
    public Long getAvailableDoctorCount() {
        return (long) getAvailableDoctors().size();
    }
    
    public boolean isEmailExists(String email) {
        return doctorRepository.findByEmail(email).isPresent();
    }
    
    public boolean isLicenseNumberExists(String licenseNumber) {
        return doctorRepository.findByLicenseNumber(licenseNumber).isPresent();
    }
    
    public void toggleDoctorAvailability(Long doctorId) {
        Optional<Doctor> doctorOpt = doctorRepository.findById(doctorId);
        if (doctorOpt.isPresent()) {
            Doctor doctor = doctorOpt.get();
            doctor.setIsAvailable(!doctor.getIsAvailable());
            doctorRepository.save(doctor);
        }
    }
    
    public boolean canUserAddDoctor() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();
        Optional<User> currentUser = userService.findByUsername(username);
        
        if (currentUser.isPresent()) {
            User user = currentUser.get();
            
            // Admin can add unlimited doctors
            if (user.getRole() == User.Role.ADMIN) {
                return true;
            }
            
            // Doctor can add only one doctor (themselves)
            if (user.getRole() == User.Role.DOCTOR) {
                List<Doctor> userDoctors = getDoctorsByCreator(username);
                return userDoctors.isEmpty();
            }
            
            // Patients cannot add doctors
            return false;
        }
        return false;
    }
    
    public boolean canUserModifyDoctor(Long doctorId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();
        Optional<User> currentUser = userService.findByUsername(username);
        Optional<Doctor> doctor = doctorRepository.findById(doctorId);
        
        if (currentUser.isPresent() && doctor.isPresent()) {
            User user = currentUser.get();
            Doctor d = doctor.get();
            
            // Admin can modify any doctor
            if (user.getRole() == User.Role.ADMIN) {
                return true;
            }
            
            // Doctor can only modify their own profile
            if (user.getRole() == User.Role.DOCTOR) {
                return d.getQualification() != null && 
                       d.getQualification().contains("Created by: " + username);
            }
            
            // Patients cannot modify doctors
            return false;
        }
        return false;
    }
    
    public boolean canUserToggleAvailability(Long doctorId) {
        return canUserModifyDoctor(doctorId);
    }
}