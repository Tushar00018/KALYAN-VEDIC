package com.service.serviceMgmt.repository;

import com.service.serviceMgmt.model.ServiceDocument;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ServiceRepo extends MongoRepository<ServiceDocument, String> {
}
