package com.hospital.controller;

import com.hospital.entity.Doctor;
import com.hospital.service.DoctorService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/doctors")
public class DoctorController {
    
    @Autowired
    private DoctorService doctorService;
    
    @GetMapping
    public String listDoctors(@RequestParam(value = "search", required = false) String search, 
                            @RequestParam(value = "specialization", required = false) String specialization,
                            Model model) {
        List<Doctor> doctors;
        
        if (search != null && !search.trim().isEmpty()) {
            doctors = doctorService.searchDoctors(search);
            model.addAttribute("searchTerm", search);
        } else if (specialization != null && !specialization.trim().isEmpty()) {
            doctors = doctorService.getDoctorsBySpecialization(specialization);
            model.addAttribute("selectedSpecialization", specialization);
        } else {
            doctors = doctorService.getAllDoctors();
        }
        
        model.addAttribute("doctors", doctors);
        model.addAttribute("specializations", doctorService.getAllSpecializations());
        return "doctors";
    }
    
    @GetMapping("/add")
    public String showAddDoctorForm(Model model, RedirectAttributes redirectAttributes) {
        // Check if user can add doctor
        if (!doctorService.canUserAddDoctor()) {
            redirectAttributes.addFlashAttribute("errorMessage", 
                "You have already added a doctor profile or don't have permission to add doctors. Doctors can only add one profile.");
            return "redirect:/doctors";
        }
        
        model.addAttribute("doctor", new Doctor());
        model.addAttribute("specializations", doctorService.getAllSpecializations());
        model.addAttribute("isEdit", false);
        return "doctor-form";
    }
    
    @PostMapping("/add")
    public String addDoctor(@Valid @ModelAttribute("doctor") Doctor doctor, 
                          BindingResult result, 
                          Model model,
                          RedirectAttributes redirectAttributes) {
        
        // Check if user can add doctor
        if (!doctorService.canUserAddDoctor()) {
            redirectAttributes.addFlashAttribute("errorMessage", 
                "You have already added a doctor profile or don't have permission to add doctors.");
            return "redirect:/doctors";
        }
        
        if (result.hasErrors()) {
            model.addAttribute("specializations", doctorService.getAllSpecializations());
            model.addAttribute("isEdit", false);
            return "doctor-form";
        }
        
        // Check if email already exists
        if (doctorService.isEmailExists(doctor.getEmail())) {
            result.rejectValue("email", "error.doctor", "Email already exists");
            model.addAttribute("specializations", doctorService.getAllSpecializations());
            model.addAttribute("isEdit", false);
            return "doctor-form";
        }
        
        // Check if license number already exists
        if (doctorService.isLicenseNumberExists(doctor.getLicenseNumber())) {
            result.rejectValue("licenseNumber", "error.doctor", "License number already exists");
            model.addAttribute("specializations", doctorService.getAllSpecializations());
            model.addAttribute("isEdit", false);
            return "doctor-form";
        }
        
        try {
            doctorService.saveDoctor(doctor);
            redirectAttributes.addFlashAttribute("successMessage", "Doctor added successfully!");
            return "redirect:/doctors";
        } catch (Exception e) {
            model.addAttribute("errorMessage", "Error adding doctor: " + e.getMessage());
            model.addAttribute("specializations", doctorService.getAllSpecializations());
            model.addAttribute("isEdit", false);
            return "doctor-form";
        }
    }
    
    @GetMapping("/view/{id}")
    public String viewDoctor(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        Optional<Doctor> doctor = doctorService.getDoctorById(id);
        if (doctor.isPresent()) {
            model.addAttribute("doctor", doctor.get());
            return "doctor-detail";
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Doctor not found");
            return "redirect:/doctors";
        }
    }
    
    @GetMapping("/edit/{id}")
    public String showEditDoctorForm(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        // Check if user can modify this doctor
        if (!doctorService.canUserModifyDoctor(id)) {
            redirectAttributes.addFlashAttribute("errorMessage", 
                "You don't have permission to edit this doctor profile.");
            return "redirect:/doctors";
        }
        
        Optional<Doctor> doctor = doctorService.getDoctorById(id);
        if (doctor.isPresent()) {
            model.addAttribute("doctor", doctor.get());
            model.addAttribute("isEdit", true);
            model.addAttribute("specializations", doctorService.getAllSpecializations());
            return "doctor-form";
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Doctor not found");
            return "redirect:/doctors";
        }
    }
    
