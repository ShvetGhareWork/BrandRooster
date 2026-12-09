package com.rooster.repository;

import com.rooster.domain.ProcessEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ProcessRepository extends JpaRepository<ProcessEntity, Long> {
    List<ProcessEntity> findByBrandIdOrderByIdAsc(Long brandId);
    List<ProcessEntity> findAllByOrderByIdAsc();
}
