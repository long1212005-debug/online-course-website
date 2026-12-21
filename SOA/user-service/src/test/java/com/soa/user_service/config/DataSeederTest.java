package com.soa.user_service.config;

import com.soa.user_service.entity.ERole;
import com.soa.user_service.entity.Role;
import com.soa.user_service.entity.User;
import com.soa.user_service.repository.RoleRepository;
import com.soa.user_service.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DataSeederTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private DataSeeder dataSeeder;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(dataSeeder, "adminEmail", "admin@gmail.com");
        ReflectionTestUtils.setField(dataSeeder, "adminPassword", "123456");
    }

    @Test
    void run_whenEmptyDatabase_seedsRolesAndAdmin() throws Exception {
        Role adminRole = new Role(ERole.ROLE_ADMIN);
        when(roleRepository.findByName(ERole.ROLE_STUDENT)).thenReturn(Optional.empty());
        when(roleRepository.findByName(ERole.ROLE_TEACHER)).thenReturn(Optional.empty());
        when(roleRepository.findByName(ERole.ROLE_ADMIN))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(adminRole));
        when(userRepository.existsByEmail("admin@gmail.com")).thenReturn(false);
        when(passwordEncoder.encode("123456")).thenReturn("encoded-123456");

        dataSeeder.run();

        verify(roleRepository, times(3)).save(any(Role.class));
        verify(userRepository).save(any(User.class));
    }

    @Test
    void run_whenAlreadySeeded_doesNotDuplicate() throws Exception {
        when(roleRepository.findByName(ERole.ROLE_STUDENT)).thenReturn(Optional.of(new Role(ERole.ROLE_STUDENT)));
        when(roleRepository.findByName(ERole.ROLE_TEACHER)).thenReturn(Optional.of(new Role(ERole.ROLE_TEACHER)));
        when(roleRepository.findByName(ERole.ROLE_ADMIN)).thenReturn(Optional.of(new Role(ERole.ROLE_ADMIN)));
        when(userRepository.existsByEmail("admin@gmail.com")).thenReturn(true);

        dataSeeder.run();

        verify(roleRepository, never()).save(any());
        verify(userRepository, never()).save(any());
    }
}
