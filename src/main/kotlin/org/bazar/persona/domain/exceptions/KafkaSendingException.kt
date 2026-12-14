package org.bazar.persona.domain.exceptions

class KafkaSendingException(
    val topic: String,
    payload: String,
    cause: Throwable? = null
) : DomainException("Couldn't produce message to kafka topic: $topic a record: $payload", cause)
