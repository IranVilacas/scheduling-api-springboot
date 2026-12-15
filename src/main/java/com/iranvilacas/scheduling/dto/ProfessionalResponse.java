package com.iranvilacas.scheduling.dto;

import com.iranvilacas.scheduling.entity.Professional;

public record ProfessionalResponse(Long id, String name, String email, String phone,
                                   String specialty, boolean active) {

    public static ProfessionalResponse from(Professional professional) {
        return new ProfessionalResponse(
                professional.getId(),
                professional.getName(),
                professional.getEmail(),
                professional.getPhone(),
                professional.getSpecialty(),
                professional.isActive());
    }
}
