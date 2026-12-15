package com.iranvilacas.scheduling.dto;

import com.iranvilacas.scheduling.entity.Appointment;
import com.iranvilacas.scheduling.entity.AppointmentStatus;

import java.time.LocalDateTime;

public record AppointmentResponse(
        Long id,
        Long professionalId,
        String professionalName,
        Long serviceId,
        String serviceName,
        String clientName,
        String clientEmail,
        String clientPhone,
        LocalDateTime startAt,
        LocalDateTime endAt,
        AppointmentStatus status,
        String notes,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static AppointmentResponse from(Appointment appointment) {
        return new AppointmentResponse(
                appointment.getId(),
                appointment.getProfessional().getId(),
                appointment.getProfessional().getName(),
                appointment.getService().getId(),
                appointment.getService().getName(),
                appointment.getClientName(),
                appointment.getClientEmail(),
                appointment.getClientPhone(),
                appointment.getStartAt(),
                appointment.getEndAt(),
                appointment.getStatus(),
                appointment.getNotes(),
                appointment.getCreatedAt(),
                appointment.getUpdatedAt());
    }
}
