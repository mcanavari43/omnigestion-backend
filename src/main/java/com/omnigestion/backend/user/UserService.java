package com.omnigestion.backend.user;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class UserService {
    @Autowired
    private UserRepository userRepository;

    public UserDTO createUser(UserDTO dto, String password) {
        if (userRepository.existsByUsername(dto.getUsername())) {
            throw new IllegalArgumentException("Username already exists");
        }
        User user = new User();
        user.setName(dto.getName());
        user.setUsername(dto.getUsername());
        user.setPasswordHash(password);
        user.setRole("employee");
        user.setActive(true);
        user.setDeleted(false);

        User saved = userRepository.save(user);
        return toDTO(saved);
    }

    public UserDTO login(String username, String password) {
        User user = userRepository.findAll().stream()
                .filter(u -> u.getUsername().equals(username))
                .filter(u -> u.getPasswordHash().equals(password))
                .filter(User::getActive)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Credenciales inválidas"));

        return toDTO(user);
    }

    public UserDTO toggleActive(Long id, boolean active) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        user.setActive(active);
        User saved = userRepository.save(user);
        return toDTO(saved);
    }

    public void deleteUser(Long id, String reason) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        user.setDeleted(true);
        user.setActive(false);
        user.setDeletionReason(reason);
        userRepository.save(user);
    }

    public List<UserDTO> listUsers() {
        return userRepository.findAll().stream()
                .filter(u -> !u.getDeleted())
                .map(this::toDTO)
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
