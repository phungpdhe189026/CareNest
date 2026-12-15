package com.carenest.management.service;

import com.carenest.common.entity.Service;
import com.carenest.management.dao.ServiceDAO;
import java.sql.SQLException;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Service layer for Manager Service Catalog (/manager/catalog).
 */
public class CatalogService {

    private final ServiceDAO serviceDAO = new ServiceDAO();

    public List<Service> getAllServices() throws SQLException {
        return serviceDAO.getAllServices();
    }

    public Set<String> getMergedCategories(Set<String> customCategories) throws SQLException {
        Set<String> categories = new LinkedHashSet<>(serviceDAO.getDistinctCategories());
        if (customCategories != null) {
            categories.addAll(customCategories);
        }
        return categories;
    }
}
