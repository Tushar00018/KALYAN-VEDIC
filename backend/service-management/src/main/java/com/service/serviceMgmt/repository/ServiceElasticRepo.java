package com.service.serviceMgmt.repository;

import com.service.serviceMgmt.indices.ServiceIndex;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ServiceElasticRepo extends ElasticsearchRepository<ServiceIndex, String> {
    List<ServiceIndex> findByServiceName(String serviceName);
}
