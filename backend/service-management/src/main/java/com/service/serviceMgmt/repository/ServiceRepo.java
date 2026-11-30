package com.service.serviceMgmt.repository;

import com.service.serviceMgmt.enums.Status;
import com.service.serviceMgmt.model.ServiceDocument;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ServiceRepo extends MongoRepository<ServiceDocument, String> {
    List<ServiceDocument> findByStatus(Status status);
}
