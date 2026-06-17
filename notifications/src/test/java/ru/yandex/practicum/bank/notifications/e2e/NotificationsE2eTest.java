package ru.yandex.practicum.bank.notifications.e2e;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.ContainerTestUtils;
import ru.yandex.practicum.bank.notifications.config.PostgresTestConfig;
import ru.yandex.practicum.bank.notifications.domain.CashOperationType;
import ru.yandex.practicum.bank.notifications.integration.kafka.model.CashNotificationKafkaEvent;
import ru.yandex.practicum.bank.notifications.integration.kafka.model.ProfileNotificationKafkaEvent;
import ru.yandex.practicum.bank.notifications.integration.kafka.model.TransferNotificationKafkaEvent;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ExtendWith(OutputCaptureExtension.class)
@Import(PostgresTestConfig.class)
@EmbeddedKafka(
    partitions = 1,
    topics = {"notifications.cash", "notifications.profile", "notifications.transfer"}
)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class NotificationsE2eTest {
    private static final Duration TIMEOUT = Duration.ofSeconds(3);

    @Autowired private NamedParameterJdbcTemplate jdbc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private KafkaTemplate<String, String> kafkaTemplate;
    @Autowired private KafkaListenerEndpointRegistry kafkaListenerEndpointRegistry;

    @BeforeAll
    void beforeAll() {
        kafkaListenerEndpointRegistry.getListenerContainers()
            .forEach(container -> ContainerTestUtils.waitForAssignment(container, 1));
    }

    @BeforeEach
    void beforeEach() {
        jdbc.getJdbcTemplate().execute("TRUNCATE TABLE processed_notifications");
    }

    @Test
    void cashNotificationIsProcessedOnlyOncePerOperationId(CapturedOutput output) throws Exception {
        String firstOperationId = UUID.randomUUID().toString();
        String secondOperationId = UUID.randomUUID().toString();

        sendEvent("notifications.cash", firstOperationId,
            new CashNotificationKafkaEvent(firstOperationId, "alice", CashOperationType.DEPOSIT, 100));
        assertEventuallyProcessedAndLogged(output,
            "Notification for user alice: deposited 100 rubles.",
            1,
            firstOperationId);

        sendEvent("notifications.cash", firstOperationId,
            new CashNotificationKafkaEvent(firstOperationId, "alice", CashOperationType.DEPOSIT, 100));
        assertEventuallyProcessedAndLogged(output,
            "Notification for user alice: deposited 100 rubles.",
            1,
            firstOperationId);

        sendEvent("notifications.cash", secondOperationId,
            new CashNotificationKafkaEvent(secondOperationId, "alice", CashOperationType.DEPOSIT, 100));
        assertEventuallyProcessedAndLogged(output,
            "Notification for user alice: deposited 100 rubles.",
            2,
            firstOperationId,
            secondOperationId);
    }

    @Test
    void profileNotificationIsProcessedOnlyOncePerOperationId(CapturedOutput output) throws Exception {
        String firstOperationId = UUID.randomUUID().toString();
        String secondOperationId = UUID.randomUUID().toString();

        sendEvent("notifications.profile", firstOperationId,
            new ProfileNotificationKafkaEvent(firstOperationId, "alice"));
        assertEventuallyProcessedAndLogged(output,
            "Notification for user alice: profile details were updated.",
            1,
            firstOperationId);

        sendEvent("notifications.profile", firstOperationId,
            new ProfileNotificationKafkaEvent(firstOperationId, "alice"));
        assertEventuallyProcessedAndLogged(output,
            "Notification for user alice: profile details were updated.",
            1,
            firstOperationId);

        sendEvent("notifications.profile", secondOperationId,
            new ProfileNotificationKafkaEvent(secondOperationId, "alice"));
        assertEventuallyProcessedAndLogged(output,
            "Notification for user alice: profile details were updated.",
            2,
            firstOperationId,
            secondOperationId);
    }

    @Test
    void transferNotificationIsProcessedOnlyOncePerOperationId(CapturedOutput output) throws Exception {
        String firstOperationId = UUID.randomUUID().toString();
        String secondOperationId = UUID.randomUUID().toString();

        sendEvent("notifications.transfer", firstOperationId,
            new TransferNotificationKafkaEvent(firstOperationId, "alice", "bob", 250));
        assertEventuallyProcessedAndLogged(output,
            "Notification for user alice: transferred 250 rubles to user bob.",
            1,
            firstOperationId);

        sendEvent("notifications.transfer", firstOperationId,
            new TransferNotificationKafkaEvent(firstOperationId, "alice", "bob", 250));
        assertEventuallyProcessedAndLogged(output,
            "Notification for user alice: transferred 250 rubles to user bob.",
            1,
            firstOperationId);

        sendEvent("notifications.transfer", secondOperationId,
            new TransferNotificationKafkaEvent(secondOperationId, "alice", "bob", 250));
        assertEventuallyProcessedAndLogged(output,
            "Notification for user alice: transferred 250 rubles to user bob.",
            2,
            firstOperationId,
            secondOperationId);
    }

    private void sendEvent(String topic, String key, Object event) throws Exception {
        kafkaTemplate.send(topic, key, objectMapper.writeValueAsString(event)).get();
    }

    private void assertEventuallyProcessedAndLogged(
        CapturedOutput output,
        String logMessage,
        int expectedLogCount,
        String... operationIds
    ) {
        Awaitility.await()
            .atMost(TIMEOUT)
            .pollInterval(Duration.ofMillis(100))
            .untilAsserted(() -> {
                List<String> recordedOperationIds = jdbc.queryForList(
                    "select operation_id from processed_notifications",
                    Map.of(),
                    String.class
                );

                assertThat(recordedOperationIds).containsExactlyInAnyOrder(operationIds);
                assertThat(countLogMessageOccurrences(output.getOut(), logMessage)).isEqualTo(expectedLogCount);
            });
    }

    private int countLogMessageOccurrences(String output, String logMessage) {
        return output.split(Pattern.quote(logMessage), -1).length - 1;
    }
}
