package com.library.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Reads the "library.*" values from application.properties into one object,
 * so business rules are configurable instead of hard-coded.
 */
@ConfigurationProperties(prefix = "library")
public record LibraryProperties(int maxBooksPerMember, int loanPeriodDays, long finePerDay) {
}
