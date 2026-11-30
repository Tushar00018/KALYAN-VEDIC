package com.service.serviceMgmt.model;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Data
@Document(collection = "review")
public class Review {

    @Id
    private String id;
    @Indexed
    private String serviceId;
    private String userId;
    private String userName;
    @Max(value = 5, message = "Rating cannot be more than 5")
    @Min(value = 1, message = "Rating cannot be less than 1")
    private int rating;
    private String message;
    @CreatedDate
    private Instant createdAt;
}
