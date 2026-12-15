package com.iranvilacas.scheduling.controller;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SchedulingApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private long createProfessional(String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/professionals")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Ana Souza","email":"%s","phone":"22999990000",
                                 "specialty":"Cabeleireira"}
                                """.formatted(email)))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.active").value(true))
                .andReturn();
        return ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.id")).longValue();
    }

    private long createService(int durationMinutes) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/services")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Corte de cabelo","description":"Corte e escova",
                                 "durationMinutes":%d,"price":80.00}
                                """.formatted(durationMinutes)))
                .andExpect(status().isCreated())
                .andReturn();
        return ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.id")).longValue();
    }

    private String appointmentJson(long professionalId, long serviceId, String startAt) {
        return """
                {"professionalId":%d,"serviceId":%d,"clientName":"Cliente Teste",
                 "clientEmail":"cliente@example.com","startAt":"%s"}
                """.formatted(professionalId, serviceId, startAt);
    }

    private long createAppointment(long professionalId, long serviceId, String startAt) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/appointments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(appointmentJson(professionalId, serviceId, startAt)))
                .andExpect(status().isCreated())
                .andReturn();
        return ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.id")).longValue();
    }

    @Test
    void healthIsUp() throws Exception {
        mockMvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void professionalCrudAndDuplicateEmailConflict() throws Exception {
        long id = createProfessional("ana@example.com");

        // mesmo e-mail (outra caixa) -> 409
        mockMvc.perform(post("/api/professionals")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Outra Ana","email":"ANA@example.com","specialty":"Manicure"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        mockMvc.perform(put("/api/professionals/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Ana Souza Silva","email":"ana@example.com",
                                 "specialty":"Colorista","active":true}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Ana Souza Silva"))
                .andExpect(jsonPath("$.specialty").value("Colorista"));

        mockMvc.perform(get("/api/professionals?activeOnly=true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(delete("/api/professionals/{id}", id))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/professionals/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    void serviceCrudAndValidation() throws Exception {
        long id = createService(45);

        mockMvc.perform(get("/api/services/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.durationMinutes").value(45));

        // duração abaixo do mínimo e preço zerado -> 400 com erro por campo
        mockMvc.perform(post("/api/services")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"X","durationMinutes":1,"price":0}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.durationMinutes").exists())
                .andExpect(jsonPath("$.fieldErrors.price").exists());

        mockMvc.perform(delete("/api/services/{id}", id))
                .andExpect(status().isNoContent());
    }

    @Test
    void overlappingAppointmentConflictsButBackToBackAndAfterCancelAreAllowed() throws Exception {
        long professionalId = createProfessional("ana@example.com");
        long serviceId = createService(60);

        // 10:00-11:00
        long firstId = createAppointment(professionalId, serviceId, "2030-01-10T10:00:00");
        mockMvc.perform(get("/api/appointments/{id}", firstId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.endAt").value("2030-01-10T11:00:00"))
                .andExpect(jsonPath("$.status").value("SCHEDULED"));

        // 10:30 sobrepõe -> 409
        mockMvc.perform(post("/api/appointments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(appointmentJson(professionalId, serviceId, "2030-01-10T10:30:00")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(
                        org.hamcrest.Matchers.containsString("conflito de horário")));

        // 11:00 encostado no fim do anterior -> ok
        createAppointment(professionalId, serviceId, "2030-01-10T11:00:00");

        // cancelar o primeiro libera 10:00
        mockMvc.perform(patch("/api/appointments/{id}/cancel", firstId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        createAppointment(professionalId, serviceId, "2030-01-10T10:00:00");

        mockMvc.perform(get("/api/appointments?professionalId={id}&status=SCHEDULED", professionalId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void updateKeepingSameSlotDoesNotConflictWithItself() throws Exception {
        long professionalId = createProfessional("ana@example.com");
        long serviceId = createService(60);
        long appointmentId = createAppointment(professionalId, serviceId, "2030-01-10T10:00:00");

        mockMvc.perform(put("/api/appointments/{id}", appointmentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(appointmentJson(professionalId, serviceId, "2030-01-10T10:00:00")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.startAt").value("2030-01-10T10:00:00"));

        // remarcar para cima de outro agendamento -> 409
        createAppointment(professionalId, serviceId, "2030-01-10T14:00:00");
        mockMvc.perform(put("/api/appointments/{id}", appointmentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(appointmentJson(professionalId, serviceId, "2030-01-10T14:30:00")))
                .andExpect(status().isConflict());
    }

    @Test
    void appointmentValidationPastInactiveAndNotFound() throws Exception {
        long professionalId = createProfessional("ana@example.com");
        long serviceId = createService(60);

        // payload inválido -> 400
        mockMvc.perform(post("/api/appointments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"professionalId":%d,"serviceId":%d,"clientName":"",
                                 "clientEmail":"nao-e-email","startAt":"2030-01-10T10:00:00"}
                                """.formatted(professionalId, serviceId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.clientEmail").exists());

        // passado -> 422
        mockMvc.perform(post("/api/appointments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(appointmentJson(professionalId, serviceId, "2020-01-10T10:00:00")))
                .andExpect(status().isUnprocessableEntity());

        // profissional inexistente -> 404
        mockMvc.perform(post("/api/appointments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(appointmentJson(999999L, serviceId, "2030-01-10T10:00:00")))
                .andExpect(status().isNotFound());

        // desativar o profissional bloqueia novos agendamentos -> 422
        mockMvc.perform(put("/api/professionals/{id}", professionalId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Ana Souza","email":"ana@example.com",
                                 "specialty":"Cabeleireira","active":false}
                                """))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/appointments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(appointmentJson(professionalId, serviceId, "2030-01-10T10:00:00")))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void deleteProfessionalOrServiceWithAppointmentsConflictsAndCompleteFlow() throws Exception {
        long professionalId = createProfessional("ana@example.com");
        long serviceId = createService(60);
        long appointmentId = createAppointment(professionalId, serviceId, "2030-01-10T10:00:00");

        mockMvc.perform(delete("/api/professionals/{id}", professionalId))
                .andExpect(status().isConflict());
        mockMvc.perform(delete("/api/services/{id}", serviceId))
                .andExpect(status().isConflict());

        mockMvc.perform(patch("/api/appointments/{id}/complete", appointmentId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        // concluído não pode ser cancelado nem alterado
        mockMvc.perform(patch("/api/appointments/{id}/cancel", appointmentId))
                .andExpect(status().isUnprocessableEntity());
        mockMvc.perform(put("/api/appointments/{id}", appointmentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(appointmentJson(professionalId, serviceId, "2030-01-10T12:00:00")))
                .andExpect(status().isUnprocessableEntity());

        mockMvc.perform(delete("/api/appointments/{id}", appointmentId))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/professionals/{id}", professionalId))
                .andExpect(status().isNoContent());
    }
}
