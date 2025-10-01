package com.hospital.controller;

import com.hospital.entity.Appointment;
import com.hospital.entity.Doctor;
import com.hospital.entity.Patient;
import com.hospital.service.AppointmentService;
import com.hospital.service.DoctorService;
import com.hospital.service.PatientService;
import com.hospital.service.TimeSlotService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/appointments")
public class AppointmentController {
    
    @Autowired
    private AppointmentService appointmentService;
    
    @Autowired
    private PatientService patientService;
    
    @Autowired
    private DoctorService doctorService;
    
    @Autowired
    private TimeSlotService timeSlotService;
    
    @GetMapping
    public String listAppointments(@RequestParam(value = "status", required = false) String status,
                                 @RequestParam(value = "doctorId", required = false) Long doctorId,
                                 @RequestParam(value = "patientId", required = false) Long patientId,
                                 Model model) {
        List<Appointment> appointments;
        
        // Fixed filter logic - check each parameter properly
        if (status != null && !status.isEmpty() && !status.equals("")) {
            try {
                Appointment.AppointmentStatus appointmentStatus = Appointment.AppointmentStatus.valueOf(status.toUpperCase());
                appointments = appointmentService.getAppointmentsByStatus(appointmentStatus);
                model.addAttribute("selectedStatus", status);
            } catch (IllegalArgumentException e) {
                appointments = appointmentService.getAllAppointments();
            }
        } else if (doctorId != null && doctorId > 0) {
            appointments = appointmentService.getAppointmentsByDoctor(doctorId);
            model.addAttribute("selectedDoctorId", doctorId);
        } else if (patientId != null && patientId > 0) {
            appointments = appointmentService.getAppointmentsByPatient(patientId);
            model.addAttribute("selectedPatientId", patientId);
        } else {
            appointments = appointmentService.getAllAppointments();
        }
        
        model.addAttribute("appointments", appointments);
        model.addAttribute("doctors", doctorService.getAllDoctors());
        model.addAttribute("patients", patientService.getAllPatients());
        model.addAttribute("statuses", Appointment.AppointmentStatus.values());
        return "appointments";
    }
    
    @GetMapping("/add")
    public String showAddAppointmentForm(@RequestParam(value = "patientId", required = false) Long patientId,
                                       @RequestParam(value = "doctorId", required = false) Long doctorId,
                                       Model model) {
        Appointment appointment = new Appointment();
        
        if (patientId != null) {
            Optional<Patient> patient = patientService.getPatientById(patientId);
            patient.ifPresent(appointment::setPatient);
        }
        
        if (doctorId != null) {
            Optional<Doctor> doctor = doctorService.getDoctorById(doctorId);
            doctor.ifPresent(appointment::setDoctor);
        }
        
        model.addAttribute("appointment", appointment);
        model.addAttribute("doctors", doctorService.getAvailableDoctorsForAppointmentBooking());
        model.addAttribute("patients", patientService.getPatientsForAppointmentBooking());
        model.addAttribute("isEdit", false);
        return "appointment-form";
    }
    
    @PostMapping("/add")
    public String addAppointment(@Valid @ModelAttribute("appointment") Appointment appointment,
                               BindingResult result,
                               @RequestParam("patientId") Long patientId,
                               @RequestParam("doctorId") Long doctorId,
                               Model model,
                               RedirectAttributes redirectAttributes) {
        
        // Set patient and doctor
        Optional<Patient> patient = patientService.getPatientById(patientId);
        Optional<Doctor> doctor = doctorService.getDoctorById(doctorId);
        
        if (patient.isEmpty()) {
            result.rejectValue("patient", "error.appointment", "Please select a valid patient");
        } else {
            appointment.setPatient(patient.get());
        }
        
        if (doctor.isEmpty()) {
            result.rejectValue("doctor", "error.appointment", "Please select a valid doctor");
        } else {
            appointment.setDoctor(doctor.get());
        }
        
        if (result.hasErrors()) {
            model.addAttribute("doctors", doctorService.getAvailableDoctors());
            model.addAttribute("patients", patientService.getAllPatients());
            model.addAttribute("isEdit", false);
            return "appointment-form";
        }
        
        // Check if appointment is in the future
        if (appointment.getAppointmentDate().isBefore(LocalDateTime.now())) {
            result.rejectValue("appointmentDate", "error.appointment", "Appointment date must be in the future");
            model.addAttribute("doctors", doctorService.getAvailableDoctors());
            model.addAttribute("patients", patientService.getAllPatients());
            model.addAttribute("isEdit", false);
            return "appointment-form";
        }
        
        // Check if time slot is available using TimeSlotService
        if (!timeSlotService.isTimeSlotAvailable(doctorId, appointment.getAppointmentDate())) {
            result.rejectValue("appointmentDate", "error.appointment", "This time slot is not available for the selected doctor");
            model.addAttribute("doctors", doctorService.getAvailableDoctors());
            model.addAttribute("patients", patientService.getAllPatients());
            model.addAttribute("isEdit", false);
            return "appointment-form";
        }
        
        try {
            appointmentService.saveAppointment(appointment);
            redirectAttributes.addFlashAttribute("successMessage", "Appointment scheduled successfully!");
            return "redirect:/appointments";
        } catch (Exception e) {
            model.addAttribute("errorMessage", "Error scheduling appointment: " + e.getMessage());
            model.addAttribute("doctors", doctorService.getAvailableDoctors());
            model.addAttribute("patients", patientService.getAllPatients());
            model.addAttribute("isEdit", false);
            return "appointment-form";
        }
    }
    
