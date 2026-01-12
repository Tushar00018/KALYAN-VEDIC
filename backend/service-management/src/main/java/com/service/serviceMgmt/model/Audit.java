package com.service.serviceMgmt.model;

import com.service.serviceMgmt.enums.AuditType;
import lombok.Data;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.Map;

@Data
@Document(collection = "audit")
public class Audit {

    @Id
    private String id;
    private String userId;
    private Map<String, Object> mappedData;
    private AuditType type;
    @CreatedDate
    private Instant createdDate;
    @LastModifiedDate
    private Instant updatedDate;
}
