package com.iranvilacas.scheduling.service;

import com.iranvilacas.scheduling.dto.ProfessionalRequest;
import com.iranvilacas.scheduling.dto.ProfessionalResponse;
import com.iranvilacas.scheduling.entity.Professional;
import com.iranvilacas.scheduling.exception.ConflictException;
import com.iranvilacas.scheduling.exception.NotFoundException;
import com.iranvilacas.scheduling.repository.AppointmentRepository;
import com.iranvilacas.scheduling.repository.ProfessionalRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class ProfessionalService {

    private final ProfessionalRepository professionals;
    private final AppointmentRepository appointments;

    public ProfessionalService(ProfessionalRepository professionals, AppointmentRepository appointments) {
        this.professionals = professionals;
        this.appointments = appointments;
    }

    @Transactional(readOnly = true)
    public List<ProfessionalResponse> list(boolean activeOnly) {
        List<Professional> result = activeOnly
                ? professionals.findByActiveTrueOrderByNameAsc()
                : professionals.findAllByOrderByNameAsc();
        return result.stream().map(ProfessionalResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public ProfessionalResponse get(Long id) {
        return ProfessionalResponse.from(findOrThrow(id));
    }

    @Transactional
    public ProfessionalResponse create(ProfessionalRequest request) {
        String email = normalizeEmail(request.email());
        if (professionals.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("já existe profissional com o e-mail " + email);
        }
        Professional saved = professionals.save(new Professional(
                request.name().trim(), email, trimOrNull(request.phone()),
                request.specialty().trim(), request.activeOrDefault()));
        return ProfessionalResponse.from(saved);
    }

    @Transactional
    public ProfessionalResponse update(Long id, ProfessionalRequest request) {
        Professional professional = findOrThrow(id);
        String email = normalizeEmail(request.email());
        if (professionals.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new ConflictException("já existe profissional com o e-mail " + email);
        }
        professional.update(request.name().trim(), email, trimOrNull(request.phone()),
                request.specialty().trim(), request.activeOrDefault());
        return ProfessionalResponse.from(professional);
    }

    @Transactional
    public void delete(Long id) {
        Professional professional = findOrThrow(id);
        if (appointments.existsByProfessionalId(id)) {
            throw new ConflictException(
                    "profissional possui agendamentos e não pode ser excluído; desative-o (active=false)");
        }
        professionals.delete(professional);
    }

    private Professional findOrThrow(Long id) {
        return professionals.findById(id)
                .orElseThrow(() -> new NotFoundException("profissional " + id + " não encontrado"));
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String trimOrNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
