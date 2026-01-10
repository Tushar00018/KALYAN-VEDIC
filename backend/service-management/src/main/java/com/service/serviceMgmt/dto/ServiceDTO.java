package com.service.serviceMgmt.dto;

import com.service.serviceMgmt.dao.ServiceDAO;
import com.service.serviceMgmt.enums.ServiceType;
import com.service.serviceMgmt.enums.Status;
import com.service.serviceMgmt.model.Review;
import com.service.serviceMgmt.model.ServiceDocument;
import com.service.serviceMgmt.model.ServiceResource;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class ServiceDTO {
    private String id;
    private String serviceName;
    private ServiceType serviceType;
    private Status status;
    private int minCapacity;
    private int maxCapacity;
    private String description;
    private ServiceResource resource;
    private Map<String, Object> data;
    private float price;
    private List<Review> review;
    private String address;
    private float latitude;
    private float longitude;

    public static ServiceDTO toServiceDocToDto(ServiceDocument serviceDocument) {
        ServiceDTO serviceDTO = new ServiceDTO();
        serviceDTO.setId(serviceDocument.getId());
        serviceDTO.setServiceName(serviceDocument.getServiceName());
        serviceDTO.setServiceType(serviceDocument.getServiceType());
        serviceDTO.setStatus(serviceDocument.getStatus());
        serviceDTO.setMinCapacity(serviceDocument.getMinCapacity());
        serviceDTO.setMaxCapacity(serviceDocument.getMaxCapacity());
        serviceDTO.setDescription(serviceDocument.getDescription());
        serviceDTO.setResource(serviceDocument.getResource());
        serviceDTO.setData(serviceDocument.getData());
        serviceDTO.setPrice(serviceDocument.getPrice());
        serviceDTO.setReview(serviceDocument.getReview());
        serviceDTO.setAddress(serviceDocument.getAddress());
        serviceDTO.setLatitude(serviceDocument.getLatitude());
        serviceDTO.setLongitude(serviceDocument.getLongitude());
        return serviceDTO;
    }

    public static ServiceDTO toServiceDaoToDto(ServiceDAO serviceDAO) {
        ServiceDTO serviceDTO = new ServiceDTO();
        serviceDTO.setServiceName(serviceDAO.getServiceName());
        serviceDTO.setServiceType(serviceDAO.getServiceType());
        serviceDTO.setStatus(serviceDAO.getStatus());
        serviceDTO.setMinCapacity(serviceDAO.getMinCapacity());
        serviceDTO.setMaxCapacity(serviceDAO.getMaxCapacity());
        serviceDTO.setDescription(serviceDAO.getDescription());
        serviceDTO.setData(serviceDAO.getData());
        serviceDTO.setPrice(serviceDAO.getPrice());
        serviceDTO.setAddress(serviceDAO.getAddress());
        serviceDTO.setLatitude(serviceDAO.getLatitude());
        serviceDTO.setLongitude(serviceDAO.getLongitude());
        return serviceDTO;
    }

    public static ServiceDocument toServiceDtoToDoc(ServiceDTO serviceDTO) {
        ServiceDocument serviceDocument = new ServiceDocument();
        serviceDocument.setServiceName(serviceDTO.getServiceName());
        serviceDocument.setServiceType(serviceDTO.getServiceType());
        serviceDocument.setStatus(serviceDTO.getStatus());
        serviceDocument.setMinCapacity(serviceDTO.getMinCapacity());
        serviceDocument.setMaxCapacity(serviceDTO.getMaxCapacity());
        serviceDocument.setDescription(serviceDTO.getDescription());
        serviceDocument.setResource(serviceDTO.getResource());
        serviceDocument.setData(serviceDTO.getData());
        serviceDocument.setPrice(serviceDTO.getPrice());
        serviceDocument.setAddress(serviceDTO.getAddress());
        serviceDocument.setLatitude(serviceDTO.getLatitude());
        serviceDocument.setLongitude(serviceDTO.getLongitude());
        return serviceDocument;
    }
}
