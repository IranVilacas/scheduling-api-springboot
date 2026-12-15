package com.iranvilacas.scheduling.dto;

import com.iranvilacas.scheduling.entity.ServiceOffering;

import java.math.BigDecimal;

public record ServiceResponse(Long id, String name, String description, int durationMinutes,
                              BigDecimal price, boolean active) {

    public static ServiceResponse from(ServiceOffering service) {
        return new ServiceResponse(
                service.getId(),
                service.getName(),
                service.getDescription(),
                service.getDurationMinutes(),
                service.getPrice(),
                service.isActive());
    }
}