    @GetMapping("/view/{id}")
    public String viewAppointment(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        Optional<Appointment> appointment = appointmentService.getAppointmentById(id);
        if (appointment.isPresent()) {
            model.addAttribute("appointment", appointment.get());
            return "appointment-detail";
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Appointment not found");
            return "redirect:/appointments";
        }
    }
    @GetMapping("/edit/{id}")
    public String showEditAppointmentForm(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        // Check if user can modify this appointment
        if (!appointmentService.canUserModifyAppointment(id)) {
            redirectAttributes.addFlashAttribute("errorMessage", 
                "You don't have permission to edit this appointment. Only administrators can modify appointments.");
            return "redirect:/appointments";
        }
        
        Optional<Appointment> appointment = appointmentService.getAppointmentById(id);
        if (appointment.isPresent()) {
            model.addAttribute("appointment", appointment.get());
            model.addAttribute("isEdit", true);
            model.addAttribute("doctors", doctorService.getAvailableDoctorsForAppointmentBooking());
            model.addAttribute("patients", patientService.getPatientsForAppointmentBooking());
            model.addAttribute("statuses", Appointment.AppointmentStatus.values());
            return "appointment-form";
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Appointment not found");
            return "redirect:/appointments";
        }
    }

    @PostMapping("/edit/{id}")
    public String updateAppointment(@PathVariable Long id,
                                  @Valid @ModelAttribute("appointment") Appointment appointment,
                                  BindingResult result,
                                  @RequestParam("patientId") Long patientId,
                                  @RequestParam("doctorId") Long doctorId,
                                  Model model,
                                  RedirectAttributes redirectAttributes) {
        
        // Check if user can modify this appointment
        if (!appointmentService.canUserModifyAppointment(id)) {
            redirectAttributes.addFlashAttribute("errorMessage", 
                "You don't have permission to modify this appointment. Only administrators can modify appointments.");
            return "redirect:/appointments";
        }
        
        appointment.setId(id);
        
        // Set patient and doctor
        Optional<Patient> patient = patientService.getPatientById(patientId);
        Optional<Doctor> doctor = doctorService.getDoctorById(doctorId);
        
        if (patient.isEmpty()) {
            result.rejectValue("patient", "error.appointment", "Please select a valid patient");
        } else {
            appointment.setPatient(patient.get());
        }
        
        if (doctor.isEmpty()) {
            result.rejectValue("doctor", "error.appointment", "Please select a valid doctor");
        } else {
            appointment.setDoctor(doctor.get());
        }
        
        if (result.hasErrors()) {
            model.addAttribute("isEdit", true);
            model.addAttribute("doctors", doctorService.getAvailableDoctorsForAppointmentBooking());
            model.addAttribute("patients", patientService.getPatientsForAppointmentBooking());
            model.addAttribute("statuses", Appointment.AppointmentStatus.values());
            return "appointment-form";
        }
        
        try {
            appointmentService.saveAppointment(appointment);
            redirectAttributes.addFlashAttribute("successMessage", "Appointment updated successfully!");
            return "redirect:/appointments";
        } catch (Exception e) {
            model.addAttribute("errorMessage", "Error updating appointment: " + e.getMessage());
            model.addAttribute("isEdit", true);
            model.addAttribute("doctors", doctorService.getAvailableDoctorsForAppointmentBooking());
            model.addAttribute("patients", patientService.getPatientsForAppointmentBooking());
            model.addAttribute("statuses", Appointment.AppointmentStatus.values());
            return "appointment-form";
        }
    }