    @PostMapping("/edit/{id}")
    public String updateDoctor(@PathVariable Long id, 
                             @Valid @ModelAttribute("doctor") Doctor doctor,
                             BindingResult result,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        
        // Check if user can modify this doctor
        if (!doctorService.canUserModifyDoctor(id)) {
            redirectAttributes.addFlashAttribute("errorMessage", 
                "You don't have permission to modify this doctor profile.");
            return "redirect:/doctors";
        }
        
        doctor.setId(id);
        
        if (result.hasErrors()) {
            model.addAttribute("isEdit", true);
            model.addAttribute("specializations", doctorService.getAllSpecializations());
            return "doctor-form";
        }
        
        // Check if email already exists for other doctor
        Optional<Doctor> existingByEmail = doctorService.findByEmail(doctor.getEmail());
        if (existingByEmail.isPresent() && !existingByEmail.get().getId().equals(id)) {
            result.rejectValue("email", "error.doctor", "Email already exists");
            model.addAttribute("isEdit", true);
            model.addAttribute("specializations", doctorService.getAllSpecializations());
            return "doctor-form";
        }
        
        // Check if license number already exists for other doctor
        Optional<Doctor> existingByLicense = doctorService.findByLicenseNumber(doctor.getLicenseNumber());
        if (existingByLicense.isPresent() && !existingByLicense.get().getId().equals(id)) {
            result.rejectValue("licenseNumber", "error.doctor", "License number already exists");
            model.addAttribute("isEdit", true);
            model.addAttribute("specializations", doctorService.getAllSpecializations());
            return "doctor-form";
        }
        
        try {
            doctorService.saveDoctor(doctor);
            redirectAttributes.addFlashAttribute("successMessage", "Doctor updated successfully!");
            return "redirect:/doctors";
        } catch (Exception e) {
            model.addAttribute("errorMessage", "Error updating doctor: " + e.getMessage());
            model.addAttribute("isEdit", true);
            model.addAttribute("specializations", doctorService.getAllSpecializations());
            return "doctor-form";
        }
    }
    
    @GetMapping("/delete/{id}")
    public String deleteDoctor(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            // Check if user can modify this doctor
            if (!doctorService.canUserModifyDoctor(id)) {
                redirectAttributes.addFlashAttribute("errorMessage", 
                    "You don't have permission to delete this doctor profile.");
                return "redirect:/doctors";
            }
            
            Optional<Doctor> doctor = doctorService.getDoctorById(id);
            if (doctor.isPresent()) {
                doctorService.deleteDoctor(id);
                redirectAttributes.addFlashAttribute("successMessage", "Doctor deleted successfully! You can now add a new doctor profile.");
            } else {
                redirectAttributes.addFlashAttribute("errorMessage", "Doctor not found");
            }
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error deleting doctor: " + e.getMessage());
        }
        return "redirect:/doctors";
    }
    
    @GetMapping("/toggle-availability/{id}")
    public String toggleAvailability(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            // Check if user can toggle availability
            if (!doctorService.canUserToggleAvailability(id)) {
                redirectAttributes.addFlashAttribute("errorMessage", 
                    "You don't have permission to change this doctor's availability status.");
                return "redirect:/doctors";
            }
            
            doctorService.toggleDoctorAvailability(id);
            redirectAttributes.addFlashAttribute("successMessage", "Doctor availability updated successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error updating doctor availability: " + e.getMessage());
        }
        return "redirect:/doctors";
    }
    
    // AJAX API endpoints
    @GetMapping("/api/all")
    @ResponseBody
    public List<Doctor> getAllDoctorsApi() {
        return doctorService.getAllDoctors();
    }
    
    @GetMapping("/api/available")
    @ResponseBody
    public List<Doctor> getAvailableDoctorsApi() {
        return doctorService.getAvailableDoctors();
    }
    
    @GetMapping("/api/search")
    @ResponseBody
    public List<Doctor> searchDoctorsApi(@RequestParam String term) {
        return doctorService.searchDoctors(term);
    }
    
    @GetMapping("/api/{id}")
    @ResponseBody
    public Optional<Doctor> getDoctorApi(@PathVariable Long id) {
        return doctorService.getDoctorById(id);
    }
    
    @GetMapping("/api/appointment-booking")
    @ResponseBody
    public List<Doctor> getDoctorsForAppointmentBookingApi() {
        return doctorService.getAvailableDoctorsForAppointmentBooking();
    }
}