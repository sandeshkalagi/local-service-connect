package com.localserviceconnect.controller;

import com.localserviceconnect.entity.ServiceCategory;
import com.localserviceconnect.repository.ServiceCategoryRepository;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/categories")
public class ServiceCategoryController {

    private final ServiceCategoryRepository serviceCategoryRepository;

    public ServiceCategoryController(ServiceCategoryRepository serviceCategoryRepository) {
        this.serviceCategoryRepository = serviceCategoryRepository;
    }

    @GetMapping
    public List<ServiceCategory> getCategories() {
        return serviceCategoryRepository.findAll();
    }
}
