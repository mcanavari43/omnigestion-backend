package com.omnigestion.backend.user;

import com.omnigestion.backend.InvalidCredentialsException;
import com.omnigestion.backend.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class UserService {
    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private UserPermissionRepository userPermissionRepository;

    @Autowired
    private ActionRepository actionRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    public UserDTO createUser(UserDTO dto, String password) {
        if (userRepository.existsByUsername(dto.getUsername())) {
            throw new IllegalArgumentException("Ya existe un usuario con ese nombre de usuario");
        }
        User user = new User();
        user.setName(dto.getName());
        user.setUsername(dto.getUsername());
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setRole("employee");
        user.setActive(true);
        user.setDeleted(false);

        User saved = userRepository.save(user);
        return toDTO(saved);
    }

    public UserDTO login(String username, String password) {
        User user = userRepository.findByUsername(username)
                .filter(u -> !Boolean.TRUE.equals(u.getDeleted()))
                .filter(u -> passwordMatches(u, password))
                .orElseThrow(() -> new InvalidCredentialsException("Credenciales inválidas"));

        // Checked only after the password matches, so the message does not reveal which usernames exist
        if (!Boolean.TRUE.equals(user.getActive())) {
            throw new InvalidCredentialsException("Su usuario se encuentra deshabilitado. Contacte al administrador.");
        }

        UserDTO dto = toDTO(user);
        dto.setToken(jwtUtil.generateToken(user.getId(), user.getUsername()));
        dto.setPermissions(getUserPermissions(user.getId()).stream().map(ActionDTO::getCode).collect(Collectors.toList()));        return dto;
    }

    private boolean passwordMatches(User user, String rawPassword) {
        String stored = user.getPasswordHash();
        if (stored == null || rawPassword == null) {
            return false;
        }
        if (stored.startsWith("$2")) {
            return passwordEncoder.matches(rawPassword, stored);
        }
        // Legacy plain-text password: on a successful match, migrate it to BCrypt
        if (!stored.equals(rawPassword)) {
            return false;
        }
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        userRepository.save(user);
        return true;
    }

    public UserDTO toggleActive(Long id, boolean active) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        if (Boolean.TRUE.equals(user.getDeleted())) {
            throw new IllegalArgumentException("No se puede modificar el estado de un usuario eliminado");
        }

        user.setActive(active);
        User saved = userRepository.save(user);
        return toDTO(saved);
    }

    public void deleteUser(Long id, String reason) {
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Debe indicar el motivo de la eliminación");
        }
        User user = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        user.setDeleted(true);
        user.setActive(false);
        user.setDeletionReason(reason.trim());
        userRepository.save(user);
    }

    public List<UserDTO> listUsers() {
        return userRepository.findAll().stream()
                .filter(u -> !u.getDeleted())
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    public boolean isOwner(Long userId) {
        return userRepository.findById(userId).map(u -> u.getRole().equals("owner")).orElse(false);
    }

    @Transactional
    public void setPermissions(Long userId, List<Long> actionIds) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        List<UserPermission> existing = userPermissionRepository.findByUserId(userId);
        userPermissionRepository.deleteAll(existing);

        for (Long actionId : actionIds) {
            Action action = actionRepository.findById(actionId)
                    .orElseThrow(() -> new IllegalArgumentException("Acción no encontrada"));

            UserPermission permission = new UserPermission();
            permission.setUser(user);
            permission.setAction(action);
            userPermissionRepository.save(permission);
        }
    }

    public boolean hasPermission(Long userId, String actionCode) {
        if (userRepository.findById(userId).map(u -> u.getRole().equals("owner")).orElse(false)) {
            return true;
        }

        return userPermissionRepository.findByUserId(userId).stream()
                .anyMatch(p -> p.getAction().getCode().equals(actionCode));
    }

    public List<ActionDTO> getUserPermissions(Long userId) {
        return userPermissionRepository.findByUserId(userId).stream()
                .map(p -> {
                    ActionDTO dto = new ActionDTO();
                    dto.setId(p.getAction().getId());
                    dto.setCode(p.getAction().getCode());
                    dto.setModule(p.getAction().getModule());
                    dto.setDescription(p.getAction().getDescription());
                    return dto;
                })
                .collect(Collectors.toList());
    }

    private UserDTO toDTO(User user) {
        UserDTO dto = new UserDTO();
        dto.setId(user.getId());
        dto.setName(user.getName());
        dto.setUsername(user.getUsername());
        dto.setRole(user.getRole());
        dto.setActive(user.getActive());
        return dto;
    }
}
