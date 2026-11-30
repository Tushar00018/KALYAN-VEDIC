package com.booking.booking_service.repository;

import com.booking.booking_service.model.HallDaySchedule;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface HallDayScheduleRepository extends JpaRepository<HallDaySchedule, String> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT h FROM HallDaySchedule h WHERE h.id = :id")
    Optional<HallDaySchedule> findByIdForUpdate(@Param("id") String id);
}
