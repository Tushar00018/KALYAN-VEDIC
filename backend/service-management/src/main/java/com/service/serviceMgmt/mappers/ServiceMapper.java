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
        serviceDocument.setCity(serviceDAO.getCity());
        serviceDocument.setLatitude(serviceDAO.getLatitude());
        serviceDocument.setLongitude(serviceDAO.getLongitude());
        serviceDocument.setPrice(serviceDAO.getPrice());
        serviceDocument.setPriceUnit(serviceDAO.getPriceUnit() != null ? serviceDAO.getPriceUnit() : "PER_HOUR");
        serviceDocument.setFacilities(serviceDAO.getFacilities());
        serviceDocument.setData(serviceDAO.getData());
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
        serviceDAO.setAddress(serviceDocument.getAddress());
        serviceDAO.setCity(serviceDocument.getCity());
        serviceDAO.setLatitude(serviceDocument.getLatitude());
        serviceDAO.setLongitude(serviceDocument.getLongitude());
        serviceDAO.setPrice(serviceDocument.getPrice());
        serviceDAO.setPriceUnit(serviceDocument.getPriceUnit());
        serviceDAO.setFacilities(serviceDocument.getFacilities());
        serviceDAO.setData(serviceDocument.getData());
        return serviceDAO;
    }

    public static ServiceIndex toServiceDocToIndex(ServiceDocument doc) {
        ServiceIndex serviceIndex = new ServiceIndex();
        serviceIndex.setId(doc.getId());
        serviceIndex.setOwnerId(doc.getOwnerId());
        serviceIndex.setServiceName(doc.getServiceName());
        serviceIndex.setServiceType(doc.getServiceType());
        serviceIndex.setDescription(doc.getDescription());
        serviceIndex.setResource(doc.getResource());
        serviceIndex.setMinCapacity(doc.getMinCapacity());
        serviceIndex.setMaxCapacity(doc.getMaxCapacity());
        serviceIndex.setStatus(doc.getStatus());
        serviceIndex.setAddress(doc.getAddress());
        serviceIndex.setCity(doc.getCity());
        serviceIndex.setLatitude(doc.getLatitude());
        serviceIndex.setLongitude(doc.getLongitude());
        serviceIndex.setPrice(doc.getPrice());
        serviceIndex.setPriceUnit(doc.getPriceUnit());
        serviceIndex.setFacilities(doc.getFacilities());
        serviceIndex.setAverageRating(doc.getAverageRating());
        serviceIndex.setReviewCount(doc.getReviewCount());
        serviceIndex.setCreatedAt(doc.getCreatedAt());
        serviceIndex.setUpdatedAt(doc.getUpdatedAt());
        serviceIndex.setData(doc.getData());
        serviceIndex.setReview(doc.getReview());
        return serviceIndex;
    }

    public static ServiceDocument toServiceIndexToDoc(ServiceIndex serviceIndex) {
        ServiceDocument serviceDocument = new ServiceDocument();
        serviceDocument.setId(serviceIndex.getId());
        serviceDocument.setOwnerId(serviceIndex.getOwnerId());
        serviceDocument.setServiceName(serviceIndex.getServiceName());
        serviceDocument.setServiceType(serviceIndex.getServiceType());
        serviceDocument.setDescription(serviceIndex.getDescription());
        serviceDocument.setResource(serviceIndex.getResource());
        serviceDocument.setMinCapacity(serviceIndex.getMinCapacity());
        serviceDocument.setMaxCapacity(serviceIndex.getMaxCapacity());
        serviceDocument.setStatus(serviceIndex.getStatus());
        serviceDocument.setAddress(serviceIndex.getAddress());
        serviceDocument.setCity(serviceIndex.getCity());
        serviceDocument.setLatitude(serviceIndex.getLatitude());
        serviceDocument.setLongitude(serviceIndex.getLongitude());
        serviceDocument.setPrice(serviceIndex.getPrice());
        serviceDocument.setPriceUnit(serviceIndex.getPriceUnit());
        serviceDocument.setFacilities(serviceIndex.getFacilities());
        serviceDocument.setAverageRating(serviceIndex.getAverageRating());
        serviceDocument.setReviewCount(serviceIndex.getReviewCount());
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
