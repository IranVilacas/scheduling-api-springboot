package com.iranvilacas.scheduling.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ProfessionalRequest(
        @NotBlank(message = "nome é obrigatório")
        @Size(min = 2, max = 120, message = "nome deve ter entre 2 e 120 caracteres")
        String name,

        @NotBlank(message = "e-mail é obrigatório")
        @Email(message = "e-mail inválido")
        @Size(max = 160, message = "e-mail deve ter no máximo 160 caracteres")
        String email,

        @Size(max = 20, message = "telefone deve ter no máximo 20 caracteres")
        String phone,

        @NotBlank(message = "especialidade é obrigatória")
        @Size(max = 120, message = "especialidade deve ter no máximo 120 caracteres")
        String specialty,

        Boolean active
) {
    public boolean activeOrDefault() {
        return active == null || active;
    }
}
