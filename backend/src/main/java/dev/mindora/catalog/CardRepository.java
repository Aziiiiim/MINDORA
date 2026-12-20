package dev.mindora.catalog;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface CardRepository extends JpaRepository<Card, UUID> {

	List<Card> findByDeckId(UUID deckId);

	/** The most recently captured cards still in use, newest first. */
	List<Card> findTop50ByCapturedAtIsNotNullAndArchivedAtIsNullOrderByCapturedAtDesc();

	int countByDeckId(UUID deckId);

	List<Card> findByDeckIdInAndArchivedAtIsNullOrderByPositionAsc(Collection<UUID> deckIds);

	@Query("""
			select c.deckId as deckId, count(c) as cardCount
			from Card c
			where c.deckId in :deckIds and c.archivedAt is null
			group by c.deckId
			""")
	List<DeckCardCount> countActiveCardsByDeck(Collection<UUID> deckIds);

	interface DeckCardCount {

		UUID getDeckId();

		long getCardCount();

	}

}
