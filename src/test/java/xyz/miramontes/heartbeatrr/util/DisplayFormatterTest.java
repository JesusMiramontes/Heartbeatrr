package xyz.miramontes.heartbeatrr.util;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class DisplayFormatterTest {

    @ParameterizedTest
    @CsvSource({
        "1, 1 second",
        "45, 45 seconds",
        "60, 1 minute",
        "120, 2 minutes",
        "1800, 30 minutes",
        "3600, 1 hour",
        "86400, 1 day",
        "90061, 1 day 1 hour 1 minute 1 second",
        "180122, 2 days 2 hours 2 minutes 2 seconds"
    })
    void humanizeSecondsUsesTheLargestUnitsAndPlurals(int seconds, String expected) {
        assertThat(DisplayFormatter.humanizeSeconds(seconds).strip()).isEqualTo(expected);
    }

    @Test
    void humanizeSecondsReturnsEmptyTextForZero() {
        assertThat(DisplayFormatter.humanizeSeconds(0)).isEmpty();
    }

    @Test
    void listServicesPutsOneServicePerLine() {
        Map<String, String> services = new LinkedHashMap<>();
        services.put("Google", "http://google.com");
        services.put("Plex", "http://localhost:32400");

        assertThat(DisplayFormatter.listServices(services))
                .isEqualTo("Google(http://google.com)\nPlex(http://localhost:32400)");
    }
}
