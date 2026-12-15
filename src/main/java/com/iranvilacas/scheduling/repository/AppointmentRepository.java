package com.iranvilacas.scheduling.repository;

import com.iranvilacas.scheduling.entity.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

public interface AppointmentRepository
        extends JpaRepository<Appointment, Long>, JpaSpecificationExecutor<Appointment> {

    /**
     * Conflito = mesmo profissional, agendamento não cancelado e intervalos
     * que se sobrepõem: {@code novoInício < fimExistente AND novoFim > inícioExistente}.
     * Agendamentos encostados (um termina 11:00, outro começa 11:00) NÃO conflitam.
     * {@code excludeId} ignora o próprio agendamento ao atualizar (use -1 na criação).
     */
    @Query("""
            SELECT COUNT(a) > 0 FROM Appointment a
            WHERE a.professional.id = :professionalId
              AND a.status <> com.iranvilacas.scheduling.entity.AppointmentStatus.CANCELLED
              AND a.id <> :excludeId
              AND a.startAt < :endAt
              AND a.endAt > :startAt
            """)
    boolean existsOverlapping(@Param("professionalId") Long professionalId,
                              @Param("startAt") LocalDateTime startAt,
                              @Param("endAt") LocalDateTime endAt,
                              @Param("excludeId") Long excludeId);

    boolean existsByProfessionalId(Long professionalId);

    boolean existsByServiceId(Long serviceId);
}
