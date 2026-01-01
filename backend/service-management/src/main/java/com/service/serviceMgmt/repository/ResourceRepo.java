package com.service.serviceMgmt.repository;

import com.service.serviceMgmt.model.ServiceResource;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ResourceRepo extends MongoRepository<ServiceResource, String> {
}
