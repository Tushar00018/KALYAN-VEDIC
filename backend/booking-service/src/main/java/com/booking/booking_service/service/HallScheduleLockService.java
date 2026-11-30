package com.booking.booking_service.service;

import com.booking.booking_service.model.HallDaySchedule;
import com.booking.booking_service.repository.HallDayScheduleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class HallScheduleLockService {

    private final HallDayScheduleRepository scheduleRepository;
    private final PlatformTransactionManager transactionManager;

    /**
     * Ensures a lock anchor row exists for (hallId, eventDate) in an isolated
     * REQUIRES_NEW transaction if absent, then acquires a PESSIMISTIC_WRITE row
     * lock inside the caller's active transaction.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void acquireLock(String hallId, LocalDate eventDate) {
        String key = HallDaySchedule.keyFor(hallId, eventDate);
        if (scheduleRepository.findByIdForUpdate(key).isPresent()) {
            return;
        }
        createScheduleRowIfAbsent(key, hallId, eventDate);
        scheduleRepository.findByIdForUpdate(key);
    }

    private void createScheduleRowIfAbsent(String key, String hallId, LocalDate eventDate) {
        TransactionTemplate requiresNew = new TransactionTemplate(transactionManager);
        requiresNew.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        try {
            requiresNew.executeWithoutResult(status -> {
                if (!scheduleRepository.existsById(key)) {
                    scheduleRepository.saveAndFlush(new HallDaySchedule(key, hallId, eventDate));
                }
            });
        } catch (DataIntegrityViolationException ignored) {
            // Another concurrent transaction inserted the anchor row simultaneously.
        }
    }
}
