package dev.mindora.catalog;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Derives URL-friendly identifiers from human-readable names, e.g. "Islam & Qur’an" → "islam-quran".
 */
final class Slugs {

	private Slugs() {
	}

	/**
	 * Returns a lowercase, ASCII, hyphen-separated slug. The result is empty when the name contains no
	 * Latin letters or digits (e.g. a name written only in Arabic script).
	 */
	static String from(String name) {
		String withoutAccents = Normalizer.normalize(name, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
		return withoutAccents
			.toLowerCase(Locale.ROOT)
			.replaceAll("['’]", "")
			.replaceAll("[^a-z0-9]+", "-")
			.replaceAll("(^-+)|(-+$)", "");
	}

}
