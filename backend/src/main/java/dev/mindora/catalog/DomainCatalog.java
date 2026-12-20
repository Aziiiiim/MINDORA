package dev.mindora.catalog;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Domains as other modules see them. */
@Service
@Transactional(readOnly = true)
public class DomainCatalog {

	private final LearningDomainService service;

	private final LearningDomainRepository domains;

	DomainCatalog(LearningDomainService service, LearningDomainRepository domains) {
		this.service = service;
		this.domains = domains;
	}

	/** An active domain; a 404 error response if there is none with this slug. */
	public DomainRef getDomain(String slug) {
		return DomainRef.of(service.getActiveDomain(slug));
	}

	/** Domains by database id, archived ones included: for personal data that outlives the content. */
	public Map<UUID, DomainRef> findAllById(Collection<UUID> ids) {
		return domains.findAllById(ids)
			.stream()
			.map(DomainRef::of)
			.collect(Collectors.toMap(DomainRef::id, Function.identity()));
	}

	public record DomainRef(UUID id, String slug, String name) {

		private static DomainRef of(LearningDomain domain) {
			return new DomainRef(domain.getId(), domain.getSlug(), domain.getName());
		}

	}

}
