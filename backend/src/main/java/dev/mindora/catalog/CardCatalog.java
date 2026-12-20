package dev.mindora.catalog;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import dev.mindora.catalog.content.ReviewDirections;

/**
 * Cards as other modules see them: only those still in the content files, in active decks and
 * domains.
 */
@Service
@Transactional(readOnly = true)
public class CardCatalog {

	private final LearningDomainRepository domains;

	private final LearningPathRepository paths;

	private final PathModuleRepository modules;

	private final PathItemRepository items;

	private final DeckRepository decks;

	private final CardRepository cards;

	CardCatalog(LearningDomainRepository domains, LearningPathRepository paths, PathModuleRepository modules,
			PathItemRepository items, DeckRepository decks, CardRepository cards) {
		this.domains = domains;
		this.paths = paths;
		this.modules = modules;
		this.items = items;
		this.decks = decks;
		this.cards = cards;
	}

	/**
	 * Every reviewable card, in the order new cards should be introduced: domain by domain, decks in
	 * the order of the learning paths (then the decks no path mentions), cards in their deck's order.
	 * <p>
	 * Loads the whole catalog of cards: fine for one person's decks (thousands of cards), to revisit
	 * if it ever grows much larger.
	 */
	public List<ReviewableCard> reviewableCards() {
		List<ReviewableCard> result = new ArrayList<>();
		for (LearningDomain domain : domains.findAllByArchivedAtIsNullOrderByNameAsc()) {
			Map<UUID, Deck> activeDecks = decks.findByDomainIdAndArchivedAtIsNullOrderByTitleAsc(domain.getId())
				.stream()
				.collect(Collectors.toMap(Deck::getId, Function.identity(), (a, b) -> a, LinkedHashMap::new));
			List<UUID> deckOrder = deckOrder(domain, activeDecks.keySet());
			Map<UUID, List<Card>> cardsByDeck = cards.findByDeckIdInAndArchivedAtIsNullOrderByPositionAsc(deckOrder)
				.stream()
				.collect(Collectors.groupingBy(Card::getDeckId));
			for (UUID deckId : deckOrder) {
				Deck deck = activeDecks.get(deckId);
				for (Card card : cardsByDeck.getOrDefault(deckId, List.of())) {
					result.add(new ReviewableCard(card.getId(), card.getFront(), card.getBack(), card.getNote(),
							deck.getDirections() == ReviewDirections.BOTH, domain.getSlug(), domain.getName(),
							deck.getExternalId(), deck.getTitle(), card.getCapturedAt() != null));
				}
			}
		}
		return result;
	}

	/** A reviewable card, if this id names one. */
	public Optional<ReviewableCard> findReviewable(UUID cardId) {
		return reviewableCards().stream().filter(card -> card.id().equals(cardId)).findFirst();
	}

	/** Decks in the order the domain's learning paths list them, followed by the decks they don't list. */
	private List<UUID> deckOrder(LearningDomain domain, Set<UUID> activeDeckIds) {
		Set<UUID> order = new LinkedHashSet<>();
		for (LearningPath path : paths.findByDomainIdAndArchivedAtIsNullOrderByTitleAsc(domain.getId())) {
			List<UUID> moduleIds = modules.findByPathIdOrderByPositionAsc(path.getId())
				.stream()
				.map(PathModule::getId)
				.toList();
			// Items come sorted by position within each module; restore the order of the modules.
			Map<UUID, List<PathItem>> itemsByModule = items.findByModuleIdInOrderByPositionAsc(moduleIds)
				.stream()
				.collect(Collectors.groupingBy(PathItem::getModuleId));
			for (UUID moduleId : moduleIds) {
				for (PathItem item : itemsByModule.getOrDefault(moduleId, List.of())) {
					if (item.getDeckId() != null && activeDeckIds.contains(item.getDeckId())) {
						order.add(item.getDeckId());
					}
				}
			}
		}
		order.addAll(activeDeckIds);
		return List.copyOf(order);
	}

	/**
	 * A card that can be reviewed.
	 * @param reversible whether the card is also reviewed from back to front
	 * @param note an optional hint shown with the answer
	 * @param deckId the deck's id from the content files ({@code inbox} for captured cards)
	 * @param captured whether the learner added it in the app (ADR 0007), rather than the content files
	 */
	public record ReviewableCard(UUID id, String front, String back, String note, boolean reversible,
			String domainSlug, String domainName, String deckId, String deckTitle, boolean captured) {
	}

}
