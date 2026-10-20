package com.omnigestion.backend.user;

import com.omnigestion.backend.ForbiddenException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/modules")
public class ModuleConfigController {

    @Autowired
    private ModuleConfigService moduleConfigService;

    @Autowired
    private UserService userService;

    // Any authenticated user: the navbar of every role needs the enabled modules
    @GetMapping
    public List<ModuleConfig> getAllModules() {
        return moduleConfigService.listModules();
    }

    @PutMapping("/{code}")
    public ModuleConfig toggleModule(@PathVariable String code, @RequestParam boolean enabled, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        if (userId == null || !userService.isOwner(userId)) {
            throw new ForbiddenException("Solo el Dueño puede configurar módulos");
        }
        return moduleConfigService.toggleModule(code, enabled);
    }

}
