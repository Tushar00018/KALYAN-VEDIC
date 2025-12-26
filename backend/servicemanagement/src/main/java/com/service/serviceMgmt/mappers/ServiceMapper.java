package com.service.serviceMgmt.mappers;

import com.service.serviceMgmt.dao.ServiceDAO;
import com.service.serviceMgmt.indices.ServiceIndex;
import com.service.serviceMgmt.model.ServiceDocument;

public class ServiceMapper {

    public static ServiceDocument toServiceDaoToDoc(ServiceDAO serviceDAO) {
        ServiceDocument serviceDocument = new ServiceDocument();
        serviceDocument.setServiceName(serviceDAO.getServiceName());
        serviceDocument.setServiceType(serviceDAO.getServiceType());
        serviceDocument.setDescription(serviceDAO.getDescription());
        serviceDocument.setMinCapacity(serviceDAO.getMinCapacity());
        serviceDocument.setMaxCapacity(serviceDAO.getMaxCapacity());
        serviceDocument.setStatus(serviceDAO.getStatus());
        return serviceDocument;
    }

    public static ServiceDAO toServiceDocTODao(ServiceDocument serviceDocument) {
        ServiceDAO serviceDAO = new ServiceDAO();
        serviceDocument.setServiceName(serviceDocument.getServiceName());
        serviceDocument.setServiceType(serviceDocument.getServiceType());
        serviceDocument.setDescription(serviceDocument.getDescription());
        serviceDocument.setMinCapacity(serviceDocument.getMinCapacity());
        serviceDocument.setMaxCapacity(serviceDocument.getMaxCapacity());
        serviceDocument.setStatus(serviceDocument.getStatus());
        serviceDocument.setImages(serviceDocument.getImages());
        return serviceDAO;
    }

    public static ServiceIndex toServiceDocToIndex(ServiceDocument serviceCreateRequest) {
        ServiceIndex serviceIndex = new ServiceIndex();
        serviceIndex.setId(serviceCreateRequest.getId());
        serviceIndex.setServiceName(serviceCreateRequest.getServiceName());
        serviceIndex.setServiceType(serviceCreateRequest.getServiceType());
        serviceIndex.setDescription(serviceCreateRequest.getDescription());
        serviceIndex.setMinCapacity(serviceCreateRequest.getMinCapacity());
        serviceIndex.setMaxCapacity(serviceCreateRequest.getMaxCapacity());
        serviceIndex.setStatus(serviceCreateRequest.getStatus());
        serviceIndex.setImages(serviceCreateRequest.getImages());
        return serviceIndex;
    }
}
