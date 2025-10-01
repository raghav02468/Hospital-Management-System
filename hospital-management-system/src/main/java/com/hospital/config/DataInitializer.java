package com.hospital.config;

import com.hospital.entity.User;
import com.hospital.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {
    
    @Autowired
    private UserService userService;
    
    @Override
    public void run(String... args) throws Exception {
        // Create default admin user if not exists
        if (!userService.existsByUsername("admin")) {
            User admin = new User();
            admin.setUsername("admin");
            admin.setPassword("admin123"); // Will be encoded by UserService
            admin.setEmail("admin@hospital.com");
            admin.setFullName("System Administrator");
            admin.setRole(User.Role.ADMIN);
            admin.setEnabled(true);
            
            userService.saveUser(admin);
            System.out.println("Default admin user created:");
            System.out.println("Username: admin");
            System.out.println("Password: admin123");
        }
        
        // Create default doctor user if not exists
        if (!userService.existsByUsername("doctor")) {
            User doctor = new User();
            doctor.setUsername("doctor");
            doctor.setPassword("doctor123");
            doctor.setEmail("doctor@hospital.com");
            doctor.setFullName("Dr. Default Doctor");
            doctor.setRole(User.Role.DOCTOR);
            doctor.setEnabled(true);
            
            userService.saveUser(doctor);
            System.out.println("Default doctor user created:");
            System.out.println("Username: doctor");
            System.out.println("Password: doctor123");
        }
        
        // Create default patient user if not exists
        if (!userService.existsByUsername("patient")) {
            User patient = new User();
            patient.setUsername("patient");
            patient.setPassword("patient123");
            patient.setEmail("patient@hospital.com");
            patient.setFullName("John Patient");
            patient.setRole(User.Role.PATIENT);
            patient.setEnabled(true);
            
            userService.saveUser(patient);
            System.out.println("Default patient user created:");
            System.out.println("Username: patient");
            System.out.println("Password: patient123");
        }
    }
}