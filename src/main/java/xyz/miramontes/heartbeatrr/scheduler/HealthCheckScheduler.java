package xyz.miramontes.heartbeatrr.scheduler;

import java.io.IOException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import xyz.miramontes.heartbeatrr.service.HealthCheckService;
import xyz.miramontes.heartbeatrr.util.DisplayFormatter;

/**
 * Runs a health check of every configured service at a fixed delay, set in seconds by {@code
 * heartbeatrr.healthcheck.schedule.delay}.
 */
@Component
@Slf4j
public class HealthCheckScheduler {

    private final HealthCheckService healthCheckService;

    /** The configured delay as readable text, computed once for logging. */
    private final String nextHeartbeatText;

    public HealthCheckScheduler(
            HealthCheckService healthCheckService,
            @Value("${heartbeatrr.healthcheck.schedule.delay}") int scheduleDelaySeconds) {
        this.healthCheckService = healthCheckService;
        this.nextHeartbeatText = DisplayFormatter.humanizeSeconds(scheduleDelaySeconds);
        log.info("Health check scheduled every: {}", nextHeartbeatText);
    }

    /**
     * Checks all services, then waits for the configured delay before the next round.
     *
     * @throws IOException if the Discord alert cannot be sent
     */
    @Scheduled(fixedDelayString = "#{${heartbeatrr.healthcheck.schedule.delay} * 1000}")
    void checkAllServicesOnSchedule() throws IOException {
        log.debug("Starting health check job.");
        healthCheckService.checkAllServices();
        log.info("Health check completed. Next check in: {}", nextHeartbeatText);
    }
}
