package com.omnigestion.backend.user;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class UserController {
    @Autowired
    private UserService userService;

    @GetMapping
    public List<UserDTO> getAllUsers() {
        return userService.listUsers();
    }

    @PostMapping
    public UserDTO createUser(@RequestBody Map<String, String> request) {
        UserDTO dto = new UserDTO();
        dto.setName(request.get("name"));
        dto.setUsername(request.get("username"));
        return userService.createUser(dto, request.get("password"));
    }

    @PostMapping("/login")
    public UserDTO login(@RequestBody Map<String, String> request) {
        return userService.login(request.get("username"), request.get("password"));
    }

    @PutMapping("/{id}/status")
    public UserDTO toggleActive(@PathVariable Long id, @RequestParam boolean active) {
        return userService.toggleActive(id, active);
    }

    @PutMapping("/{id}/permissions")
    public void setPermissions(@PathVariable Long id, @RequestBody List<Long> actionIds) {
        userService.setPermissions(id, actionIds);
    }

    @GetMapping("/{id}/permissions")
    public List<ActionDTO> getPermissions(@PathVariable Long id) {
        return userService.getUserPermissions(id);
    }

    @DeleteMapping("/{id}")
    public void deleteUser(@PathVariable Long id, @RequestParam String reason) {
        userService.deleteUser(id, reason);
    }

}
