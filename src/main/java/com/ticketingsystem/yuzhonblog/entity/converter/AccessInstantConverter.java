package com.ticketingsystem.yuzhonblog.entity.converter;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.time.Instant;

/** Numeric UTC milliseconds avoid JDBC/session timezone differences in access records. */
@Converter
public class AccessInstantConverter implements AttributeConverter<Instant, Long> {
    @Override public Long convertToDatabaseColumn(Instant value) { return value == null ? null : value.toEpochMilli(); }
    @Override public Instant convertToEntityAttribute(Long value) { return value == null ? null : Instant.ofEpochMilli(value); }
}
