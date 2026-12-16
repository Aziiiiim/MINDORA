package dev.mindora.catalog;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface LearningPathRepository extends JpaRepository<LearningPath, UUID> {

	List<LearningPath> findByDomainId(UUID domainId);

	List<LearningPath> findByDomainIdAndArchivedAtIsNullOrderByTitleAsc(UUID domainId);

}
