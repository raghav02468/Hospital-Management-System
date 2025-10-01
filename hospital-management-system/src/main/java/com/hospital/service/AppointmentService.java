package com.hospital.service;

import com.hospital.entity.Appointment;
import com.hospital.entity.Doctor;
import com.hospital.entity.Patient;
import com.hospital.entity.User;
import com.hospital.repository.AppointmentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class AppointmentService {
    
    @Autowired
    private AppointmentRepository appointmentRepository;
    
    @Autowired
    private PatientService patientService;
    
    @Autowired
    private DoctorService doctorService;
    
    @Autowired
    private UserService userService;
    
    public List<Appointment> getAllAppointments() {
        return appointmentRepository.findAll();
    }
    
    public Optional<Appointment> getAppointmentById(Long id) {
        return appointmentRepository.findById(id);
    }
    
    public Appointment saveAppointment(Appointment appointment) {
        return appointmentRepository.save(appointment);
    }
    
    public Appointment updateAppointment(Appointment appointment) {
        return appointmentRepository.save(appointment);
    }
    
    public void deleteAppointment(Long id) {
        appointmentRepository.deleteById(id);
    }
    
    public List<Appointment> getAppointmentsByPatient(Long patientId) {
        Optional<Patient> patient = patientService.getPatientById(patientId);
        return patient.map(appointmentRepository::findByPatient).orElse(List.of());
    }
    
    public List<Appointment> getAppointmentsByDoctor(Long doctorId) {
        Optional<Doctor> doctor = doctorService.getDoctorById(doctorId);
        return doctor.map(appointmentRepository::findByDoctor).orElse(List.of());
    }
    
    public List<Appointment> getAppointmentsByStatus(Appointment.AppointmentStatus status) {
        return appointmentRepository.findByStatus(status);
    }
    
    public List<Appointment> getAppointmentsByDateRange(LocalDateTime startDate, LocalDateTime endDate) {
        return appointmentRepository.findByAppointmentDateBetween(startDate, endDate);
    }
    
    public List<Appointment> getDoctorAppointmentsByDateRange(Long doctorId, LocalDateTime startDate, LocalDateTime endDate) {
        Optional<Doctor> doctor = doctorService.getDoctorById(doctorId);
        return doctor.map(d -> appointmentRepository.findByDoctorAndAppointmentDateBetween(d, startDate, endDate))
                     .orElse(List.of());
    }
    
    public List<Appointment> getPatientAppointmentsByDateRange(Long patientId, LocalDateTime startDate, LocalDateTime endDate) {
        Optional<Patient> patient = patientService.getPatientById(patientId);
        return patient.map(p -> appointmentRepository.findByPatientAndAppointmentDateBetween(p, startDate, endDate))
                      .orElse(List.of());
    }
    
    public List<Appointment> getUpcomingAppointments() {
        return appointmentRepository.findUpcomingAppointments(LocalDateTime.now());
    }
    
    public List<Appointment> getUpcomingAppointmentsByDoctor(Long doctorId) {
        Optional<Doctor> doctor = doctorService.getDoctorById(doctorId);
        return doctor.map(d -> appointmentRepository.findUpcomingAppointmentsByDoctor(d, LocalDateTime.now()))
                     .orElse(List.of());
    }
    
    public Long getTotalAppointmentCount() {
        return appointmentRepository.count();
    }
    
    public Long getAppointmentCountByStatus(Appointment.AppointmentStatus status) {
        return (long) getAppointmentsByStatus(status).size();
    }
    
    public Long getUpcomingAppointmentCount() {
        return (long) getUpcomingAppointments().size();
    }
    
    public Appointment createAppointment(Long patientId, Long doctorId, LocalDateTime appointmentDate, String reason) {
        Optional<Patient> patient = patientService.getPatientById(patientId);
        Optional<Doctor> doctor = doctorService.getDoctorById(doctorId);
        
        if (patient.isPresent() && doctor.isPresent()) {
            Appointment appointment = new Appointment(patient.get(), doctor.get(), appointmentDate, reason);
            return saveAppointment(appointment);
        }
        throw new IllegalArgumentException("Invalid patient or doctor ID");
    }
    
    public boolean isTimeSlotAvailable(Long doctorId, LocalDateTime appointmentDate) {
        Optional<Doctor> doctor = doctorService.getDoctorById(doctorId);
        if (doctor.isPresent()) {
            LocalDateTime startTime = appointmentDate.minusMinutes(30);
            LocalDateTime endTime = appointmentDate.plusMinutes(30);
            List<Appointment> conflictingAppointments = 
                appointmentRepository.findByDoctorAndAppointmentDateBetween(doctor.get(), startTime, endTime);
            return conflictingAppointments.isEmpty();
        }
        return false;
    }
    
    public void updateAppointmentStatus(Long appointmentId, Appointment.AppointmentStatus status) {
        Optional<Appointment> appointmentOpt = getAppointmentById(appointmentId);
        if (appointmentOpt.isPresent()) {
            Appointment appointment = appointmentOpt.get();
            appointment.setStatus(status);
            saveAppointment(appointment);
        }
    }
    
    public List<Appointment> getTodayAppointments() {
        LocalDateTime startOfDay = LocalDateTime.now().withHour(0).withMinute(0).withSecond(0);
        LocalDateTime endOfDay = LocalDateTime.now().withHour(23).withMinute(59).withSecond(59);
        return getAppointmentsByDateRange(startOfDay, endOfDay);
    }
    
    // Fixed: Allow users to modify/delete appointments they created
    public boolean canUserModifyAppointment(Long appointmentId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();
        Optional<User> currentUser = userService.findByUsername(username);
        Optional<Appointment> appointment = getAppointmentById(appointmentId);
        
        if (currentUser.isPresent() && appointment.isPresent()) {
            User user = currentUser.get();
            Appointment appt = appointment.get();
            
            // Admin can modify any appointment
            if (user.getRole() == User.Role.ADMIN) {
                return true;
            }
            
            // Doctor can modify appointments where they are the doctor
            if (user.getRole() == User.Role.DOCTOR) {
                // Check if this doctor created/owns the doctor profile
                return appt.getDoctor().getQualification() != null && 
                       appt.getDoctor().getQualification().contains("Created by: " + username);
            }
            
            // Patient can modify appointments where they created the patient
            if (user.getRole() == User.Role.PATIENT) {
                return appt.getPatient().getAddress() != null && 
                       appt.getPatient().getAddress().contains("Created by: " + username);
            }
        }
        return false;
    }
    
    // Fixed: Allow users to change status of appointments they're involved in
    public boolean canUserChangeAppointmentStatus(Long appointmentId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();
        Optional<User> currentUser = userService.findByUsername(username);
        Optional<Appointment> appointment = getAppointmentById(appointmentId);
        
        if (currentUser.isPresent() && appointment.isPresent()) {
            User user = currentUser.get();
            Appointment appt = appointment.get();
            
            // Admin can change any appointment status
            if (user.getRole() == User.Role.ADMIN) {
                return true;
            }
            
            // Doctor can change status of appointments where they are the doctor
            if (user.getRole() == User.Role.DOCTOR) {
                return appt.getDoctor().getQualification() != null && 
                       appt.getDoctor().getQualification().contains("Created by: " + username);
            }
            
            // Patient can change status of appointments they created
            if (user.getRole() == User.Role.PATIENT) {
                return appt.getPatient().getAddress() != null && 
                       appt.getPatient().getAddress().contains("Created by: " + username);
            }
        }
        return false;
    }
}