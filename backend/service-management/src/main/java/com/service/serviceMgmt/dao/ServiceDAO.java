package com.service.serviceMgmt.dao;

import com.service.serviceMgmt.annotations.capacityValidator.CapacityValidator;
import com.service.serviceMgmt.enums.ServiceType;
import com.service.serviceMgmt.enums.Status;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
@CapacityValidator
public class ServiceDAO {
    public static final String REQ_STATUS = "Status is required";
    public static final String REQ_SERVICE = "Service name is required";
    public static final String REQ_SERVICE_TYPE = "Service type is required";
    public static final String REQ_DESCRIPTION = "Description is required";
    public static final String REQ_IMAGES = "Missing reference ID of a resource";
    public static final String REQ_PRICE = "Service price is required";
    public static final String REQ_ADDRESS = "Service address is required";
    public static final String REQ_LAT_LANG = "Latitude and longitude are required";
    public static final String MIN_CAPACITY = "Minimum Capacity must be at least 10";
    public static final String MAX_CAPACITY = "Maximum capacity is required";
    public static final String MAX_IMAGES = "Maximum 10 images allowed";
    public static final String CAPACITY_ERROR = "Maximum capacity must be greater than Minimum capacity";
    public static final String MAX_DESC_LENGTH = "Description must not exceed 1000 characters";
    public static final String MAX_SERVICE_NAME = "Service name must not exceed 100 characters";

    private String id;

    @NotBlank(message = REQ_SERVICE)
    @Size(max = 100, message = MAX_SERVICE_NAME)
    private String serviceName;

    @NotNull(message = REQ_SERVICE_TYPE)
    private ServiceType serviceType;

    @NotNull(message = REQ_STATUS)
    private Status status;

    @Min(value = 10, message = MIN_CAPACITY)
    private Integer minCapacity;

    @NotNull(message = MAX_CAPACITY)
    private Integer maxCapacity;

    @Size(max = 1000, message = MAX_DESC_LENGTH)
    @NotNull(message = REQ_DESCRIPTION)
    private String description;

    @NotNull(message = REQ_IMAGES)
    private String resource;

    private Map<String, Object> data;

    private List<String> facilities;

    private String city;

    private String priceUnit = "PER_HOUR";

    @NotNull(message = REQ_PRICE)
    @DecimalMin(value = "0.0")
    private Float price;

    @NotNull(message = REQ_ADDRESS)
    private String address;

    @NotNull(message = REQ_LAT_LANG)
    @DecimalMin(value = "-90.0")
    @DecimalMax(value = "90.0")
    private Float latitude;

    @NotNull(message = REQ_LAT_LANG)
    @DecimalMin(value = "-180.0")
    @DecimalMax(value = "180.0")
    private Float longitude;
}
