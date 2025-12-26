package com.service.serviceMgmt.dto;

import com.service.serviceMgmt.dao.ServiceDAO;
import com.service.serviceMgmt.enums.ServiceType;
import com.service.serviceMgmt.enums.Status;
import com.service.serviceMgmt.model.ServiceDocument;
import com.service.serviceMgmt.model.ServiceResource;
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
        return serviceDocument;
    }
}
