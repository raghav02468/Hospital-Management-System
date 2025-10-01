package com.hospital.controller;

import com.hospital.entity.Appointment;
import com.hospital.service.AppointmentService;
import com.hospital.service.DoctorService;
import com.hospital.service.PatientService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@Controller
public class HomeController {
    
    @Autowired
    private PatientService patientService;
    
    @Autowired
    private DoctorService doctorService;
    
    @Autowired
    private AppointmentService appointmentService;
    
    @GetMapping("/")
    public String home(Model model) {
        try {
            // Dashboard statistics
            Long totalPatients = patientService.getTotalPatientCount();
            Long totalDoctors = doctorService.getTotalDoctorCount();
            Long availableDoctors = doctorService.getAvailableDoctorCount();
            Long upcomingAppointments = appointmentService.getUpcomingAppointmentCount();
            Long scheduledAppointments = appointmentService.getAppointmentCountByStatus(Appointment.AppointmentStatus.SCHEDULED);
            Long completedAppointments = appointmentService.getAppointmentCountByStatus(Appointment.AppointmentStatus.COMPLETED);
            
            // Recent appointments
            List<Appointment> todayAppointments = appointmentService.getTodayAppointments();
            List<Appointment> upcomingAppointmentsList = appointmentService.getUpcomingAppointments();
            
            // Limit the lists to show only recent items (max 5)
            if (upcomingAppointmentsList.size() > 5) {
                upcomingAppointmentsList = upcomingAppointmentsList.subList(0, 5);
            }
            
            if (todayAppointments.size() > 5) {
                todayAppointments = todayAppointments.subList(0, 5);
            }
            
            // Add attributes to model
            model.addAttribute("totalPatients", totalPatients != null ? totalPatients : 0);
            model.addAttribute("totalDoctors", totalDoctors != null ? totalDoctors : 0);
            model.addAttribute("availableDoctors", availableDoctors != null ? availableDoctors : 0);
            model.addAttribute("upcomingAppointments", upcomingAppointments != null ? upcomingAppointments : 0);
            model.addAttribute("scheduledAppointments", scheduledAppointments != null ? scheduledAppointments : 0);
            model.addAttribute("completedAppointments", completedAppointments != null ? completedAppointments : 0);
            model.addAttribute("todayAppointments", todayAppointments != null ? todayAppointments : List.of());
            model.addAttribute("recentUpcomingAppointments", upcomingAppointmentsList != null ? upcomingAppointmentsList : List.of());
            
        } catch (Exception e) {
            // Handle any errors gracefully
            model.addAttribute("totalPatients", 0);
            model.addAttribute("totalDoctors", 0);
            model.addAttribute("availableDoctors", 0);
            model.addAttribute("upcomingAppointments", 0);
            model.addAttribute("scheduledAppointments", 0);
            model.addAttribute("completedAppointments", 0);
            model.addAttribute("todayAppointments", List.of());
            model.addAttribute("recentUpcomingAppointments", List.of());
            model.addAttribute("errorMessage", "Error loading dashboard data: " + e.getMessage());
        }
        
        return "index";
    }
    
    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        return home(model); // Redirect to home method
    }
}