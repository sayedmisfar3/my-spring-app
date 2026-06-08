package com.clinic.service;
 
import com.clinic.model.Appointment;
import com.clinic.repository.AppointmentRepository;
import org.springframework.stereotype.Service;
import com.clinic.service.EMRService;
import com.clinic.exception.AppointmentValidationException;
import com.clinic.repository.ProviderRepository;
import com.clinic.model.Provider;
 
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
 
@Service
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final EMRService emrService;
    private final ProviderRepository providerRepository;

    public AppointmentService(AppointmentRepository appointmentRepository, EMRService emrService, ProviderRepository providerRepository) {
        this.appointmentRepository = appointmentRepository;
        this.emrService = emrService;
        this.providerRepository = providerRepository;
    }
 
    public Appointment bookAppointment(Appointment appointment) {
        if (appointment.getAppointmentDateTime() == null) {
            throw new AppointmentValidationException("Appointment date/time is required");
        }
        if (appointment.getAppointmentDateTime().isBefore(java.time.LocalDateTime.now().withSecond(0).withNano(0))) {
            throw new AppointmentValidationException("Appointment must be today or in the future");
        }
        // Conflict check
        if (appointment.getProviderId() != null && appointment.getDurationMinutes() != null) {
            if (hasProviderConflict(appointment.getProviderId(), appointment.getAppointmentDateTime(), appointment.getDurationMinutes(), null)) {
                throw new AppointmentValidationException("Provider already has an appointment during this time slot.");
            }
        }
        appointment.setStatus(Appointment.Status.SCHEDULED);
        if (appointment.getVisitType() == null || appointment.getVisitType().isBlank()) {
            appointment.setVisitType("CONSULTATION");
        }
        return appointmentRepository.save(appointment);
    }
 
    public Appointment rescheduleAppointment(Long id, Appointment updated) {
        if (updated.getAppointmentDateTime() == null) {
            throw new AppointmentValidationException("Appointment date/time is required");
        }
        if (updated.getAppointmentDateTime().isBefore(java.time.LocalDateTime.now().withSecond(0).withNano(0))) {
            throw new AppointmentValidationException("Appointment must be today or in the future");
        }
        Optional<Appointment> existing = appointmentRepository.findById(id);
        if (existing.isPresent()) {
            Appointment appt = existing.get();
            // Conflict check (exclude current appointment)
            if (updated.getProviderId() != null && updated.getDurationMinutes() != null) {
                if (hasProviderConflict(updated.getProviderId(), updated.getAppointmentDateTime(), updated.getDurationMinutes(), id)) {
                    throw new AppointmentValidationException("Provider already has an appointment during this time slot.");
                }
            }
            appt.setAppointmentDateTime(updated.getAppointmentDateTime());
            appt.setDurationMinutes(updated.getDurationMinutes());
            appt.setStatus(Appointment.Status.SCHEDULED);
            // Also update provider and visit type if changed
            if (updated.getProviderId() != null) {
                appt.setProviderId(updated.getProviderId());
            }
            if (updated.getVisitType() != null && !updated.getVisitType().isBlank()) {
                appt.setVisitType(updated.getVisitType());
            }
            return appointmentRepository.save(appt);
        }
        return null;
    }
      /**
       * Checks if the provider has a conflicting appointment in the given time slot.
       * If excludeAppointmentId is not null, that appointment is ignored (for reschedule).
       */
      private boolean hasProviderConflict(Long providerId, LocalDateTime start, Integer durationMinutes, Long excludeAppointmentId) {
          if (providerId == null || start == null || durationMinutes == null) return false;
          LocalDateTime end = start.plusMinutes(durationMinutes);
          List<Appointment> overlaps = appointmentRepository.findByProviderAndDateRange(providerId, start.minusMinutes(durationMinutes), end);
          for (Appointment a : overlaps) {
              if (excludeAppointmentId != null && a.getAppointmentId().equals(excludeAppointmentId)) continue;
              if (a.getStatus() == Appointment.Status.CANCELLED) continue;
              LocalDateTime aStart = a.getAppointmentDateTime();
              LocalDateTime aEnd = aStart.plusMinutes(a.getDurationMinutes() != null ? a.getDurationMinutes() : 0);
              // Overlap if: start < aEnd && end > aStart
              if (start.isBefore(aEnd) && end.isAfter(aStart)) {
                  return true;
              }
          }
          return false;
      }
 
    public void cancelAppointment(Long id) {
        appointmentRepository.findById(id).ifPresent(appt -> {
            appt.setStatus(Appointment.Status.CANCELLED);
            appointmentRepository.save(appt);
        });
    }
 
    public List<Appointment> getProviderSchedule(Long providerId) {
        return appointmentRepository.findByProviderId(providerId);
    }

    public List<Appointment> getPatientSchedule(Long patientId) {
        return appointmentRepository.findByPatientId(patientId); 
    }

    // ========================================================================
    // CHRONOLOGICAL & PROVIDER FILTERS FOR ADMIN/RECEPTIONIST DESK
    // ========================================================================

    /**
     * ALIGNED ALIAS METHOD: Maps cleanly to the call inside AppointmentController
     */
    public List<Appointment> getTodayAppointments() {
        return getTodaysAppointments();
    }

    public List<Appointment> getTodaysAppointments() {
        LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
        LocalDateTime endOfDay = LocalDate.now().atTime(LocalTime.MAX);
        return appointmentRepository.findAppointmentsForToday(startOfDay, endOfDay);
    }

    public List<Appointment> getPastAppointments() {
        LocalDateTime startOfToday = LocalDate.now().atStartOfDay();
        return appointmentRepository.findPastAppointments(startOfToday);
    }

    public List<Appointment> getFutureAppointments() {
        LocalDateTime endOfToday = LocalDate.now().atTime(LocalTime.MAX);
        return appointmentRepository.findFutureAppointments(endOfToday);
    }

    /**
     * Search appointments by patientId only. If query is empty, return today's appointments.
     */
    public List<Appointment> searchAppointments(String query, String scope) {
        if (query == null || query.trim().isEmpty()) {
            // No search, return by scope
            if ("future".equalsIgnoreCase(scope)) {
                return getFutureAppointments();
            } else if ("past".equalsIgnoreCase(scope)) {
                return getPastAppointments();
            } else {
                return getTodaysAppointments();
            }
        }
        try {
            Long patientId = Long.parseLong(query.trim());
            if ("future".equalsIgnoreCase(scope)) {
                return appointmentRepository.findFutureAppointmentsByPatientId(patientId, LocalDate.now().atTime(LocalTime.MAX));
            } else if ("past".equalsIgnoreCase(scope)) {
                return appointmentRepository.findPastAppointmentsByPatientId(patientId, LocalDate.now().atStartOfDay());
            } else {
                // today
                return appointmentRepository.findAppointmentsForTodayByPatientId(patientId, LocalDate.now().atStartOfDay(), LocalDate.now().atTime(LocalTime.MAX));
            }
        } catch (NumberFormatException e) {
            // Invalid patientId, return empty
            return java.util.Collections.emptyList();
        }
    }
    
    public Appointment getAppointmentById(Long appointmentId) {
        return appointmentRepository.findById(appointmentId).orElse(null);
    }
    
    public List<Appointment> getTodayScheduledAppointments(String searchQuery) {
        LocalDate today = LocalDate.now();
        Appointment.Status status = Appointment.Status.SCHEDULED; 

        if (searchQuery != null && !searchQuery.trim().isEmpty()) {
            return appointmentRepository.findTodayScheduledWithSearch(today, status, searchQuery.trim());
        }
        
        return appointmentRepository.findByAppointmentDateAndStatus(today, status);
    }
    
    public List<Appointment> getAppointmentsByProviderId(Long providerId) {
        return appointmentRepository.findByProviderId(providerId); 
    }
    
    public void updateAppointmentStatus(Long appointmentId, String newStatus) {
        Appointment appointment = getAppointmentById(appointmentId);
        if (appointment != null) {
            appointment.setStatus(Appointment.Status.valueOf(newStatus.toUpperCase()));
            appointmentRepository.save(appointment); 
        }
    }

    public List<com.clinic.dto.AppointmentDashboardDto> getProviderDeskDashboardData(Long providerId, java.time.LocalDateTime start, java.time.LocalDateTime end) {
        return appointmentRepository.findProviderDeskDashboardData(providerId, start, end);
    }
    
    // Expose encounter lookup for admin/desk view
    public com.clinic.model.Encounter getEncounterById(Long encounterId) {
        return emrService.getEncounterById(encounterId);
    }

    /**
     * Returns providers who are available (not busy) for the given slot.
     * Optionally excludes a specific appointment (for reschedule).
     */
    public List<Provider> getAvailableProviders(LocalDateTime start, int duration, Long excludeAppointmentId) {
        LocalDateTime end = start.plusMinutes(duration);
        List<Long> busyProviderIds;
        if (excludeAppointmentId != null) {
            busyProviderIds = appointmentRepository.findBusyProviderIdsExcludingAppointment(start, end, excludeAppointmentId);
        } else {
            busyProviderIds = appointmentRepository.findBusyProviderIds(start, end);
        }
        return providerRepository.findAll().stream()
                .filter(p -> !busyProviderIds.contains(p.getProviderId()))
                .collect(java.util.stream.Collectors.toList());
    }

    // Overload for old calls (booking)
    public List<Provider> getAvailableProviders(LocalDateTime start, int duration) {
        return getAvailableProviders(start, duration, null);
    }
}
