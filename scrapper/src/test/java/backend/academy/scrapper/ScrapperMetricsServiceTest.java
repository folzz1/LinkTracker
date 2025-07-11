package backend.academy.scrapper;

import backend.academy.scrapper.service.metrics.ScrapperMetricsService;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.Assert.assertThrows;
import static org.junit.jupiter.api.Assertions.assertEquals;

public class ScrapperMetricsServiceTest {

    private MeterRegistry meterRegistry;
    private ScrapperMetricsService metricsService;

    @BeforeEach
    public void setUp() {
        meterRegistry = new SimpleMeterRegistry();
        metricsService = new ScrapperMetricsService(meterRegistry);
    }

    @Test
    public void testIncrementProcessedLinks() {
        metricsService.incrementProcessedLinks();
        assertEquals(1, meterRegistry.get("scrapper.links.processed.total").counter().count());
    }

    @Test
    public void testRecordScrapeOperation() {
        metricsService.recordScrapeOperation(() -> "result", "github");
        assertEquals(1, meterRegistry.get("scrapper.links.processed.total").counter().count());
    }

    @Test
    public void testIncrementHttpNotification() {
        metricsService.incrementHttpNotification(true);
        assertEquals(1, meterRegistry.get("scrapper.notifications.http.total").counter().count());

        metricsService.incrementHttpNotification(false);
        assertEquals(1, meterRegistry.get("scrapper.notifications.http.errors").counter().count());
    }

    @Test
    public void testIncrementKafkaNotification() {
        metricsService.incrementKafkaNotification(true);
        assertEquals(1, meterRegistry.get("scrapper.notifications.kafka.total").counter().count());

        metricsService.incrementKafkaNotification(false);
        assertEquals(1, meterRegistry.get("scrapper.notifications.kafka.errors").counter().count());
    }

    @Test
    public void testRecordNotificationTime() {
        metricsService.recordNotificationTime(100);
        assertEquals(1, meterRegistry.get("scrapper.notification.time").timer().count());
    }

    @Test
    public void testRecordScrapeError() {
        RuntimeException thrown = assertThrows(RuntimeException.class, () -> {
            metricsService.recordScrapeOperation(() -> {
                throw new RuntimeException("Error");
            }, "github");
        });

        assertEquals(1, meterRegistry.get("scrapper.scrape.errors").counter().count());
        assertEquals("Error", thrown.getMessage());
    }

    @Test
    public void testRecordDbOperation() {
        metricsService.recordDbOperation(() -> "result", "insert");
        assertEquals(1, meterRegistry.get("scrapper.db.operations.total").counter().count());
    }

    @Test
    public void testRecordDbOperationTime() {
        metricsService.recordDbOperation(() -> {}, "insert");
        assertEquals(1, meterRegistry.get("scrapper.db.operation.time").timer().count());
    }
}
