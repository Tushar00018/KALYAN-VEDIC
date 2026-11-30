package com.service.serviceMgmt.service;

import com.service.serviceMgmt.indices.AuditIndex;
import com.service.serviceMgmt.indices.ServiceIndex;
import com.service.serviceMgmt.repository.AuditElasticRepo;
import com.service.serviceMgmt.repository.ServiceElasticRepo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.StreamSupport;

/**
 * Thin façade over the optional Elasticsearch beans.
 *
 * <p>All three ES collaborators are injected with {@code required = false}, which
 * is the most reliable way in Spring to handle beans that may not exist.
 * When {@code elastic.enabled=false} (the default), all three fields remain
 * {@code null} and {@link #isEnabled()} returns {@code false}.
 *
 * <p>This component is always registered in the Spring context regardless of the
 * ES flag, so {@link ServiceApplicationService} can depend on it via normal
 * constructor injection and simply check {@link #isEnabled()} before each call.
 */
@Slf4j
@Component
public class ElasticsearchService {

    @Autowired(required = false)
    private ServiceElasticRepo serviceElasticRepo;

    @Autowired(required = false)
    private AuditElasticRepo auditElasticRepo;

    @Autowired(required = false)
    private ElasticsearchOperations elasticsearchOperations;

    /** Returns true only when all three ES beans are present (ELASTIC_ENABLED=true). */
    public boolean isEnabled() {
        return elasticsearchOperations != null
                && serviceElasticRepo != null
                && auditElasticRepo != null;
    }

    // ── ServiceElasticRepo delegates ─────────────────────────────────────────

    public List<ServiceIndex> findByServiceName(String name) {
        if (!isEnabled()) return List.of();
        try {
            return serviceElasticRepo.findByServiceName(name);
        } catch (Exception ex) {
            log.warn("ES findByServiceName failed for name='{}': {}", name, ex.getMessage());
            return List.of();
        }
    }

    public Iterable<ServiceIndex> findAllServicesByIds(Iterable<String> ids) {
        if (!isEnabled()) return List.of();
        try {
            return serviceElasticRepo.findAllById(ids);
        } catch (Exception ex) {
            log.warn("ES findAllById (services) failed: {}", ex.getMessage());
            return List.of();
        }
    }

    public Iterable<ServiceIndex> findAllServices() {
        if (!isEnabled()) return List.of();
        try {
            return serviceElasticRepo.findAll();
        } catch (Exception ex) {
            log.warn("ES findAll (services) failed: {}", ex.getMessage());
            return List.of();
        }
    }

    public void saveService(ServiceIndex idx) {
        if (!isEnabled()) return;
        try {
            serviceElasticRepo.save(idx);
        } catch (Exception ex) {
            log.warn("ES save (service) failed (non-fatal): {}", ex.getMessage());
        }
    }

    public void saveAllServices(Iterable<ServiceIndex> indices) {
        if (!isEnabled()) return;
        try {
            serviceElasticRepo.saveAll(indices);
        } catch (Exception ex) {
            log.warn("ES saveAll (services) failed (non-fatal): {}", ex.getMessage());
        }
    }

    // ── AuditElasticRepo delegates ────────────────────────────────────────────

    public void saveAudit(AuditIndex idx) {
        if (!isEnabled()) return;
        try {
            auditElasticRepo.save(idx);
        } catch (Exception ex) {
            log.warn("ES save (audit) failed (non-fatal): {}", ex.getMessage());
        }
    }

    public void saveAllAudits(Iterable<AuditIndex> indices) {
        if (!isEnabled()) return;
        try {
            auditElasticRepo.saveAll(indices);
        } catch (Exception ex) {
            log.warn("ES saveAll (audits) failed (non-fatal): {}", ex.getMessage());
        }
    }

    public List<String> findRecentServiceIdsByUser(String userId) {
        if (!isEnabled()) return List.of();
        try {
            return StreamSupport.stream(
                            auditElasticRepo
                                    .findTop10ByUserIdAndTypeOrderByCreatedAtDesc(userId, "SERVICE_VIEW")
                                    .spliterator(), false)
                    .map(a -> a.getMappedData().get("serviceId"))
                    .filter(v -> v != null)
                    .map(Object::toString)
                    .distinct()
                    .toList();
        } catch (Exception ex) {
            log.warn("ES recent-viewed lookup failed for userId='{}': {}", userId, ex.getMessage());
            return List.of();
        }
    }

    // ── ElasticsearchOperations delegate ─────────────────────────────────────

    public List<String> searchServiceNames(NativeQuery query) {
        if (!isEnabled()) return List.of();
        try {
            return elasticsearchOperations.search(query, ServiceIndex.class)
                    .stream()
                    .map(SearchHit::getContent)
                    .map(ServiceIndex::getServiceName)
                    .distinct()
                    .toList();
        } catch (Exception ex) {
            log.warn("ES NativeQuery search failed: {}", ex.getMessage());
            return List.of();
        }
    }
}