    @GetMapping("/delete/{id}")
    public String deleteAppointment(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            // Check if user can modify this appointment
            if (!appointmentService.canUserModifyAppointment(id)) {
                redirectAttributes.addFlashAttribute("errorMessage", 
                    "You don't have permission to delete this appointment. Only administrators can delete appointments.");
                return "redirect:/appointments";
            }
            
            Optional<Appointment> appointment = appointmentService.getAppointmentById(id);
            if (appointment.isPresent()) {
                appointmentService.deleteAppointment(id);
                redirectAttributes.addFlashAttribute("successMessage", "Appointment deleted successfully!");
            } else {
                redirectAttributes.addFlashAttribute("errorMessage", "Appointment not found");
            }
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error deleting appointment: " + e.getMessage());
        }
        return "redirect:/appointments";
    }

    @PostMapping("/update-status/{id}")
    public String updateAppointmentStatus(@PathVariable Long id,
                                        @RequestParam("status") String status,
                                        RedirectAttributes redirectAttributes) {
        try {
            // Check if user can change appointment status
            if (!appointmentService.canUserChangeAppointmentStatus(id)) {
                redirectAttributes.addFlashAttribute("errorMessage", 
                    "You don't have permission to change this appointment status.");
                return "redirect:/appointments";
            }
            
            Appointment.AppointmentStatus appointmentStatus = Appointment.AppointmentStatus.valueOf(status.toUpperCase());
            appointmentService.updateAppointmentStatus(id, appointmentStatus);
            redirectAttributes.addFlashAttribute("successMessage", "Appointment status updated successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error updating appointment status: " + e.getMessage());
        }
        return "redirect:/appointments";
    }
    
    @GetMapping("/today")
    public String getTodayAppointments(Model model) {
        List<Appointment> appointments = appointmentService.getTodayAppointments();
        model.addAttribute("appointments", appointments);
        model.addAttribute("pageTitle", "Today's Appointments");
        model.addAttribute("doctors", doctorService.getAllDoctors());
        model.addAttribute("patients", patientService.getAllPatients());
        model.addAttribute("statuses", Appointment.AppointmentStatus.values());
        return "appointments";
    }
    
    @GetMapping("/upcoming")
    public String getUpcomingAppointments(Model model) {
        List<Appointment> appointments = appointmentService.getUpcomingAppointments();
        model.addAttribute("appointments", appointments);
        model.addAttribute("pageTitle", "Upcoming Appointments");
        model.addAttribute("doctors", doctorService.getAllDoctors());
        model.addAttribute("patients", patientService.getAllPatients());
        model.addAttribute("statuses", Appointment.AppointmentStatus.values());
        return "appointments";
    }
    
    // AJAX API endpoints
    @GetMapping("/api/available-slots")
    @ResponseBody
    public List<String> getAvailableTimeSlots(@RequestParam Long doctorId, @RequestParam String date) {
        try {
            LocalDate appointmentDate = LocalDate.parse(date);
            return timeSlotService.getFormattedAvailableTimeSlots(doctorId, appointmentDate);
        } catch (Exception e) {
            // Return empty list if error
            return new ArrayList<>();
        }
    }
    
    @GetMapping("/api/check-availability")
    @ResponseBody
    public boolean checkTimeSlotAvailability(@RequestParam Long doctorId, 
                                           @RequestParam String appointmentDate) {
        try {
            LocalDateTime dateTime = LocalDateTime.parse(appointmentDate);
            return timeSlotService.isTimeSlotAvailable(doctorId, dateTime);
        } catch (Exception e) {
            return false;
        }
    }
    
    @GetMapping("/api/doctor/{doctorId}")
    @ResponseBody
    public List<Appointment> getDoctorAppointments(@PathVariable Long doctorId) {
        return appointmentService.getUpcomingAppointmentsByDoctor(doctorId);
    }
}