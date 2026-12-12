package xyz.miramontes.heartbeatrr;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import xyz.miramontes.heartbeatrr.service.DiscordService;

// No services configured, so the scheduled check never calls the real network
@SpringBootTest(properties = "heartbeatrr.services.urls={:}")
class HeartbeatrrApplicationTests {

    @MockBean private DiscordService discordService;

    @Test
    void contextLoads() {}
}
