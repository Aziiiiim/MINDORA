package dev.mindora.review;

import jakarta.validation.constraints.PositiveOrZero;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/**
 * @param newCardsPerDay how many cards (counted per direction) are introduced each day at most
 */
@Validated
@ConfigurationProperties("mindora.review")
record ReviewProperties(@DefaultValue("10") @PositiveOrZero int newCardsPerDay) {

}
