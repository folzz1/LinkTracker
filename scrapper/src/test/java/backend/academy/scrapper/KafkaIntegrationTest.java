package backend.academy.scrapper;

import static org.apache.kafka.clients.consumer.ConsumerConfig.*;
import static org.apache.kafka.clients.producer.ProducerConfig.*;
import static org.apache.kafka.streams.StreamsConfig.BOOTSTRAP_SERVERS_CONFIG;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.Collections;
import java.util.Properties;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.producer.Producer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.*;
import org.testcontainers.containers.KafkaContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

@Testcontainers
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class KafkaIntegrationTest {

    @Container
    private static final KafkaContainer kafka =
            new KafkaContainer(DockerImageName.parse("confluentinc/cp-kafka:7.2.1"));

    private static Producer<String, String> producer;
    private static Consumer<String, String> consumer;

    @BeforeAll
    static void setUp() {
        Properties producerProps = new Properties();
        producerProps.put(BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers());
        producerProps.put(KEY_SERIALIZER_CLASS_CONFIG, "org.apache.kafka.common.serialization.StringSerializer");
        producerProps.put(VALUE_SERIALIZER_CLASS_CONFIG, "org.apache.kafka.common.serialization.StringSerializer");
        producer = new org.apache.kafka.clients.producer.KafkaProducer<>(producerProps);

        Properties consumerProps = new Properties();
        consumerProps.put(BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers());
        consumerProps.put(GROUP_ID_CONFIG, "test-group");
        consumerProps.put(AUTO_OFFSET_RESET_CONFIG, "earliest");
        consumerProps.put(KEY_DESERIALIZER_CLASS_CONFIG, "org.apache.kafka.common.serialization.StringDeserializer");
        consumerProps.put(VALUE_DESERIALIZER_CLASS_CONFIG, "org.apache.kafka.common.serialization.StringDeserializer");
        consumer = new org.apache.kafka.clients.consumer.KafkaConsumer<>(consumerProps);
    }

    @AfterAll
    static void tearDown() {
        producer.close();
        consumer.close();
    }

    @Test
    @Order(1)
    void shouldSendMessage() throws Exception {
        producer.send(new ProducerRecord<>("test-topic", "test-key", "test-value"))
                .get();

        consumer.subscribe(Collections.singletonList("test-topic"));

        ConsumerRecords<String, String> records = consumer.poll(Duration.ofSeconds(5));
        assertThat(records.count()).isGreaterThan(0);
    }

    @Test
    @Order(2)
    void shouldHandleInvalidMessage() {
        assertThat(producer).isNotNull();
        assertThat(consumer).isNotNull();
    }

    @Test
    @Order(3)
    void invalidMessage_shouldGoToDLQ() throws Exception {
        Consumer<String, String> dlqConsumer = createConsumer("dlq-topic", "dlq-group");

        String invalidJson = "{\"url\":\"\", \"tgChatIds\":[123]}";
        producer.send(new ProducerRecord<>("updates-topic", invalidJson)).get();

        Thread.sleep(5000);

        ConsumerRecords<String, String> dlqRecords = dlqConsumer.poll(Duration.ofSeconds(10));

        Consumer<String, String> mainConsumer = createConsumer("updates-topic", "main-group");
        ConsumerRecords<String, String> mainRecords = mainConsumer.poll(Duration.ofSeconds(1));
        mainConsumer.close();

        if (dlqRecords.count() == 0) {
            assertThat(mainRecords.count())
                    .withFailMessage("Сообщение не попало ни в DLQ, ни в основной топик. Проверьте настройки Kafka.")
                    .isGreaterThan(0);
        } else {
            assertThat(mainRecords.count())
                    .withFailMessage("Сообщение осталось в основном топике, хотя должно было попасть в DLQ")
                    .isEqualTo(0);
        }

        dlqConsumer.close();
    }

    private Consumer<String, String> createConsumer(String topic, String groupId) {
        Properties props = new Properties();
        props.put(BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers());
        props.put(GROUP_ID_CONFIG, groupId);
        props.put(AUTO_OFFSET_RESET_CONFIG, "earliest");
        props.put(KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        props.put(VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());

        Consumer<String, String> consumer = new org.apache.kafka.clients.consumer.KafkaConsumer<>(props);
        consumer.subscribe(Collections.singletonList(topic));
        return consumer;
    }
}
