package dev.mindora.catalog;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Decks as other modules see them: identified by their domain and their id from the content files,
 * and only while they are still in the files. Throws a 404 error response for anything unknown or
 * archived.
 */
@Service
@Transactional(readOnly = true)
public class DeckCatalog {

	private final LearningDomainService domains;

	private final DeckRepository decks;

	DeckCatalog(LearningDomainService domains, DeckRepository decks) {
		this.domains = domains;
		this.decks = decks;
	}

	public DeckRef getDeck(String domainSlug, String deckId) {
		LearningDomain domain = domains.getActiveDomain(domainSlug);
		Deck deck = decks.findByDomainIdAndExternalIdAndArchivedAtIsNull(domain.getId(), deckId)
			.orElseThrow(() -> CatalogErrors
				.notFound("No deck '%s' in domain '%s'.".formatted(deckId, domain.getSlug())));
		return DeckRef.of(deck, domain);
	}

	public List<DeckRef> getDecks(String domainSlug) {
		LearningDomain domain = domains.getActiveDomain(domainSlug);
		return decks.findByDomainIdAndArchivedAtIsNullOrderByTitleAsc(domain.getId())
			.stream()
			.map(deck -> DeckRef.of(deck, domain))
			.toList();
	}

	/**
	 * A deck, without its cards.
	 * @param id its database id, for references from other modules
	 * @param externalId its id from the content files
	 */
	public record DeckRef(UUID id, String externalId, String title, String domainName) {

		private static DeckRef of(Deck deck, LearningDomain domain) {
			return new DeckRef(deck.getId(), deck.getExternalId(), deck.getTitle(), domain.getName());
		}

	}

}
