package com.iranvilacas.scheduling.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * O fim do agendamento não vem do cliente: é calculado a partir da duração
 * do serviço ({@code endAt = startAt + durationMinutes}).
 */
public record AppointmentRequest(
        @NotNull(message = "profissional é obrigatório")
        @Positive(message = "profissional inválido")
        Long professionalId,

        @NotNull(message = "serviço é obrigatório")
        @Positive(message = "serviço inválido")
        Long serviceId,

        @NotBlank(message = "nome do cliente é obrigatório")
        @Size(min = 2, max = 120, message = "nome do cliente deve ter entre 2 e 120 caracteres")
        String clientName,

        @NotBlank(message = "e-mail do cliente é obrigatório")
        @Email(message = "e-mail do cliente inválido")
        @Size(max = 160, message = "e-mail do cliente deve ter no máximo 160 caracteres")
        String clientEmail,

        @Size(max = 20, message = "telefone do cliente deve ter no máximo 20 caracteres")
        String clientPhone,

        @NotNull(message = "data/hora de início é obrigatória")
        LocalDateTime startAt,

        @Size(max = 500, message = "observações devem ter no máximo 500 caracteres")
        String notes
) {
}
