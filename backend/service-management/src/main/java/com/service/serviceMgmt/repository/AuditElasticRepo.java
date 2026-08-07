package com.service.serviceMgmt.repository;

import com.service.serviceMgmt.indices.AuditIndex;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AuditElasticRepo extends ElasticsearchRepository<AuditIndex, String> {
    Iterable<AuditIndex> findTop10ByUserIdAndTypeOrderByCreatedAtDesc(String userId, String type);
}
