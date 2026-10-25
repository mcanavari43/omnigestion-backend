package com.omnigestion.backend.user;

import com.omnigestion.backend.ForbiddenException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class UserController {
    @Autowired
    private UserService userService;

    private Long requireOwner(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        if (userId == null || !userService.isOwner(userId)) {
            throw new ForbiddenException("Solo el Dueño puede gestionar usuarios");
        }
        return userId;
    }

    @GetMapping
    public List<UserDTO> getAllUsers(HttpServletRequest request) {
        requireOwner(request);
        return userService.listUsers();
    }

    @PostMapping
    public UserDTO createUser(@RequestBody Map<String, String> body, HttpServletRequest request) {
        requireOwner(request);
        UserDTO dto = new UserDTO();
        dto.setName(body.get("name"));
        dto.setUsername(body.get("username"));
        return userService.createUser(dto, body.get("password"));
    }

    @PostMapping("/login")
    public UserDTO login(@RequestBody Map<String, String> request) {
        return userService.login(request.get("username"), request.get("password"));
    }

    @PutMapping("/{id}/status")
    public UserDTO toggleActive(@PathVariable Long id, @RequestParam boolean active, HttpServletRequest request) {
        Long callerId = requireOwner(request);
        if (!active && id.equals(callerId)) {
            throw new IllegalArgumentException("No puede desactivar su propio usuario");
        }
        return userService.toggleActive(id, active);
    }

    @PutMapping("/{id}/permissions")
    public void setPermissions(@PathVariable Long id, @RequestBody List<Long> actionIds, HttpServletRequest request) {
        requireOwner(request);
        userService.setPermissions(id, actionIds);
    }

    @GetMapping("/{id}/permissions")
    public List<ActionDTO> getPermissions(@PathVariable Long id, HttpServletRequest request) {
        requireOwner(request);
        return userService.getUserPermissions(id);
    }

    @DeleteMapping("/{id}")
    public void deleteUser(@PathVariable Long id, @RequestParam(required = false) String reason, HttpServletRequest request) {
        Long callerId = requireOwner(request);
        if (id.equals(callerId)) {
            throw new IllegalArgumentException("No puede eliminar su propio usuario");
        }
        userService.deleteUser(id, reason);
    }

}