package dev.mindora.catalog;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Quick capture (ADR 0007): cards the learner adds in the app, into an inbox deck per domain created
 * on first use. They are reviewed like any card, and never touched by the content import.
 */
@Service
class CaptureService {

	private final LearningDomainService domainService;

	private final LearningDomainRepository domains;

	private final DeckRepository decks;

	private final CardRepository cards;

	private final Clock clock;

	CaptureService(LearningDomainService domainService, LearningDomainRepository domains, DeckRepository decks,
			CardRepository cards, Clock clock) {
		this.domainService = domainService;
		this.domains = domains;
		this.decks = decks;
		this.cards = cards;
		this.clock = clock;
	}

	@Transactional
	CapturedCard capture(String domainSlug, String front, String back, String note) {
		LearningDomain domain = domainService.getActiveDomain(domainSlug);
		Deck inbox = decks.findByDomainIdAndCapturedTrue(domain.getId())
			.orElseGet(() -> decks.save(Deck.inbox(domain.getId())));
		Card card = cards.save(Card.captured(inbox.getId(), cards.countByDeckId(inbox.getId()), front, back, note,
				Instant.now(clock)));
		return new CapturedCard(card, domain);
	}

	/** The latest captured cards, newest first, so that a typo can be fixed right after saving. */
	@Transactional(readOnly = true)
	List<CapturedCard> recent() {
		List<Card> found = cards.findTop50ByCapturedAtIsNotNullAndArchivedAtIsNullOrderByCapturedAtDesc();
		Map<UUID, Deck> decksById = decks.findAllById(found.stream().map(Card::getDeckId).distinct().toList())
			.stream()
			.collect(Collectors.toMap(Deck::getId, Function.identity()));
		Map<UUID, LearningDomain> domainsById = domains
			.findAllById(decksById.values().stream().map(Deck::getDomainId).distinct().toList())
			.stream()
			.collect(Collectors.toMap(LearningDomain::getId, Function.identity()));
		return found.stream()
			.map(card -> new CapturedCard(card, domainsById.get(decksById.get(card.getDeckId()).getDomainId())))
			.toList();
	}

	@Transactional
	CapturedCard edit(UUID id, String front, String back, String note) {
		Card card = findCaptured(id);
		card.edit(front, back, note);
		return new CapturedCard(card, domainOf(card));
	}

	/**
	 * Removes a captured card from review. It is archived, like content that leaves the files, so that
	 * its review history stays consistent. Idempotent.
	 */
	@Transactional
	void remove(UUID id) {
		cards.findById(id)
			.filter(card -> card.getCapturedAt() != null)
			.ifPresent(card -> card.archive(Instant.now(clock)));
	}

	private Card findCaptured(UUID id) {
		return cards.findById(id)
			.filter(card -> card.getCapturedAt() != null && !card.isArchived())
			.orElseThrow(() -> CatalogErrors.notFound("No captured card with id '%s'.".formatted(id)));
	}

	private LearningDomain domainOf(Card card) {
		Deck deck = decks.findById(card.getDeckId()).orElseThrow();
		return domains.findById(deck.getDomainId()).orElseThrow();
	}

	record CapturedCard(Card card, LearningDomain domain) {
	}

}
