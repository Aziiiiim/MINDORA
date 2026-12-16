package dev.mindora.review;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface CardStateRepository extends JpaRepository<CardState, UUID> {

	List<CardState> findByUserId(UUID userId);

	Optional<CardState> findByUserIdAndCardIdAndDirection(UUID userId, UUID cardId, Direction direction);

}
