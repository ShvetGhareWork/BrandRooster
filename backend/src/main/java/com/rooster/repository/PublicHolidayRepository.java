package com.rooster.repository;

import com.rooster.domain.PublicHoliday;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PublicHolidayRepository extends JpaRepository<PublicHoliday, Long> {
    List<PublicHoliday> findAllByOrderByDateAsc();
}
