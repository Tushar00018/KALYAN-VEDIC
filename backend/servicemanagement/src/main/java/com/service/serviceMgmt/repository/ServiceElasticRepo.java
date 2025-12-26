package com.service.serviceMgmt.repository;

import com.service.serviceMgmt.indices.ServiceIndex;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ServiceElasticRepo extends ElasticsearchRepository<ServiceIndex, String> {
}
