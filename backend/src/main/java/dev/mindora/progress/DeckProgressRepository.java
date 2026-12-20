package dev.mindora.progress;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface DeckProgressRepository extends JpaRepository<DeckProgress, UUID> {

	List<DeckProgress> findByUserIdAndDeckIdIn(UUID userId, Collection<UUID> deckIds);

	/**
	 * Marks a deck as done. Idempotent and safe under concurrent requests: the unique constraint
	 * absorbs duplicates, and the first completion date is kept.
	 * @return 1 if the deck was not done yet, 0 otherwise
	 */
	@Modifying
	@Query(nativeQuery = true, value = """
			insert into deck_progress (id, user_id, deck_id, completed_at)
			values (:id, :userId, :deckId, :completedAt)
			on conflict (user_id, deck_id) do nothing
			""")
	int markDone(UUID id, UUID userId, UUID deckId, Instant completedAt);

	@Modifying
	@Query("delete from DeckProgress p where p.userId = :userId and p.deckId = :deckId")
	void markNotDone(UUID userId, UUID deckId);

}
