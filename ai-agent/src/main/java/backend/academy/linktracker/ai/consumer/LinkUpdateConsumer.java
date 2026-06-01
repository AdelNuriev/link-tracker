package backend.academy.linktracker.ai.consumer;

import backend.academy.linktracker.ai.configuration.KafkaProducerConfig;
import backend.academy.linktracker.ai.model.ProcessedLinkUpdate;
import backend.academy.linktracker.ai.model.RawLinkUpdate;
import backend.academy.linktracker.ai.processor.FilterProcessor;
import backend.academy.linktracker.ai.processor.GroupingProcessor;
import backend.academy.linktracker.ai.processor.PrioritizationProcessor;
import backend.academy.linktracker.ai.processor.SummarizationProcessor;
import backend.academy.linktracker.ai.properties.AiAgentProperties.Priority;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@EnableScheduling
public class LinkUpdateConsumer {

    private final FilterProcessor filterProcessor;
    private final SummarizationProcessor summarizationProcessor;
    private final PrioritizationProcessor prioritizationProcessor;
    private final GroupingProcessor groupingProcessor;
    private final KafkaTemplate<Long, ProcessedLinkUpdate> kafkaTemplate;
    private final KafkaProducerConfig kafkaProducerConfig;
    private final ObjectMapper objectMapper;

    @KafkaListener(
            topics = "${app.kafka.raw-topic:link.raw-updates}",
            containerFactory = "kafkaListenerContainerFactory")
    public void consume(ConsumerRecord<Long, RawLinkUpdate> record, Acknowledgment acknowledgment) {
        RawLinkUpdate update = record.value();

        log.atInfo()
                .setMessage("Получено сообщение из Kafka")
                .addKeyValue("topic", record.topic())
                .addKeyValue("partition", record.partition())
                .addKeyValue("offset", record.offset())
                .addKeyValue("id", update != null ? update.getId() : "null")
                .log();

        try {
            if (update == null) {
                log.atWarn().setMessage("Получено пустое сообщение").log();
                acknowledgment.acknowledge();
                return;
            }

            if (!filterProcessor.shouldProcess(update)) {
                log.atDebug()
                        .setMessage("Обновление отфильтровано, не отправляется в processed топик")
                        .addKeyValue("id", update.getId())
                        .log();
                acknowledgment.acknowledge();
                return;
            }

            String processedDescription = summarizationProcessor.summarize(update.getDescription());
            update.setDescription(processedDescription);

            Priority priority = prioritizationProcessor.determinePriority(update.getDescription());
            groupingProcessor.addUpdate(update, priority);

            log.atDebug()
                    .setMessage("Обновление добавлено в группировщик")
                    .addKeyValue("id", update.getId())
                    .addKeyValue("priority", priority)
                    .addKeyValue("tgChatIds", update.getTgChatIds())
                    .log();

            List<ProcessedLinkUpdate> expiredGroups = groupingProcessor.flushExpiredGroups();
            for (ProcessedLinkUpdate processedUpdate : expiredGroups) {
                kafkaTemplate.send(kafkaProducerConfig.getProcessedTopic(), processedUpdate.getId(), processedUpdate);
                log.atInfo()
                        .setMessage("Сгруппированное обновление отправлено в Kafka")
                        .addKeyValue("id", processedUpdate.getId())
                        .addKeyValue("topic", kafkaProducerConfig.getProcessedTopic())
                        .addKeyValue("updatesCount", "multiple")
                        .addKeyValue("priority", processedUpdate.getPriority())
                        .log();
            }

            acknowledgment.acknowledge();

        } catch (Exception e) {
            log.atError()
                    .setMessage("Ошибка при обработке сообщения")
                    .addKeyValue("id", update != null ? update.getId() : "null")
                    .setCause(e)
                    .log();
            acknowledgment.acknowledge();
        }
    }

    @Scheduled(fixedDelayString = "${ai-agent.grouping.flush-interval-ms:5000}")
    public void flushPendingGroups() {
        List<ProcessedLinkUpdate> pendingGroups = groupingProcessor.flushAll();
        for (ProcessedLinkUpdate processedUpdate : pendingGroups) {
            kafkaTemplate.send(kafkaProducerConfig.getProcessedTopic(), processedUpdate.getId(), processedUpdate);
            log.atDebug()
                    .setMessage("Оставшиеся группы отправлены по расписанию")
                    .addKeyValue("id", processedUpdate.getId())
                    .addKeyValue("topic", kafkaProducerConfig.getProcessedTopic())
                    .log();
        }
    }
}
