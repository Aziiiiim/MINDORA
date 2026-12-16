package dev.mindora.catalog;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface DeckRepository extends JpaRepository<Deck, UUID> {

	List<Deck> findByDomainId(UUID domainId);

	List<Deck> findByDomainIdAndArchivedAtIsNullOrderByTitleAsc(UUID domainId);

}
