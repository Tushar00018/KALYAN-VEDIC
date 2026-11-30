package com.service.serviceMgmt.repository;

import com.service.serviceMgmt.model.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReviewRepo extends MongoRepository<Review, String> {
    Page<Review> findByServiceIdOrderByCreatedAtDesc(String serviceId, Pageable pageable);
    List<Review> findByServiceId(String serviceId);
}
