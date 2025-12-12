package edc.config;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.Scheduled;

@Slf4j
@Configuration
public class SchedulerCheck {

    @PostConstruct
    void logSchedulerThread() {
        // Log a run-time the current Thread type
        Thread t = Thread.currentThread();
        log.info("## App started on thread: {} (virtual: {}) ##", t, t.isVirtual());
    }

}
