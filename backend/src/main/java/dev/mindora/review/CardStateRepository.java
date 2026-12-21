package dev.mindora.review;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

interface CardStateRepository extends Repository<CardState, UUID> {

	List<CardState> findByUserId(UUID userId);

	/** Creates or replaces a card's status. Safe under concurrent requests: the last one wins. */
	@Modifying
	@Query(nativeQuery = true, value = """
			insert into card_state (id, user_id, card_id, status, updated_at)
			values (:id, :userId, :cardId, :status, :updatedAt)
			on conflict (user_id, card_id) do update set status = excluded.status, updated_at = excluded.updated_at
			""")
	void save(UUID id, UUID userId, UUID cardId, String status, Instant updatedAt);

}
