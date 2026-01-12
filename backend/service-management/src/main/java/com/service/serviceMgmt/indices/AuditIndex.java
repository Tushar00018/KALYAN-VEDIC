package com.service.serviceMgmt.indices;

import com.service.serviceMgmt.enums.AuditType;
import lombok.Data;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.elasticsearch.annotations.DateFormat;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

import java.time.Instant;
import java.util.Map;

@Data
@Document(indexName = "audit")
public class AuditIndex {

    @Id
    private String id;
    @Field(type = FieldType.Keyword)
    private String userId;
    @Field(type = FieldType.Flattened)
    private Map<String, Object> mappedData;
    @Field(type = FieldType.Keyword)
    private AuditType type;
    @CreatedDate
    @Field(type = FieldType.Date, format = DateFormat.date_time)
    private Instant createdAt;
    @LastModifiedDate
    @Field(type = FieldType.Date, format = DateFormat.date_time)
    private Instant updatedAt;
}
