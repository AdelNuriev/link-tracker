package backend.academy.linktracker.ai.consumer;

import backend.academy.linktracker.ai.configuration.KafkaProducerConfig;
import backend.academy.linktracker.ai.model.ProcessedLinkUpdate;
import backend.academy.linktracker.ai.model.RawLinkUpdate;
import backend.academy.linktracker.ai.processor.FilterProcessor;
import backend.academy.linktracker.ai.processor.SummarizationProcessor;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class LinkUpdateConsumer {

    private final FilterProcessor filterProcessor;
    private final SummarizationProcessor summarizationProcessor;
    private final KafkaTemplate<Long, ProcessedLinkUpdate> kafkaTemplate;
    private final KafkaProducerConfig kafkaProducerConfig;
    private final ObjectMapper objectMapper;

    @KafkaListener(
            topics = "${app.kafka.raw-topic:link.raw-updates}",
            containerFactory = "kafkaListenerContainerFactory"
    )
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
                log.atWarn()
                        .setMessage("Получено пустое сообщение")
                        .log();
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

            ProcessedLinkUpdate processedUpdate = ProcessedLinkUpdate.builder()
                    .id(update.getId())
                    .url(update.getUrl())
                    .description(processedDescription)
                    .tgChatIds(update.getTgChatIds())
                    .eventType(update.getEventType())
                    .createdAt(update.getCreatedAt())
                    .priority("MEDIUM")
                    .build();

            kafkaTemplate.send(kafkaProducerConfig.getProcessedTopic(), update.getId(), processedUpdate);

            log.atInfo()
                    .setMessage("Обработанное обновление отправлено в Kafka")
                    .addKeyValue("id", processedUpdate.getId())
                    .addKeyValue("topic", kafkaProducerConfig.getProcessedTopic())
                    .addKeyValue("originalLength", update.getDescription().length())
                    .addKeyValue("processedLength", processedDescription.length())
                    .log();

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
}
