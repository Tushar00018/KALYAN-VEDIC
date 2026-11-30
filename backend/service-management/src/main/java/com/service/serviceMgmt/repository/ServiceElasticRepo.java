package com.service.serviceMgmt.repository;

import com.service.serviceMgmt.indices.ServiceIndex;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
//@ConditionalOnProperty(name = "elastic.enabled", havingValue = "true")
public interface ServiceElasticRepo extends ElasticsearchRepository<ServiceIndex, String> {
    List<ServiceIndex> findByServiceName(String serviceName);
}
