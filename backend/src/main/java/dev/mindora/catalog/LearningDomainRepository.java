package dev.mindora.catalog;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface LearningDomainRepository extends JpaRepository<LearningDomain, UUID> {

	List<LearningDomain> findAllByArchivedAtIsNullOrderByNameAsc();

	Optional<LearningDomain> findBySlugAndArchivedAtIsNull(String slug);

}
