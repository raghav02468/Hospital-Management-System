package com.hospital.controller;

import com.hospital.entity.Patient;
import com.hospital.service.PatientService;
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
@RequestMapping("/patients")
public class PatientController {
    
    @Autowired
    private PatientService patientService;
    
    @GetMapping
    public String listPatients(@RequestParam(value = "search", required = false) String search, Model model) {
        List<Patient> patients;
        if (search != null && !search.trim().isEmpty()) {
            patients = patientService.searchPatients(search);
            model.addAttribute("searchTerm", search);
        } else {
            patients = patientService.getAllPatients();
        }
        model.addAttribute("patients", patients);
        return "patients";
    }
    
    @GetMapping("/add")
    public String showAddPatientForm(Model model) {
        model.addAttribute("patient", new Patient());
        model.addAttribute("isEdit", false);
        return "patient-form";
    }
    
    @PostMapping("/add")
    public String addPatient(@Valid @ModelAttribute("patient") Patient patient, 
                           BindingResult result, 
                           Model model,
                           RedirectAttributes redirectAttributes) {
        
        if (result.hasErrors()) {
            model.addAttribute("isEdit", false);
            return "patient-form";
        }
        
        // Check if email already exists
        if (patientService.isEmailExists(patient.getEmail())) {
            result.rejectValue("email", "error.patient", "Email already exists");
            model.addAttribute("isEdit", false);
            return "patient-form";
        }
        
        // Check if phone already exists
        if (patientService.isPhoneExists(patient.getPhone())) {
            result.rejectValue("phone", "error.patient", "Phone number already exists");
            model.addAttribute("isEdit", false);
            return "patient-form";
        }
        
        try {
            patientService.savePatient(patient);
            redirectAttributes.addFlashAttribute("successMessage", "Patient added successfully!");
            return "redirect:/patients";
        } catch (Exception e) {
            model.addAttribute("errorMessage", "Error adding patient: " + e.getMessage());
            model.addAttribute("isEdit", false);
            return "patient-form";
        }
    }
    
    @GetMapping("/view/{id}")
    public String viewPatient(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        Optional<Patient> patient = patientService.getPatientById(id);
        if (patient.isPresent()) {
            model.addAttribute("patient", patient.get());
            return "patient-detail";
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Patient not found");
            return "redirect:/patients";
        }
    }
    
    @GetMapping("/edit/{id}")
    public String showEditPatientForm(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        // Check if user can modify this patient
        if (!patientService.canUserModifyPatient(id)) {
            redirectAttributes.addFlashAttribute("errorMessage", 
                "You don't have permission to edit this patient.");
            return "redirect:/patients";
        }
        
        Optional<Patient> patient = patientService.getPatientById(id);
        if (patient.isPresent()) {
            model.addAttribute("patient", patient.get());
            model.addAttribute("isEdit", true);
            return "patient-form";
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Patient not found");
            return "redirect:/patients";
        }
    }
    
    @PostMapping("/edit/{id}")
    public String updatePatient(@PathVariable Long id, 
                              @Valid @ModelAttribute("patient") Patient patient,
                              BindingResult result,
                              Model model,
                              RedirectAttributes redirectAttributes) {
        
        // Check if user can modify this patient
        if (!patientService.canUserModifyPatient(id)) {
            redirectAttributes.addFlashAttribute("errorMessage", 
                "You don't have permission to modify this patient.");
            return "redirect:/patients";
        }
        
        patient.setId(id);
        
        if (result.hasErrors()) {
            model.addAttribute("isEdit", true);
            return "patient-form";
        }
        
        // Check if email already exists for other patient
        if (patientService.isEmailExistsForOtherPatient(patient.getEmail(), id)) {
            result.rejectValue("email", "error.patient", "Email already exists");
            model.addAttribute("isEdit", true);
            return "patient-form";
        }
        
        // Check if phone already exists for other patient
        if (patientService.isPhoneExistsForOtherPatient(patient.getPhone(), id)) {
            result.rejectValue("phone", "error.patient", "Phone number already exists");
            model.addAttribute("isEdit", true);
            return "patient-form";
        }
        
        try {
            patientService.savePatient(patient);
            redirectAttributes.addFlashAttribute("successMessage", "Patient updated successfully!");
            return "redirect:/patients";
        } catch (Exception e) {
            model.addAttribute("errorMessage", "Error updating patient: " + e.getMessage());
            model.addAttribute("isEdit", true);
            return "patient-form";
        }
    }
    
    @GetMapping("/delete/{id}")
    public String deletePatient(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            // Check if user can modify this patient
            if (!patientService.canUserModifyPatient(id)) {
                redirectAttributes.addFlashAttribute("errorMessage", 
                    "You don't have permission to delete this patient.");
                return "redirect:/patients";
            }
            
            Optional<Patient> patient = patientService.getPatientById(id);
            if (patient.isPresent()) {
                patientService.deletePatient(id);
                redirectAttributes.addFlashAttribute("successMessage", "Patient deleted successfully!");
            } else {
                redirectAttributes.addFlashAttribute("errorMessage", "Patient not found");
            }
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error deleting patient: " + e.getMessage());
        }
        return "redirect:/patients";
    }
    
    // AJAX API endpoints
    @GetMapping("/api/all")
    @ResponseBody
    public List<Patient> getAllPatientsApi() {
        return patientService.getAllPatients();
    }
    
    @GetMapping("/api/search")
    @ResponseBody
    public List<Patient> searchPatientsApi(@RequestParam String term) {
        return patientService.searchPatients(term);
    }
    
    @GetMapping("/api/{id}")
    @ResponseBody
    public Optional<Patient> getPatientApi(@PathVariable Long id) {
        return patientService.getPatientById(id);
    }
    
    @GetMapping("/api/appointment-booking")
    @ResponseBody
    public List<Patient> getPatientsForAppointmentBookingApi() {
        return patientService.getPatientsForAppointmentBooking();
    }
}