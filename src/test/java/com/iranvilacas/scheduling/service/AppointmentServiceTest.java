package com.iranvilacas.scheduling.service;

import com.iranvilacas.scheduling.dto.AppointmentRequest;
import com.iranvilacas.scheduling.dto.AppointmentResponse;
import com.iranvilacas.scheduling.entity.Appointment;
import com.iranvilacas.scheduling.entity.Professional;
import com.iranvilacas.scheduling.entity.ServiceOffering;
import com.iranvilacas.scheduling.exception.BusinessRuleException;
import com.iranvilacas.scheduling.exception.ConflictException;
import com.iranvilacas.scheduling.repository.AppointmentRepository;
import com.iranvilacas.scheduling.repository.ProfessionalRepository;
import com.iranvilacas.scheduling.repository.ServiceOfferingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AppointmentServiceTest {

    @Mock
    private AppointmentRepository appointments;
    @Mock
    private ProfessionalRepository professionals;
    @Mock
    private ServiceOfferingRepository services;

    @InjectMocks
    private AppointmentService service;

    private Professional professional;
    private ServiceOffering offering;
    private final LocalDateTime start = LocalDateTime.now().plusDays(7)
            .withHour(10).withMinute(0).withSecond(0).withNano(0);

    @BeforeEach
    void setUp() {
        professional = new Professional("Ana Souza", "ana@example.com", null, "Cabeleireira", true);
        ReflectionTestUtils.setField(professional, "id", 1L);
        offering = new ServiceOffering("Corte", null, 60, new BigDecimal("80.00"), true);
        ReflectionTestUtils.setField(offering, "id", 2L);
    }

    private AppointmentRequest requestAt(LocalDateTime startAt) {
        return new AppointmentRequest(1L, 2L, "Cliente Teste", "cliente@example.com",
                null, startAt, null);
    }

    @Test
    void createComputesEndFromServiceDuration() {
        when(professionals.findById(1L)).thenReturn(Optional.of(professional));
        when(services.findById(2L)).thenReturn(Optional.of(offering));
        when(appointments.existsOverlapping(eq(1L), eq(start), eq(start.plusMinutes(60)), eq(-1L)))
                .thenReturn(false);
        when(appointments.save(any(Appointment.class))).thenAnswer(invocation -> {
            Appointment appointment = invocation.getArgument(0);
            ReflectionTestUtils.setField(appointment, "id", 10L);
            return appointment;
        });

        AppointmentResponse response = service.create(requestAt(start));

        assertThat(response.endAt()).isEqualTo(start.plusMinutes(60));
        assertThat(response.status().name()).isEqualTo("SCHEDULED");
        ArgumentCaptor<Appointment> captor = ArgumentCaptor.forClass(Appointment.class);
        verify(appointments).save(captor.capture());
        assertThat(captor.getValue().getEndAt()).isEqualTo(start.plusMinutes(60));
    }

    @Test
    void createWithOverlappingAppointmentThrowsConflict() {
        when(professionals.findById(1L)).thenReturn(Optional.of(professional));
        when(services.findById(2L)).thenReturn(Optional.of(offering));
        when(appointments.existsOverlapping(eq(1L), any(), any(), eq(-1L))).thenReturn(true);

        assertThatThrownBy(() -> service.create(requestAt(start)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("conflito de horário");
        verify(appointments, never()).save(any());
    }

    @Test
    void createInThePastThrowsBusinessRule() {
        when(professionals.findById(1L)).thenReturn(Optional.of(professional));
        when(services.findById(2L)).thenReturn(Optional.of(offering));

        assertThatThrownBy(() -> service.create(requestAt(LocalDateTime.now().minusDays(1))))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("passado");
        verify(appointments, never()).save(any());
    }

    @Test
    void createWithInactiveProfessionalThrowsBusinessRule() {
        Professional inactive = new Professional("Bia Lima", "bia@example.com", null, "Manicure", false);
        ReflectionTestUtils.setField(inactive, "id", 1L);
        when(professionals.findById(1L)).thenReturn(Optional.of(inactive));
        when(services.findById(2L)).thenReturn(Optional.of(offering));

        assertThatThrownBy(() -> service.create(requestAt(start)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("inativo");
        verify(appointments, never()).save(any());
    }
}
