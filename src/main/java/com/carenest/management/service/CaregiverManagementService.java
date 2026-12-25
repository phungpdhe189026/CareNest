package com.carenest.management.service;

import com.carenest.common.entity.Service;
import com.carenest.management.dao.CaregiverManagementDAO;
import com.carenest.management.dao.ServiceDAO;
import java.sql.SQLException;
import java.util.List;

/** Caregiver directory and account status changes shared by Manager and Admin. */
public class CaregiverManagementService {

    private final CaregiverManagementDAO caregiverDAO = new CaregiverManagementDAO();
    private final ServiceDAO serviceDAO = new ServiceDAO();

    public enum StatusActor { MANAGER, ADMIN }

    public void changeStatus(int caregiverId, String status, StatusActor actor) throws SQLException {
        if (caregiverId <= 0 || !AccountValidation.isValidEmployeeStatus(status)) {
            throw new IllegalArgumentException("Mã hoặc trạng thái tài khoản Caregiver không hợp lệ.");
        }
        String releaseReason = switch (actor) {
            case MANAGER -> "Tài khoản điều dưỡng đã bị Quản lý khóa";
            case ADMIN -> "Tài khoản điều dưỡng đã bị Quản trị viên khóa";
        };
        caregiverDAO.changeStatus(caregiverId, status, releaseReason);
    }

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
