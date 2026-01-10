package com.service.serviceMgmt.model;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@Document(collection = "review")
public class Review {

    @Id
    private String id;
    @Max(value = 5, message = "Rating cannot be more than 5")
    @Min(value = 0, message = "Rating cannot be less than 0")
    private int rating;
    private String message;
}
