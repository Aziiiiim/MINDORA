package dev.mindora;

import java.time.Clock;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.Bean;

/**
 * Entry point. Each direct sub-package (e.g. {@code catalog}) is an application module whose
 * boundaries are verified by {@code ModularityTests}.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class MindoraApplication {

	public static void main(String[] args) {
		SpringApplication.run(MindoraApplication.class, args);
	}

	/** Injected instead of calling {@code Instant.now()} directly, so that time is controllable in tests. */
	@Bean
	Clock clock() {
		return Clock.systemUTC();
	}

}
