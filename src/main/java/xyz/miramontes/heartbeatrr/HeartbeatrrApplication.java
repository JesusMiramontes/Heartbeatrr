package xyz.miramontes.heartbeatrr;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Entry point for Heartbeatrr: scheduled HTTP health checks with Discord alerts. */
@SpringBootApplication
@EnableScheduling
public class HeartbeatrrApplication {

    public static void main(String[] args) {
        SpringApplication.run(HeartbeatrrApplication.class, args);
    }
}
