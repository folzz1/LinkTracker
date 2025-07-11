package backend.academy.bot.service.metrics;

import io.micrometer.core.instrument.*;
import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;

@Service
public class BotMetricsService {
    private final MeterRegistry meterRegistry;
    private final Counter userMessagesCounter;
    private final Counter httpNotificationsCounter;
    private final Counter kafkaNotificationsCounter;
    private final Timer notificationTimer;
    private final Timer processingTimer;
    private final ConcurrentHashMap<String, AtomicLong> linkCounters;
    private final Counter dbOperationsCounter;
    private final Timer dbOperationTimer;
    private final Counter processingErrorsCounter;
    private final Counter httpNotificationErrorsCounter;
    private final Counter kafkaNotificationErrorsCounter;

    public BotMetricsService(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
        this.linkCounters = new ConcurrentHashMap<>();

        this.userMessagesCounter = Counter.builder("bot.messages.total")
            .description("Total user messages processed")
            .register(meterRegistry);

        this.processingErrorsCounter = Counter.builder("bot.processing.errors")
            .description("Message processing errors count")
            .register(meterRegistry);

        this.processingTimer = Timer.builder("bot.processing.time")
            .description("Time taken to process updates")
            .publishPercentiles(0.5, 0.95, 0.99)
            .register(meterRegistry);

        this.httpNotificationsCounter = Counter.builder("bot.notifications.http.total")
            .description("HTTP notifications count")
            .register(meterRegistry);

        this.kafkaNotificationsCounter = Counter.builder("bot.notifications.kafka.total")
            .description("Kafka notifications count")
            .register(meterRegistry);

        this.httpNotificationErrorsCounter = Counter.builder("bot.notifications.http.errors")
            .description("HTTP notification errors")
            .register(meterRegistry);

        this.kafkaNotificationErrorsCounter = Counter.builder("bot.notifications.kafka.errors")
            .description("Kafka notification errors")
            .register(meterRegistry);

        this.notificationTimer = Timer.builder("bot.notification.time")
            .description("Time taken for notification processing")
            .publishPercentiles(0.5, 0.95, 0.99)
            .register(meterRegistry);

        initLinkCounter("github");
        initLinkCounter("stackoverflow");

        this.dbOperationsCounter = Counter.builder("bot.db.operations.total")
            .description("Database operations count")
            .register(meterRegistry);

        this.dbOperationTimer = Timer.builder("bot.db.operation.time")
            .description("Time taken for database operations")
            .publishPercentiles(0.5, 0.95, 0.99)
            .register(meterRegistry);
    }

    private void initLinkCounter(String type) {
        linkCounters.put(type, new AtomicLong(0));
        Gauge.builder("bot.links.active", () -> linkCounters.get(type).get())
            .tag("type", type)
            .description("Number of active links by type")
            .register(meterRegistry);
    }

    public void processUserMessage(Runnable messageProcessor) {
        long start = System.currentTimeMillis();
        try {
            messageProcessor.run();
            incrementUserMessages();
        } catch (Exception e) {
            incrementProcessingError();
            throw e;
        } finally {
            recordProcessingTime(System.currentTimeMillis() - start);
        }
    }

    public void incrementUserMessages() {
        userMessagesCounter.increment();
    }

    public void incrementProcessingError() {
        processingErrorsCounter.increment();
    }

    public void incrementHttpNotification(boolean success) {
        httpNotificationsCounter.increment();
        if (!success) {
            httpNotificationErrorsCounter.increment();
        }
    }

    public void incrementKafkaNotification(boolean success) {
        kafkaNotificationsCounter.increment();
        if (!success) {
            kafkaNotificationErrorsCounter.increment();
        }
    }

    public void recordNotificationTime(long durationMs) {
        notificationTimer.record(durationMs, TimeUnit.MILLISECONDS);
    }

    public void recordProcessingTime(long durationMs) {
        processingTimer.record(durationMs, TimeUnit.MILLISECONDS);
    }

    public void incrementActiveLink(String type) {
        linkCounters.getOrDefault(type, new AtomicLong(0)).incrementAndGet();
    }

    public void decrementActiveLink(String type) {
        linkCounters.getOrDefault(type, new AtomicLong(0)).decrementAndGet();
    }

    public void incrementDbOperation(String operationType) {
        dbOperationsCounter.increment();
        Counter.builder("bot.db.operations.by.type")
            .tag("operation", operationType)
            .register(meterRegistry)
            .increment();
    }

    public void recordDbOperationTime(long durationMs) {
        dbOperationTimer.record(durationMs, TimeUnit.MILLISECONDS);
    }

    public <T> T recordDbOperation(Supplier<T> operation, String operationType) {
        long startTime = System.currentTimeMillis();
        try {
            T result = operation.get();
            incrementDbOperation(operationType);
            return result;
        } finally {
            recordDbOperationTime(System.currentTimeMillis() - startTime);
        }
    }

    public void recordDbOperation(Runnable operation, String operationType) {
        long startTime = System.currentTimeMillis();
        try {
            operation.run();
            incrementDbOperation(operationType);
        } finally {
            recordDbOperationTime(System.currentTimeMillis() - startTime);
        }
    }
}
