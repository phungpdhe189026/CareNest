package com.carenest.management.service;

import com.carenest.common.entity.Service;
import com.carenest.management.dao.CaregiverManagementDAO;
import com.carenest.management.dao.ServiceDAO;
import java.sql.SQLException;
import java.util.List;

/**
 * Service layer for Manager Caregiver Accounts (/manager/accounts).
 */
public class CaregiverManagementService {

    private final CaregiverManagementDAO caregiverDAO = new CaregiverManagementDAO();
    private final ServiceDAO serviceDAO = new ServiceDAO();

    public Integer parseServiceId(String serviceIdRaw) {
        if (serviceIdRaw == null || serviceIdRaw.isBlank()) {
            return null;
        }
        try {
            return Integer.parseInt(serviceIdRaw.trim());
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    public CaregiverManagementDAO.CaregiverPage searchCaregivers(String q, String status, String contractType, Integer serviceId, int page)
            throws SQLException {
        return caregiverDAO.searchCaregivers(q, status, contractType, serviceId, page);
    }

    public List<Service> getAllActiveServices() throws SQLException {
        return serviceDAO.getAllActiveServices();
    }
}
