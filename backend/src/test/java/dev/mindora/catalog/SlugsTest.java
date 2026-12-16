package dev.mindora.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SlugsTest {

	@ParameterizedTest(name = "\"{0}\" → \"{1}\"")
	@CsvSource(delimiter = '|', textBlock = """
			Bahasa Indonesia            | bahasa-indonesia
			Islam & Qur’an              | islam-quran
			Islam & Qur'an              | islam-quran
			Finance & Trading           | finance-trading
			Économie générale           | economie-generale
			  Java   JVM  internals     | java-jvm-internals
			C++ / Systems               | c-systems
			Level 2                     | level-2
			""")
	void derivesReadableSlugs(String name, String expectedSlug) {
		assertThat(Slugs.from(name)).isEqualTo(expectedSlug);
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			القرآن
			!!!
			""")
	void returnsEmptySlugWhenNameHasNoLatinLettersOrDigits(String name) {
		assertThat(Slugs.from(name)).isEmpty();
	}

}
