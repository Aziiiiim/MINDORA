package dev.mindora.review;

import java.time.ZoneId;

import jakarta.validation.constraints.PositiveOrZero;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/**
 * @param newCardsPerDay how many cards (counted per direction) are introduced each day at most
 * @param timeZone the learner's time zone, which decides when a day starts; the server's by default
 */
@Validated
@ConfigurationProperties("mindora.review")
record ReviewProperties(@DefaultValue("10") @PositiveOrZero int newCardsPerDay, ZoneId timeZone) {

	ZoneId zone() {
		return (timeZone != null) ? timeZone : ZoneId.systemDefault();
	}

}
