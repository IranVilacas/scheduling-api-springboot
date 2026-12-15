package com.iranvilacas.scheduling.repository;

import com.iranvilacas.scheduling.entity.Professional;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProfessionalRepository extends JpaRepository<Professional, Long> {

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    List<Professional> findByActiveTrueOrderByNameAsc();

    List<Professional> findAllByOrderByNameAsc();
}
