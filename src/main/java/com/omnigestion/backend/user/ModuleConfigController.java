package com.omnigestion.backend.user;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/modules")
public class ModuleConfigController {

    @Autowired
    private ModuleConfigService moduleConfigService;

    @GetMapping
    public List<ModuleConfig> getAllModules() {
        return moduleConfigService.listModules();
    }

    @PutMapping("/{code}")
    public ModuleConfig toggleModule(@PathVariable String code, @RequestParam boolean enabled) {
        return moduleConfigService.toggleModule(code, enabled);
    }

}