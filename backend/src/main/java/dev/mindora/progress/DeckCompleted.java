package dev.mindora.progress;

import java.time.Instant;
import java.util.UUID;

/** Published when a deck is marked as done, once: marking it again publishes nothing. */
public record DeckCompleted(UUID userId, UUID deckId, Instant completedAt) {
}
