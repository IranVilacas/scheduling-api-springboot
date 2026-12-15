package com.iranvilacas.scheduling.service;

import com.iranvilacas.scheduling.dto.ServiceRequest;
import com.iranvilacas.scheduling.dto.ServiceResponse;
import com.iranvilacas.scheduling.entity.ServiceOffering;
import com.iranvilacas.scheduling.exception.ConflictException;
import com.iranvilacas.scheduling.exception.NotFoundException;
import com.iranvilacas.scheduling.repository.AppointmentRepository;
import com.iranvilacas.scheduling.repository.ServiceOfferingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ServiceOfferingService {

    private final ServiceOfferingRepository services;
    private final AppointmentRepository appointments;

    public ServiceOfferingService(ServiceOfferingRepository services, AppointmentRepository appointments) {
        this.services = services;
        this.appointments = appointments;
    }

    @Transactional(readOnly = true)
    public List<ServiceResponse> list(boolean activeOnly) {
        List<ServiceOffering> result = activeOnly
                ? services.findByActiveTrueOrderByNameAsc()
                : services.findAllByOrderByNameAsc();
        return result.stream().map(ServiceResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public ServiceResponse get(Long id) {
        return ServiceResponse.from(findOrThrow(id));
    }

    @Transactional
    public ServiceResponse create(ServiceRequest request) {
        ServiceOffering saved = services.save(new ServiceOffering(
                request.name().trim(), trimOrNull(request.description()),
                request.durationMinutes(), request.price(), request.activeOrDefault()));
        return ServiceResponse.from(saved);
    }

    @Transactional
    public ServiceResponse update(Long id, ServiceRequest request) {
        ServiceOffering service = findOrThrow(id);
        service.update(request.name().trim(), trimOrNull(request.description()),
                request.durationMinutes(), request.price(), request.activeOrDefault());
        return ServiceResponse.from(service);
    }

    @Transactional
    public void delete(Long id) {
        ServiceOffering service = findOrThrow(id);
        if (appointments.existsByServiceId(id)) {
            throw new ConflictException(
                    "serviço possui agendamentos e não pode ser excluído; desative-o (active=false)");
        }
        services.delete(service);
    }

    private ServiceOffering findOrThrow(Long id) {
        return services.findById(id)
                .orElseThrow(() -> new NotFoundException("serviço " + id + " não encontrado"));
    }

    private String trimOrNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
