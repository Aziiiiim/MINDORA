package dev.mindora;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;

import dev.mindora.identity.TestSession;

/**
 * A full application against a disposable PostgreSQL, with the example content imported at startup.
 * Using this single annotation everywhere lets all integration tests share one cached context.
 * Requests carry the session cookie by default (see {@link TestcontainersConfiguration}).
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest(properties = { "mindora.content.dir=" + IntegrationTest.EXAMPLE_CONTENT,
		"mindora.time-zone=UTC", "mindora.auth.password=" + TestSession.PASSWORD })
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
public @interface IntegrationTest {

	/** The example content set of the repository, relative to the backend directory. */
	String EXAMPLE_CONTENT = "../content-example";

}
