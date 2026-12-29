package ru.gohasoft.wanderingtable.data.game.mapper

import java.time.Instant
import java.time.format.DateTimeParseException
import kotlinx.serialization.SerializationException

internal inline fun <reified E : Enum<E>> enumOrNull(name: String): E? =
    enumValues<E>().firstOrNull { it.name == name }

internal fun instantOrNull(value: String): Instant? =
    try {
        Instant.parse(value)
    } catch (malformed: DateTimeParseException) {
        null
    }

internal fun unmappable(what: String, id: String): Nothing =
    throw SerializationException("Unsupported $what from server: $id")
