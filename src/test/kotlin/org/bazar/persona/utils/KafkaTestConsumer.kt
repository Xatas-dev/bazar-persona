package org.bazar.persona.utils

import org.apache.kafka.clients.consumer.ConsumerConfig
import org.apache.kafka.clients.consumer.ConsumerRecord
import org.apache.kafka.clients.consumer.KafkaConsumer
import org.apache.kafka.common.serialization.StringDeserializer
import org.bazar.persona.config.SharedAppContext
import java.time.Duration
import java.util.UUID

/** Raw string consumer of [topic] in its own group, reading from the earliest offset. Accumulates everything it polled. */
class KafkaTestConsumer(topic: String) : AutoCloseable {

    private val consumer = KafkaConsumer(
        mapOf<String, Any>(
            ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG to SharedAppContext.kafka.bootstrapServers,
            ConsumerConfig.GROUP_ID_CONFIG to "test-${UUID.randomUUID()}",
            ConsumerConfig.AUTO_OFFSET_RESET_CONFIG to "earliest",
        ),
        StringDeserializer(),
        StringDeserializer()
    ).apply { subscribe(listOf(topic)) }

    private val received = mutableListOf<ConsumerRecord<String, String>>()

    fun poll(): List<ConsumerRecord<String, String>> {
        received += consumer.poll(Duration.ofMillis(500))
        return received.toList()
    }

    override fun close() = consumer.close()
}
