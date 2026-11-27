package com.coworking.booking.scheduling;

import com.coworking.booking.repository.BookingRepository;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class BookingAuditScheduler {

    private final BookingRepository bookingRepository;

    public BookingAuditScheduler(BookingRepository bookingRepository) {
        this.bookingRepository = bookingRepository;
    }

    @Scheduled(fixedDelayString = "${booking.scheduling.audit-delay:PT30S}")
    @SchedulerLock(
            name = "bookingAudit",
            lockAtMostFor = "${booking.scheduling.audit-lock-at-most-for:PT1M}",
            lockAtLeastFor = "${booking.scheduling.audit-lock-at-least-for:PT10S}"
    )
    public void logBookingCount() {
        long bookingCount = bookingRepository.count();
        String instance = System.getenv().getOrDefault("HOSTNAME", "local");
        log.info("ShedLock booking audit ran on instance={} with bookingCount={}", instance, bookingCount);
    }
}
