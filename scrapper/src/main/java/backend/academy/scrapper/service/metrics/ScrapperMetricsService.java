package backend.academy.scrapper.service.metrics;

import io.micrometer.core.instrument.*;
import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;

@Service
public class ScrapperMetricsService {
    private final MeterRegistry meterRegistry;
    private final Counter processedLinksCounter;
    private final Timer scrapeTimer;
    private final Counter httpNotificationsCounter;
    private final Counter kafkaNotificationsCounter;
    private final Timer notificationTimer;
    private final ConcurrentHashMap<String, AtomicLong> activeLinksMap;
    private final Counter dbOperationsCounter;
    private final Timer dbOperationTimer;
    private final Counter scrapeErrorsCounter;
    private final Counter httpNotificationErrorsCounter;
    private final Counter kafkaNotificationErrorsCounter;

    public ScrapperMetricsService(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
        this.activeLinksMap = new ConcurrentHashMap<>();

        this.processedLinksCounter = Counter.builder("scrapper.links.processed.total")
            .description("Total links processed by scrapper")
            .register(meterRegistry);

        this.scrapeTimer = Timer.builder("scrapper.scrape.time")
            .description("Time taken for scraping operations")
            .publishPercentiles(0.5, 0.95, 0.99)
            .register(meterRegistry);

        this.scrapeErrorsCounter = Counter.builder("scrapper.scrape.errors")
            .description("Scraping errors count")
            .register(meterRegistry);

        this.httpNotificationsCounter = Counter.builder("scrapper.notifications.http.total")
            .description("HTTP notifications count")
            .register(meterRegistry);

        this.kafkaNotificationsCounter = Counter.builder("scrapper.notifications.kafka.total")
            .description("Kafka notifications count")
            .register(meterRegistry);

        this.httpNotificationErrorsCounter = Counter.builder("scrapper.notifications.http.errors")
            .description("HTTP notification errors")
            .register(meterRegistry);

        this.kafkaNotificationErrorsCounter = Counter.builder("scrapper.notifications.kafka.errors")
            .description("Kafka notification errors")
            .register(meterRegistry);

        this.notificationTimer = Timer.builder("scrapper.notification.time")
            .description("Time taken for notification processing")
            .publishPercentiles(0.5, 0.95, 0.99)
            .register(meterRegistry);

        initLinkCounter("github");
        initLinkCounter("stackoverflow");
        initLinkCounter("other");

        this.dbOperationsCounter = Counter.builder("scrapper.db.operations.total")
            .description("Database operations count")
            .register(meterRegistry);

        this.dbOperationTimer = Timer.builder("scrapper.db.operation.time")
            .description("Time taken for database operations")
            .publishPercentiles(0.5, 0.95, 0.99)
            .register(meterRegistry);
    }

    private void initLinkCounter(String type) {
        activeLinksMap.put(type, new AtomicLong(0));
        Gauge.builder("scrapper.links.active", () -> activeLinksMap.get(type).get())
            .tag("type", type)
            .description("Number of active links by type")
            .register(meterRegistry);
    }

    public <T> T recordScrapeOperation(Supplier<T> operation, String type) {
        long start = System.currentTimeMillis();
        try {
            T result = operation.get();
            incrementProcessedLinks();
            return result;
        } catch (Exception e) {
            scrapeErrorsCounter.increment();
            throw e;
        } finally {
            recordScrapeTime(type, System.currentTimeMillis() - start);
        }
    }

    public void recordScrapeOperation(Runnable operation, String type) {
        long start = System.currentTimeMillis();
        try {
            operation.run();
            incrementProcessedLinks();
        } catch (Exception e) {
            scrapeErrorsCounter.increment();
            throw e;
        } finally {
            recordScrapeTime(type, System.currentTimeMillis() - start);
        }
    }

    public void incrementProcessedLinks() {
        processedLinksCounter.increment();
    }

    public void recordScrapeTime(String type, long durationMs) {
        scrapeTimer.record(durationMs, TimeUnit.MILLISECONDS);
        Timer.builder("scrapper.scrape.time.detailed")
            .tag("type", type)
            .publishPercentiles(0.5, 0.95, 0.99)
            .register(meterRegistry)
            .record(durationMs, TimeUnit.MILLISECONDS);
    }

    public void incrementHttpNotification(boolean success) {
        if (success) {
            httpNotificationsCounter.increment();
        } else {
            httpNotificationErrorsCounter.increment();
        }
    }

    public void incrementKafkaNotification(boolean success) {
        if (success) {
            kafkaNotificationsCounter.increment();
        } else {
            kafkaNotificationErrorsCounter.increment();
        }
    }

    public void recordNotificationTime(long durationMs) {
        notificationTimer.record(durationMs, TimeUnit.MILLISECONDS);
    }

    public void incrementActiveLink(String type) {
        activeLinksMap.getOrDefault(type, new AtomicLong(0)).incrementAndGet();
    }

    public void decrementActiveLink(String type) {
        activeLinksMap.getOrDefault(type, new AtomicLong(0)).decrementAndGet();
    }

    public <T> T recordDbOperation(Supplier<T> operation, String operationType) {
        long start = System.currentTimeMillis();
        try {
            T result = operation.get();
            incrementDbOperation(operationType);
            return result;
        } finally {
            recordDbOperationTime(System.currentTimeMillis() - start);
        }
    }

    public void recordDbOperation(Runnable operation, String operationType) {
        long start = System.currentTimeMillis();
        try {
            operation.run();
            incrementDbOperation(operationType);
        } finally {
            recordDbOperationTime(System.currentTimeMillis() - start);
        }
    }

    public void incrementDbOperation(String operationType) {
        dbOperationsCounter.increment();
        Counter.builder("scrapper.db.operations.by.type")
            .tag("operation", operationType)
            .register(meterRegistry)
            .increment();
    }

    public void recordDbOperationTime(long durationMs) {
        dbOperationTimer.record(durationMs, TimeUnit.MILLISECONDS);
    }
}
