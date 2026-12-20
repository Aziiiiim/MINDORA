package dev.mindora;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import dev.mindora.identity.TestSession;

/**
 * Runs integration tests against a real, disposable PostgreSQL, using the same image as compose.yaml.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

	@Bean
	@ServiceConnection
	PostgreSQLContainer postgresContainer() {
		return new PostgreSQLContainer(DockerImageName.parse("postgres:18"));
	}

	/** Signs every MockMvc request in, so that tests other than the session's can focus on their API. */
	@Bean
	MockMvcBuilderCustomizer signedIn() {
		return builder -> builder.defaultRequest(get("/").cookie(TestSession.cookie()));
	}

	/** Replaces the application's clock, so that tests can control time. */
	@Bean
	@Primary
	TestClock testClock() {
		return new TestClock();
	}

}
