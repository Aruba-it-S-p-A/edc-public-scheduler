package edc.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.concurrent.ConcurrentTaskScheduler;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

@Configuration
public class VirtualThreadSchedulerConfig {

    @Bean(destroyMethod = "shutdown")
    public ScheduledExecutorService virtualThreadPool() {
        // Create a schedulable Virtual Threads pool
        return Executors.newScheduledThreadPool(1, Thread.ofVirtual().factory());
        // NOTE: ScheduledThreadPool creates a ScheduledExecutorService
    }

    @Bean
    public TaskScheduler taskScheduler(ScheduledExecutorService virtualThreadPool) {
        return new ConcurrentTaskScheduler(virtualThreadPool);
    }

}
