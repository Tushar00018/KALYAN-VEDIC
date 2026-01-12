package com.service.serviceMgmt.repository;

import com.service.serviceMgmt.model.Audit;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AuditRepo extends MongoRepository<Audit, String> {
}
