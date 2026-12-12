package xyz.miramontes.heartbeatrr.service;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

class HealthCheckServiceTest {

    private static final String GOOGLE = "http://google.com";
    private static final String PLEX = "http://localhost:32400";

    private final RetryableHealthCheckService checker = mock(RetryableHealthCheckService.class);
    private final DiscordService discord = mock(DiscordService.class);
    private HealthCheckService service;

    @BeforeEach
    void setUp() {
        Map<String, String> services = new LinkedHashMap<>();
        services.put("Google", GOOGLE);
        services.put("Plex", PLEX);
        service = new HealthCheckService(services, checker, discord);
    }

    @Test
    void sendsNoAlertWhenEveryServiceIsUp() throws Exception {
        when(checker.checkEndpoint(anyString())).thenReturn(status(HttpStatus.OK));

        service.checkAllServices();

        verify(discord, never()).sendDiscordAlert(anyString());
    }

    @Test
    void alertsOnlyAboutServicesThatAreDown() throws Exception {
        when(checker.checkEndpoint(GOOGLE)).thenReturn(status(HttpStatus.OK));
        when(checker.checkEndpoint(PLEX)).thenReturn(status(HttpStatus.SERVICE_UNAVAILABLE));

        service.checkAllServices();

        verify(discord).sendDiscordAlert("The following services are down: Plex (" + PLEX + ")");
    }

    @Test
    void treatsClientErrorsAsReachable() throws Exception {
        when(checker.checkEndpoint(anyString())).thenReturn(status(HttpStatus.NOT_FOUND));

        service.checkAllServices();

        verify(discord, never()).sendDiscordAlert(anyString());
    }

    @Test
    void announcesTheMonitoredServicesOnStartup() throws Exception {
        service.sendInitialDiscordNotification();

        verify(discord)
                .sendDiscordAlert(
                        "These services will be monitored:\nGoogle("
                                + GOOGLE
                                + ")\nPlex("
                                + PLEX
                                + ")");
    }

    private static ResponseEntity<String> status(HttpStatus status) {
        return new ResponseEntity<>(status);
    }
}
