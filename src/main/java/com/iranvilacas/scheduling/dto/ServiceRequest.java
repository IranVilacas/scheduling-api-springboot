package com.iranvilacas.scheduling.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ServiceRequest(
        @NotBlank(message = "nome é obrigatório")
        @Size(min = 2, max = 120, message = "nome deve ter entre 2 e 120 caracteres")
        String name,

        @Size(max = 500, message = "descrição deve ter no máximo 500 caracteres")
        String description,

        @NotNull(message = "duração é obrigatória")
        @Min(value = 5, message = "duração mínima é de 5 minutos")
        @Max(value = 480, message = "duração máxima é de 480 minutos (8 horas)")
        Integer durationMinutes,

        @NotNull(message = "preço é obrigatório")
        @DecimalMin(value = "0.01", message = "preço deve ser maior que zero")
        @Digits(integer = 8, fraction = 2, message = "preço deve ter no máximo 2 casas decimais")
        BigDecimal price,

        Boolean active
) {
    public boolean activeOrDefault() {
        return active == null || active;
    }
}
