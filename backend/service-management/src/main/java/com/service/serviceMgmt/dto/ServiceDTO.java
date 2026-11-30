package com.service.serviceMgmt.dto;

import com.service.serviceMgmt.dao.ServiceDAO;
import com.service.serviceMgmt.enums.ServiceCategory;
import com.service.serviceMgmt.enums.ServiceType;
import com.service.serviceMgmt.enums.Status;
import com.service.serviceMgmt.model.Review;
import com.service.serviceMgmt.model.ServiceDocument;
import com.service.serviceMgmt.model.ServiceResource;
import lombok.Data;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Data
public class ServiceDTO {
    private String id;
    private String ownerId;
    private String serviceName;
    private ServiceType serviceType;
    private ServiceCategory category;
    private Status status;
    private int minCapacity;
    private int maxCapacity;
    private String description;
    private ServiceResource resource;
    private Map<String, Object> data;
    private List<String> facilities;
    private float price;
    private String priceUnit;
    private List<Review> review;
    private double averageRating;
    private int reviewCount;
    private String address;
    private String city;
    private float latitude;
    private float longitude;
    private Instant createdAt;

    public static ServiceDTO toServiceDocToDto(ServiceDocument serviceDocument) {
        ServiceDTO serviceDTO = new ServiceDTO();
        serviceDTO.setId(serviceDocument.getId());
        serviceDTO.setOwnerId(serviceDocument.getOwnerId());
        serviceDTO.setServiceName(serviceDocument.getServiceName());
        serviceDTO.setServiceType(serviceDocument.getServiceType());
        if (serviceDocument.getServiceType() != null) {
            serviceDTO.setCategory(serviceDocument.getServiceType().getCategory());
        }
        serviceDTO.setStatus(serviceDocument.getStatus());
        serviceDTO.setMinCapacity(serviceDocument.getMinCapacity());
        serviceDTO.setMaxCapacity(serviceDocument.getMaxCapacity());
        serviceDTO.setDescription(serviceDocument.getDescription());
        serviceDTO.setResource(serviceDocument.getResource());
        serviceDTO.setData(serviceDocument.getData());
        serviceDTO.setFacilities(serviceDocument.getFacilities());
        serviceDTO.setPrice(serviceDocument.getPrice());
        serviceDTO.setPriceUnit(serviceDocument.getPriceUnit() != null ? serviceDocument.getPriceUnit() : "PER_HOUR");
        serviceDTO.setReview(serviceDocument.getReview());
        serviceDTO.setAverageRating(serviceDocument.getAverageRating());
        serviceDTO.setReviewCount(serviceDocument.getReviewCount());
        serviceDTO.setAddress(serviceDocument.getAddress());
        serviceDTO.setCity(serviceDocument.getCity());
        serviceDTO.setLatitude(serviceDocument.getLatitude());
        serviceDTO.setLongitude(serviceDocument.getLongitude());
        serviceDTO.setCreatedAt(serviceDocument.getCreatedAt());
        return serviceDTO;
    }

    public static ServiceDTO toServiceDaoToDto(ServiceDAO serviceDAO) {
        ServiceDTO serviceDTO = new ServiceDTO();
        serviceDTO.setServiceName(serviceDAO.getServiceName());
        serviceDTO.setServiceType(serviceDAO.getServiceType());
        if (serviceDAO.getServiceType() != null) {
            serviceDTO.setCategory(serviceDAO.getServiceType().getCategory());
        }
        serviceDTO.setStatus(serviceDAO.getStatus());
        serviceDTO.setMinCapacity(serviceDAO.getMinCapacity());
        serviceDTO.setMaxCapacity(serviceDAO.getMaxCapacity());
        serviceDTO.setDescription(serviceDAO.getDescription());
        serviceDTO.setData(serviceDAO.getData());
        serviceDTO.setFacilities(serviceDAO.getFacilities());
        serviceDTO.setPrice(serviceDAO.getPrice());
        serviceDTO.setPriceUnit(serviceDAO.getPriceUnit());
        serviceDTO.setAddress(serviceDAO.getAddress());
        serviceDTO.setCity(serviceDAO.getCity());
        serviceDTO.setLatitude(serviceDAO.getLatitude());
        serviceDTO.setLongitude(serviceDAO.getLongitude());
        return serviceDTO;
    }

    public static ServiceDocument toServiceDtoToDoc(ServiceDTO serviceDTO) {
        ServiceDocument serviceDocument = new ServiceDocument();
        serviceDocument.setOwnerId(serviceDTO.getOwnerId());
        serviceDocument.setServiceName(serviceDTO.getServiceName());
        serviceDocument.setServiceType(serviceDTO.getServiceType());
        serviceDocument.setStatus(serviceDTO.getStatus());
        serviceDocument.setMinCapacity(serviceDTO.getMinCapacity());
        serviceDocument.setMaxCapacity(serviceDTO.getMaxCapacity());
        serviceDocument.setDescription(serviceDTO.getDescription());
        serviceDocument.setResource(serviceDTO.getResource());
        serviceDocument.setData(serviceDTO.getData());
        serviceDocument.setFacilities(serviceDTO.getFacilities());
        serviceDocument.setPrice(serviceDTO.getPrice());
        serviceDocument.setPriceUnit(serviceDTO.getPriceUnit());
        serviceDocument.setAddress(serviceDTO.getAddress());
        serviceDocument.setCity(serviceDTO.getCity());
        serviceDocument.setLatitude(serviceDTO.getLatitude());
        serviceDocument.setLongitude(serviceDTO.getLongitude());
        return serviceDocument;
    }
}
