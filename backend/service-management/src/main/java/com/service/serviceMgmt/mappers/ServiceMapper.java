package com.service.serviceMgmt.mappers;

import com.service.serviceMgmt.dao.ServiceDAO;
import com.service.serviceMgmt.indices.AuditIndex;
import com.service.serviceMgmt.indices.ServiceIndex;
import com.service.serviceMgmt.model.Audit;
import com.service.serviceMgmt.model.ServiceDocument;
import com.service.serviceMgmt.model.ServiceResource;

public class ServiceMapper {

    public static ServiceDocument toServiceDaoToDoc(ServiceDAO serviceDAO) {
        ServiceDocument serviceDocument = new ServiceDocument();
        serviceDocument.setServiceName(serviceDAO.getServiceName());
        serviceDocument.setServiceType(serviceDAO.getServiceType());
        serviceDocument.setDescription(serviceDAO.getDescription());
        ServiceResource serviceResource = new ServiceResource();
        serviceResource.setId(serviceDAO.getResource());
        serviceDocument.setResource(serviceResource);
        serviceDocument.setMinCapacity(serviceDAO.getMinCapacity());
        serviceDocument.setMaxCapacity(serviceDAO.getMaxCapacity());
        serviceDocument.setStatus(serviceDAO.getStatus());
        serviceDocument.setAddress(serviceDAO.getAddress());
        serviceDocument.setLatitude(serviceDAO.getLatitude());
        serviceDocument.setLongitude(serviceDAO.getLongitude());
        serviceDocument.setPrice(serviceDAO.getPrice());
        return serviceDocument;
    }

    public static ServiceDAO toServiceDocTODao(ServiceDocument serviceDocument) {
        ServiceDAO serviceDAO = new ServiceDAO();
        serviceDAO.setId(serviceDocument.getId());
        serviceDAO.setServiceName(serviceDocument.getServiceName());
        serviceDAO.setServiceType(serviceDocument.getServiceType());
        serviceDAO.setDescription(serviceDocument.getDescription());
        serviceDAO.setMinCapacity(serviceDocument.getMinCapacity());
        serviceDAO.setMaxCapacity(serviceDocument.getMaxCapacity());
        serviceDAO.setStatus(serviceDocument.getStatus());
        return serviceDAO;
    }

    public static ServiceIndex toServiceDocToIndex(ServiceDocument serviceCreateRequest) {
        ServiceIndex serviceIndex = new ServiceIndex();
        serviceIndex.setId(serviceCreateRequest.getId());
        serviceIndex.setServiceName(serviceCreateRequest.getServiceName());
        serviceIndex.setServiceType(serviceCreateRequest.getServiceType());
        serviceIndex.setDescription(serviceCreateRequest.getDescription());
        serviceIndex.setResource(serviceCreateRequest.getResource());
        serviceIndex.setMinCapacity(serviceCreateRequest.getMinCapacity());
        serviceIndex.setMaxCapacity(serviceCreateRequest.getMaxCapacity());
        serviceIndex.setStatus(serviceCreateRequest.getStatus());
        serviceIndex.setAddress(serviceCreateRequest.getAddress());
        serviceIndex.setLatitude(serviceCreateRequest.getLatitude());
        serviceIndex.setLongitude(serviceCreateRequest.getLongitude());
        serviceIndex.setPrice(serviceCreateRequest.getPrice());
        serviceIndex.setCreatedAt(serviceCreateRequest.getCreatedAt());
        serviceIndex.setUpdatedAt(serviceCreateRequest.getUpdatedAt());
        serviceIndex.setData(serviceCreateRequest.getData());
        serviceIndex.setReview(serviceCreateRequest.getReview());
        return serviceIndex;
    }

    public static ServiceDocument toServiceIndexToDoc(ServiceIndex serviceIndex) {
        ServiceDocument serviceDocument = new ServiceDocument();
        serviceDocument.setId(serviceIndex.getId());
        serviceDocument.setServiceName(serviceIndex.getServiceName());
        serviceDocument.setServiceType(serviceIndex.getServiceType());
        serviceDocument.setDescription(serviceIndex.getDescription());
        serviceDocument.setResource(serviceIndex.getResource());
        serviceDocument.setMinCapacity(serviceIndex.getMinCapacity());
        serviceDocument.setMaxCapacity(serviceIndex.getMaxCapacity());
        serviceDocument.setStatus(serviceIndex.getStatus());
        serviceDocument.setAddress(serviceIndex.getAddress());
        serviceDocument.setLatitude(serviceIndex.getLatitude());
        serviceDocument.setLongitude(serviceIndex.getLongitude());
        serviceDocument.setPrice(serviceIndex.getPrice());
        serviceDocument.setCreatedAt(serviceIndex.getCreatedAt());
        serviceDocument.setUpdatedAt(serviceIndex.getUpdatedAt());
        serviceDocument.setData(serviceIndex.getData());
        serviceDocument.setReview(serviceIndex.getReview());
        return serviceDocument;
    }

    public static AuditIndex auditDocToIndex(Audit audit) {
        AuditIndex auditIndex = new AuditIndex();
        auditIndex.setId(audit.getId());
        auditIndex.setUserId(audit.getUserId());
        auditIndex.setMappedData(audit.getMappedData());
        auditIndex.setType(audit.getType());
        auditIndex.setCreatedAt(audit.getCreatedDate());
        auditIndex.setUpdatedAt(audit.getUpdatedDate());
        return auditIndex;
    }
}
