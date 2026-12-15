package com.iranvilacas.scheduling.service;

import com.iranvilacas.scheduling.dto.AppointmentRequest;
import com.iranvilacas.scheduling.dto.AppointmentResponse;
import com.iranvilacas.scheduling.entity.Appointment;
import com.iranvilacas.scheduling.entity.AppointmentStatus;
import com.iranvilacas.scheduling.entity.Professional;
import com.iranvilacas.scheduling.entity.ServiceOffering;
import com.iranvilacas.scheduling.exception.BusinessRuleException;
import com.iranvilacas.scheduling.exception.ConflictException;
import com.iranvilacas.scheduling.exception.NotFoundException;
import com.iranvilacas.scheduling.repository.AppointmentRepository;
import com.iranvilacas.scheduling.repository.ProfessionalRepository;
import com.iranvilacas.scheduling.repository.ServiceOfferingRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class AppointmentService {

    private final AppointmentRepository appointments;
    private final ProfessionalRepository professionals;
    private final ServiceOfferingRepository services;

    public AppointmentService(AppointmentRepository appointments,
                              ProfessionalRepository professionals,
                              ServiceOfferingRepository services) {
        this.appointments = appointments;
        this.professionals = professionals;
        this.services = services;
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponse> list(Long professionalId, AppointmentStatus status,
                                          LocalDateTime from, LocalDateTime to) {
        Specification<Appointment> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (professionalId != null) {
                predicates.add(cb.equal(root.get("professional").get("id"), professionalId));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("startAt"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThan(root.get("startAt"), to));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return appointments.findAll(spec, Sort.by(Sort.Direction.ASC, "startAt")).stream()
                .map(AppointmentResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public AppointmentResponse get(Long id) {
        return AppointmentResponse.from(findOrThrow(id));
    }

    @Transactional
    public AppointmentResponse create(AppointmentRequest request) {
        Professional professional = findProfessional(request.professionalId());
        ServiceOffering service = findService(request.serviceId());
        LocalDateTime endAt = validateAndComputeEnd(request, professional, service, -1L);

        Appointment saved = appointments.save(new Appointment(
                professional, service, request.clientName().trim(),
                normalizeEmail(request.clientEmail()), trimOrNull(request.clientPhone()),
                request.startAt(), endAt, trimOrNull(request.notes())));
        return AppointmentResponse.from(saved);
    }

    @Transactional
    public AppointmentResponse update(Long id, AppointmentRequest request) {
        Appointment appointment = findOrThrow(id);
        if (appointment.getStatus() != AppointmentStatus.SCHEDULED) {
            throw new BusinessRuleException(
                    "agendamento " + appointment.getStatus() + " não pode ser alterado");
        }
        Professional professional = findProfessional(request.professionalId());
        ServiceOffering service = findService(request.serviceId());
        // excludeId = próprio id: manter o mesmo horário não é conflito consigo mesmo.
        LocalDateTime endAt = validateAndComputeEnd(request, professional, service, id);

        appointment.reschedule(professional, service, request.clientName().trim(),
                normalizeEmail(request.clientEmail()), trimOrNull(request.clientPhone()),
                request.startAt(), endAt, trimOrNull(request.notes()));
        return AppointmentResponse.from(appointment);
    }

    @Transactional
    public AppointmentResponse cancel(Long id) {
        Appointment appointment = findOrThrow(id);
        if (appointment.getStatus() == AppointmentStatus.COMPLETED) {
            throw new BusinessRuleException("agendamento concluído não pode ser cancelado");
        }
        // Cancelar de novo é idempotente. Cancelado libera o horário para novo agendamento.
        appointment.cancel();
        return AppointmentResponse.from(appointment);
    }

    @Transactional
    public AppointmentResponse complete(Long id) {
        Appointment appointment = findOrThrow(id);
        if (appointment.getStatus() == AppointmentStatus.CANCELLED) {
            throw new BusinessRuleException("agendamento cancelado não pode ser concluído");
        }
        appointment.complete();
        return AppointmentResponse.from(appointment);
    }

    @Transactional
    public void delete(Long id) {
        appointments.delete(findOrThrow(id));
    }

    /**
     * Regras de agendamento, nesta ordem: não agendar no passado, profissional
     * e serviço ativos, e nenhum outro agendamento (não cancelado) do mesmo
     * profissional sobreposto ao intervalo [startAt, endAt).
     */
    private LocalDateTime validateAndComputeEnd(AppointmentRequest request, Professional professional,
                                                ServiceOffering service, Long excludeId) {
        if (request.startAt().isBefore(LocalDateTime.now())) {
            throw new BusinessRuleException("não é possível agendar no passado");
        }
        if (!professional.isActive()) {
            throw new BusinessRuleException("profissional inativo não recebe agendamentos");
        }
        if (!service.isActive()) {
            throw new BusinessRuleException("serviço inativo não pode ser agendado");
        }
        LocalDateTime endAt = request.startAt().plusMinutes(service.getDurationMinutes());
        if (appointments.existsOverlapping(professional.getId(), request.startAt(), endAt, excludeId)) {
            throw new ConflictException(
                    "conflito de horário: o profissional já tem agendamento nesse intervalo ("
                            + request.startAt() + " a " + endAt + ")");
        }
        return endAt;
    }

    private Appointment findOrThrow(Long id) {
        return appointments.findById(id)
                .orElseThrow(() -> new NotFoundException("agendamento " + id + " não encontrado"));
    }

    private Professional findProfessional(Long id) {
        return professionals.findById(id)
                .orElseThrow(() -> new NotFoundException("profissional " + id + " não encontrado"));
    }

    private ServiceOffering findService(Long id) {
        return services.findById(id)
                .orElseThrow(() -> new NotFoundException("serviço " + id + " não encontrado"));
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String trimOrNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
