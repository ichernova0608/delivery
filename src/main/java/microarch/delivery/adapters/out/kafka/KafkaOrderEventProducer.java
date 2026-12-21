package microarch.delivery.adapters.out.kafka;

import com.google.protobuf.Message;
import microarch.delivery.core.domain.model.order.events.OrderAssignedDomainEvent;
import microarch.delivery.core.domain.model.order.events.OrderCompletedDomainEvent;
import microarch.delivery.core.ports.OrderEventProducer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import queues.order.events.OrderEventsProto.OrderAssignedIntegrationEvent;
import queues.order.events.OrderEventsProto.OrderCompletedIntegrationEvent;

import java.nio.charset.StandardCharsets;

@Component
public class KafkaOrderEventProducer implements OrderEventProducer {
    private final KafkaTemplate<String, byte[]> kafka;
    private final String topic;

    public KafkaOrderEventProducer(KafkaTemplate<String, byte[]> kafka,
            @Value("${app.kafka.order-events-topic}") String topic) {
        this.kafka = kafka;
        this.topic = topic;
    }

    @Override
    public void produce(OrderAssignedDomainEvent event) {
        var id = event.getOrderId().toString();
        send(id, OrderAssignedIntegrationEvent.newBuilder().setOrderId(id).build());
    }

    @Override
    public void produce(OrderCompletedDomainEvent event) {
        var id = event.getOrderId().toString();
        send(id, OrderCompletedIntegrationEvent.newBuilder().setOrderId(id).build());
    }

    private void send(String orderId, Message message) {
        var record = new ProducerRecord<>(topic, orderId, message.toByteArray());
        record.headers().add("eventType", message.getDescriptorForType().getName().getBytes(StandardCharsets.UTF_8));
        kafka.send(record).join();
    }
}
