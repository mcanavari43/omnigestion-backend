package com.omnigestion.backend.business;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class BusinessConfigService {

    @Autowired
    private BusinessConfigRepository businessConfigRepository;

    public BusinessConfigDTO getConfig() {
        BusinessConfig config = businessConfigRepository.findAll().stream()
                .findFirst()
                .orElseGet(() -> {
                    BusinessConfig newConfig = new BusinessConfig();
                    newConfig.setBusinessName("Mi Negocio");
                    return businessConfigRepository.save(newConfig);
                });
        return toDTO(config);
    }

    public BusinessConfigDTO updateConfig(BusinessConfigDTO dto) {
        BusinessConfig config = businessConfigRepository.findAll().stream()
                .findFirst()
                .orElseGet(BusinessConfig::new);

        config.setBusinessName(dto.getBusinessName());
        config.setAddress(dto.getAddress());
        config.setPhone(dto.getPhone());

        BusinessConfig saved = businessConfigRepository.save(config);
        return toDTO(saved);
    }

    private BusinessConfigDTO toDTO(BusinessConfig config) {
        BusinessConfigDTO dto = new BusinessConfigDTO();
        dto.setId(config.getId());
        dto.setBusinessName(config.getBusinessName());
        dto.setAddress(config.getAddress());
        dto.setPhone(config.getPhone());
        return dto;
    }

}