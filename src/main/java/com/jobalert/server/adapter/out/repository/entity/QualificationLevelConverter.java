package com.jobalert.server.adapter.out.repository.entity;

import com.jobalert.server.domain.model.QualificationLevel;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** Stores TENTH as 10TH and TWELFTH as 12TH, because Java names cannot start with a digit. */
@Converter
public class QualificationLevelConverter implements AttributeConverter<QualificationLevel, String> {

	@Override
	public String convertToDatabaseColumn(QualificationLevel level) {
		return switch (level) {
			case null -> null;
			case TENTH -> "10TH";
			case TWELFTH -> "12TH";
			default -> level.name();
		};
	}

	@Override
	public QualificationLevel convertToEntityAttribute(String value) {
		return switch (value) {
			case null -> null;
			case "10TH" -> QualificationLevel.TENTH;
			case "12TH" -> QualificationLevel.TWELFTH;
			default -> QualificationLevel.valueOf(value);
		};
	}
}
