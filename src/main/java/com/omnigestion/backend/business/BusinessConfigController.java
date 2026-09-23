package com.omnigestion.backend.business;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/business-config")
public class BusinessConfigController {

    @Autowired
    private BusinessConfigService businessConfigService;

    @GetMapping
    public BusinessConfigDTO getConfig() {
        return businessConfigService.getConfig();
    }

    @PutMapping
    public BusinessConfigDTO updateConfig(@RequestBody BusinessConfigDTO dto) {
        return businessConfigService.updateConfig(dto);
    }

}