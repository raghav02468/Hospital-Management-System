package com.hospital.service;

import com.hospital.entity.Appointment;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class TimeSlotService {
    
    @Autowired
    private AppointmentService appointmentService;
    
    // Generate all possible time slots for a date (9:00 AM to 9:00 PM, 30-min intervals)
    public List<LocalTime> getAllTimeSlots() {
        List<LocalTime> timeSlots = new ArrayList<>();
        LocalTime startTime = LocalTime.of(9, 0); // 9:00 AM
        LocalTime endTime = LocalTime.of(21, 0);  // 9:00 PM
        
        LocalTime currentTime = startTime;
        while (!currentTime.isAfter(endTime)) {
            timeSlots.add(currentTime);
            currentTime = currentTime.plusMinutes(30);
        }
        
        return timeSlots;
    }
    
    // Get available time slots for a specific doctor on a specific date
    public List<LocalTime> getAvailableTimeSlots(Long doctorId, LocalDate date) {
        List<LocalTime> allSlots = getAllTimeSlots();
        List<LocalTime> availableSlots = new ArrayList<>();
        
        // Get all appointments for this doctor on this date
        LocalDateTime startOfDay = date.atStartOfDay();
        LocalDateTime endOfDay = date.atTime(23, 59, 59);
        
        // Fixed: Use the method that exists in AppointmentService
        List<Appointment> appointments = appointmentService.getAppointmentsByDateRange(startOfDay, endOfDay);
        
        // Filter appointments for this specific doctor
        List<Appointment> doctorAppointments = new ArrayList<>();
        for (Appointment appointment : appointments) {
            if (appointment.getDoctor() != null && appointment.getDoctor().getId().equals(doctorId)) {
                doctorAppointments.add(appointment);
            }
        }
        
        for (LocalTime slot : allSlots) {
            boolean isAvailable = true;
            LocalDateTime slotDateTime = date.atTime(slot);
            
            // Check if this slot conflicts with any existing appointment
            for (Appointment appointment : doctorAppointments) {
                LocalDateTime appointmentTime = appointment.getAppointmentDate();
                
                // Check if appointment time falls within 30 minutes of this slot
                if (appointmentTime.isEqual(slotDateTime) ||
                    (appointmentTime.isAfter(slotDateTime.minusMinutes(29)) &&
                     appointmentTime.isBefore(slotDateTime.plusMinutes(30)))) {
                    isAvailable = false;
                    break;
                }
            }
            
            if (isAvailable) {
                availableSlots.add(slot);
            }
        }
        
        return availableSlots;
    }
    
    // Check if a specific time slot is available for a doctor on a date
    public boolean isTimeSlotAvailable(Long doctorId, LocalDateTime appointmentDateTime) {
        LocalDate date = appointmentDateTime.toLocalDate();
        LocalTime time = appointmentDateTime.toLocalTime();
        
        List<LocalTime> availableSlots = getAvailableTimeSlots(doctorId, date);
        
        // Check if the requested time matches any available slot
        return availableSlots.stream()
                .anyMatch(slot -> slot.equals(time));
    }
    
    // Get formatted time slots for display
    public List<String> getFormattedTimeSlots() {
        List<LocalTime> slots = getAllTimeSlots();
        List<String> formattedSlots = new ArrayList<>();
        
        for (LocalTime slot : slots) {
            formattedSlots.add(slot.toString());
        }
        
        return formattedSlots;
    }
    
    // Get available slots for a doctor on a date as formatted strings
    public List<String> getFormattedAvailableTimeSlots(Long doctorId, LocalDate date) {
        List<LocalTime> slots = getAvailableTimeSlots(doctorId, date);
        List<String> formattedSlots = new ArrayList<>();
        
        for (LocalTime slot : slots) {
            formattedSlots.add(slot.toString());
        }
        
        return formattedSlots;
    }
}