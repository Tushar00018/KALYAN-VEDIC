package com.service.serviceMgmt.indices;

import com.service.serviceMgmt.enums.ServiceType;
import com.service.serviceMgmt.enums.Status;
import com.service.serviceMgmt.model.Review;
import com.service.serviceMgmt.model.ServiceResource;
import lombok.Data;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.elasticsearch.annotations.DateFormat;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;
import org.springframework.data.mongodb.core.mapping.DocumentReference;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Data
@Document(indexName = "services")
public class ServiceIndex {

    @Id
    private String id;
    @Field(type = FieldType.Text, analyzer = "autocomplete_analyzer", searchAnalyzer = "autocomplete_search_analyzer")
    private String serviceName;
    @Field(type = FieldType.Text)
    private ServiceType serviceType;
    @Field(type = FieldType.Keyword)
    private Status status;
    @Field(type = FieldType.Integer)
    private int minCapacity;
    @Field(type = FieldType.Integer)
    private int maxCapacity;
    @Field(type = FieldType.Text)
    private String description;
    @Field(type = FieldType.Float)
    private float price;
    @Field(type = FieldType.Text)
    private String address;
    @Field(type = FieldType.Float)
    private float latitude;
    @Field(type = FieldType.Float)
    private float longitude;
    @Field(type = FieldType.Object, enabled = false)
    private List<Review> review;
    @Field(type = FieldType.Object, enabled = false)
    private ServiceResource resource;
    @Field(type = FieldType.Object, enabled = false)
    private Map<String, Object> data;
    @CreatedDate
    @Field(type = FieldType.Date, format = DateFormat.date_time)
    private Instant createdAt;
    @LastModifiedDate
    @Field(type = FieldType.Date, format = DateFormat.date_time)
    private Instant updatedAt;
}
