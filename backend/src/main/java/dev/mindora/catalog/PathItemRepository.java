package dev.mindora.catalog;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface PathItemRepository extends JpaRepository<PathItem, UUID> {

	List<PathItem> findByModuleIdInOrderByPositionAsc(Collection<UUID> moduleIds);

}
