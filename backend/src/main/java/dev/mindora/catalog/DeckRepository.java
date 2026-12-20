package dev.mindora.catalog;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface DeckRepository extends JpaRepository<Deck, UUID> {

	/** The decks from the content files, archived ones included; not the inbox of captured cards. */
	List<Deck> findByDomainIdAndCapturedFalse(UUID domainId);

	Optional<Deck> findByDomainIdAndCapturedTrue(UUID domainId);

	List<Deck> findByDomainIdAndArchivedAtIsNullOrderByTitleAsc(UUID domainId);

	Optional<Deck> findByDomainIdAndExternalIdAndArchivedAtIsNull(UUID domainId, String externalId);

}
