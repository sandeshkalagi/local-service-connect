package com.localserviceconnect.config;

import com.localserviceconnect.entity.ServiceCategory;
import com.localserviceconnect.repository.ServiceCategoryRepository;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner seedCategories(ServiceCategoryRepository serviceCategoryRepository) {
        return args -> {
            List<String> categories = List.of(
                    "Plumber",
                    "Electrician",
                    "Tutor",
                    "Mechanic",
                    "Carpenter",
                    "Painter",
                    "AC Technician",
                    "Computer Repair",
                    "House Cleaning",
                    "Appliance Repair",
                    "Gardener",
                    "Pest Control",
                    "Home Nurse",
                    "Beautician",
                    "Photographer",
                    "Packers and Movers",
                    "Tailor",
                    "Mobile Repair"
            );

            for (String categoryName : categories) {
                serviceCategoryRepository.findByName(categoryName).orElseGet(() -> {
                    ServiceCategory category = new ServiceCategory();
                    category.setName(categoryName);
                    return serviceCategoryRepository.save(category);
                });
            }
        };
    }
}
