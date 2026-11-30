package com.service.serviceMgmt.repository;

import com.service.serviceMgmt.indices.AuditIndex;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnProperty(name = "elastic.enabled", havingValue = "true")
public interface AuditElasticRepo extends ElasticsearchRepository<AuditIndex, String> {
    Iterable<AuditIndex> findTop10ByUserIdAndTypeOrderByCreatedAtDesc(String userId, String type);
}
