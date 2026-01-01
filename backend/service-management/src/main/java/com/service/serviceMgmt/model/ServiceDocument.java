package com.service.serviceMgmt.model;

import com.service.serviceMgmt.enums.ServiceType;
import com.service.serviceMgmt.enums.Status;
import lombok.Data;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.DocumentReference;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Data
@Document(collection = "service")
public class ServiceDocument {

    @Id
    private String id;
    private String serviceName;
    private ServiceType serviceType;
    private Status status;
    private int minCapacity;
    private int maxCapacity;
    private String description;

    @DocumentReference(lazy = true)
    private ServiceResource resource;
    private Map<String, Object> data;
    @CreatedDate
    private Instant createdAt;
    @LastModifiedDate
    private Instant updatedAt;
}
