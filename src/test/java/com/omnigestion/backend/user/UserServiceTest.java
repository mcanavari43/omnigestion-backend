package com.omnigestion.backend.user;

import com.omnigestion.backend.InvalidCredentialsException;
import com.omnigestion.backend.JwtUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.ArrayList;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private UserPermissionRepository userPermissionRepository;
    @Mock
    private ActionRepository actionRepository;
    @Mock
    private JwtUtil jwtUtil;
    @Spy
    private PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @InjectMocks
    private UserService userService;

    @Test
    void ownerShouldHaveAccessWithoutExplicitPermissions() {
        // Arrange
        User owner = new User();
        owner.setId(1L);
        owner.setRole("owner");
        when(userRepository.findById(1L)).thenReturn(Optional.of(owner));

        // Act
        boolean result = userService.hasPermission(1L, "expense.create");

        // Assert
        assertTrue(result);
    }

    @Test
    void employeeWithoutPermissionShouldBeDenied() {
        // Arrange
        User employee = new User();
        employee.setId(2L);
        employee.setRole("employee");
        when(userRepository.findById(2L)).thenReturn(Optional.of(employee));
        when(userPermissionRepository.findByUserId(2L)).thenReturn(new ArrayList<>());

        // Act
        boolean result = userService.hasPermission(2L, "expense.create");

        // Assert
        assertFalse(result);
    }

    @Test
    void createUserShouldStoreBcryptHash() {
        // Arrange
        UserDTO dto = new UserDTO();
        dto.setName("Test User");
        dto.setUsername("test.user");
        when(userRepository.existsByUsername("test.user")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        userService.createUser(dto, "secret123");

        // Assert
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        String storedHash = captor.getValue().getPasswordHash();
        assertNotEquals("secret123", storedHash);
        assertTrue(passwordEncoder.matches("secret123", storedHash));
    }

    @Test
    void loginShouldSucceedWithBcryptPassword() {
        // Arrange
        User user = activeUser(passwordEncoder.encode("secret123"));
        when(userRepository.findByUsername("test.user")).thenReturn(Optional.of(user));
        when(jwtUtil.generateToken(3L, "test.user")).thenReturn("token");

        // Act
        UserDTO result = userService.login("test.user", "secret123");

        // Assert
        assertEquals("token", result.getToken());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void loginShouldFailWithWrongPassword() {
        // Arrange
        User user = activeUser(passwordEncoder.encode("secret123"));
        when(userRepository.findByUsername("test.user")).thenReturn(Optional.of(user));

        // Act
        InvalidCredentialsException ex = assertThrows(InvalidCredentialsException.class,
                () -> userService.login("test.user", "wrong"));

        // Assert
        assertEquals("Credenciales inválidas", ex.getMessage());
    }

    @Test
    void loginWithLegacyPlainPasswordShouldSucceedAndRehash() {
        // Arrange
        User user = activeUser("legacy123");
        when(userRepository.findByUsername("test.user")).thenReturn(Optional.of(user));
        when(jwtUtil.generateToken(3L, "test.user")).thenReturn("token");

        // Act
        UserDTO result = userService.login("test.user", "legacy123");

        // Assert
        assertEquals("token", result.getToken());
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        String storedHash = captor.getValue().getPasswordHash();
        assertTrue(storedHash.startsWith("$2"));
        assertTrue(passwordEncoder.matches("legacy123", storedHash));
    }

    @Test
    void loginOfInactiveUserWithCorrectPasswordShouldShowDisabledMessage() {
        // Arrange
        User user = activeUser(passwordEncoder.encode("secret123"));
        user.setActive(false);
        when(userRepository.findByUsername("test.user")).thenReturn(Optional.of(user));

        // Act
        InvalidCredentialsException ex = assertThrows(InvalidCredentialsException.class,
                () -> userService.login("test.user", "secret123"));

        // Assert
        assertEquals("Su usuario se encuentra deshabilitado. Contacte al administrador.", ex.getMessage());
    }

    @Test
    void loginOfInactiveUserWithWrongPasswordShouldFailWithGenericMessage() {
        // Arrange
        User user = activeUser(passwordEncoder.encode("secret123"));
        user.setActive(false);
        when(userRepository.findByUsername("test.user")).thenReturn(Optional.of(user));

        // Act
        InvalidCredentialsException ex = assertThrows(InvalidCredentialsException.class,
                () -> userService.login("test.user", "wrong"));

        // Assert
        assertEquals("Credenciales inválidas", ex.getMessage());
    }

    @Test
    void loginShouldFailForDeletedUser() {
        // Arrange
        User user = activeUser(passwordEncoder.encode("secret123"));
        user.setDeleted(true);
        when(userRepository.findByUsername("test.user")).thenReturn(Optional.of(user));

        // Act
        InvalidCredentialsException ex = assertThrows(InvalidCredentialsException.class,
                () -> userService.login("test.user", "secret123"));

        // Assert
        assertEquals("Credenciales inválidas", ex.getMessage());
    }

    @Test
    void toggleActiveShouldFailForDeletedUser() {
        // Arrange
        User user = activeUser(passwordEncoder.encode("secret123"));
        user.setActive(false);
        user.setDeleted(true);
        when(userRepository.findById(3L)).thenReturn(Optional.of(user));

        // Act
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> userService.toggleActive(3L, true));

        // Assert
        assertEquals("No se puede modificar el estado de un usuario eliminado", ex.getMessage());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void toggleActiveShouldReactivateInactiveUser() {
        // Arrange
        User user = activeUser(passwordEncoder.encode("secret123"));
        user.setActive(false);
        when(userRepository.findById(3L)).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        UserDTO result = userService.toggleActive(3L, true);

        // Assert
        assertTrue(result.getActive());
        assertTrue(user.getActive());
    }

    private User activeUser(String passwordHash) {
        User user = new User();
        user.setId(3L);
        user.setUsername("test.user");
        user.setPasswordHash(passwordHash);
        user.setRole("employee");
        user.setActive(true);
        user.setDeleted(false);
        return user;
    }

    @Test
    void duplicateUsernameShouldBeRejected() {
        // Arrange
        UserDTO dto = new UserDTO();
        dto.setUsername("test.user");
        when(userRepository.existsByUsername("test.user")).thenReturn(true);

        // Act
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> userService.createUser(dto, "secret"));

        // Assert
        assertEquals("Ya existe un usuario con ese nombre de usuario", ex.getMessage());
        verify(userRepository, never()).save(any());
    }

    @Test
    void deleteWithReasonShouldMarkUserDeleted() {
        // Arrange
        User user = new User();
        user.setId(2L);
        user.setActive(true);
        user.setDeleted(false);
        when(userRepository.findById(2L)).thenReturn(Optional.of(user));

        // Act
        userService.deleteUser(2L, "Ya no trabaja en el negocio");

        // Assert
        verify(userRepository).save(user);
        assertTrue(user.getDeleted());
        assertFalse(user.getActive());
        assertEquals("Ya no trabaja en el negocio", user.getDeletionReason());
    }

    @Test
    void deleteWithBlankReasonShouldFail() {
        // Act
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> userService.deleteUser(2L, " "));

        // Assert
        assertEquals("Debe indicar el motivo de la eliminación", ex.getMessage());
        verify(userRepository, never()).save(any());
    }

}