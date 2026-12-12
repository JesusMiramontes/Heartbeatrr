package xyz.miramontes.heartbeatrr.service;

import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import xyz.miramontes.heartbeatrr.util.DisplayFormatter;

/**
 * Checks every configured service and sends a single Discord alert listing the ones that are down.
 * A service counts as down when it is still unreachable after all retries.
 */
@Service
@Slf4j
public class HealthCheckService {

    private final Map<String, String> serviceUrls;
    private final RetryableHealthCheckService retryableHealthCheckService;
    private final DiscordService discordService;

    /**
     * @param serviceUrls the services to monitor, as a map of name to URL
     * @param retryableHealthCheckService checks a single endpoint with retries
     * @param discordService sends the alerts
     */
    public HealthCheckService(
            @Value("#{${heartbeatrr.services.urls}}") Map<String, String> serviceUrls,
            RetryableHealthCheckService retryableHealthCheckService,
            DiscordService discordService) {
        this.serviceUrls = serviceUrls;
        this.retryableHealthCheckService = retryableHealthCheckService;
        this.discordService = discordService;
    }

    /** Posts the list of monitored services to Discord when the application starts. */
    @PostConstruct
    void sendInitialDiscordNotification() throws IOException {
        discordService.sendDiscordAlert(
                "These services will be monitored:\n" + DisplayFormatter.listServices(serviceUrls));
    }

    /**
     * Checks the health of all registered services. If any service is down, it will notify via
     * Discord.
     *
     * @throws IOException if the Discord alert cannot be sent
     */
    public void checkAllServices() throws IOException {
        List<String> downServices = new ArrayList<>();

        serviceUrls.forEach(
                (serviceName, serviceUrl) -> {
                    log.debug("Checking service: {} at URL: {}", serviceName, serviceUrl);

                    ResponseEntity<String> response =
                            retryableHealthCheckService.checkEndpoint(serviceUrl);

                    log.debug("Response for {}: {}", serviceName, response.getBody());

                    if (response.getStatusCode() == HttpStatus.SERVICE_UNAVAILABLE) {
                        downServices.add(serviceName + " (" + serviceUrl + ")");
                    }
                });

        if (!downServices.isEmpty()) {
            sendAlertForDownServices(downServices);
        } else {
            log.info("All services are alive");
        }
    }

    /**
     * Sends a Discord notification with a list of down services.
     *
     * @param downServices List of services that are down.
     * @throws IOException if the Discord notification fails.
     */
    private void sendAlertForDownServices(List<String> downServices) throws IOException {
        String alertMessage = "The following services are down: " + String.join(", ", downServices);
        discordService.sendDiscordAlert(alertMessage);
        log.info("Alert sent for down services: {}", downServices);
    }
}
