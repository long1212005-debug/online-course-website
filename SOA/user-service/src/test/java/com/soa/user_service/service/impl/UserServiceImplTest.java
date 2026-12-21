package com.soa.user_service.service.impl;

import com.soa.user_service.dto.ChartDataDTO;
import com.soa.user_service.dto.UserResponseDTO;
import com.soa.user_service.dto.UserUpdateRequestDTO;
import com.soa.user_service.entity.ERole;
import com.soa.user_service.entity.Role;
import com.soa.user_service.entity.User;
import com.soa.user_service.exception.ResourceNotFoundException;
import com.soa.user_service.repository.RoleRepository;
import com.soa.user_service.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private RoleRepository roleRepository;

    @InjectMocks
    private UserServiceImpl userService;

    private User buildUser(Long id, String email, ERole roleName) {
        User u = new User();
        u.setId(id);
        u.setFullName("User " + id);
        u.setEmail(email);
        u.setPhoneNumber("090000000" + id);
        u.setBio("Bio " + id);
        Set<Role> roles = new HashSet<>();
        roles.add(new Role(roleName));
        u.setRoles(roles);
        return u;
    }

    @Test
    void getAllUsers_returnsMappedList() {
        when(userRepository.findAll()).thenReturn(List.of(
                buildUser(1L, "a@test.com", ERole.ROLE_STUDENT),
                buildUser(2L, "b@test.com", ERole.ROLE_TEACHER)
        ));

        List<UserResponseDTO> result = userService.getAllUsers();

        assertEquals(2, result.size());
        assertEquals("a@test.com", result.get(0).getEmail());
        assertTrue(result.get(1).getRoles().contains("ROLE_TEACHER"));
    }

    @Test
    void getUserById_found_returnsDto() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(buildUser(1L, "a@test.com", ERole.ROLE_STUDENT)));

        UserResponseDTO dto = userService.getUserById(1L);

        assertEquals(1L, dto.getId());
        assertEquals("a@test.com", dto.getEmail());
    }

    @Test
    void getUserById_notFound_throwsResourceNotFound() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> userService.getUserById(99L));
    }

    @Test
    void getMyProfile_found_returnsDto() {
        when(userRepository.findByEmail("me@test.com"))
                .thenReturn(Optional.of(buildUser(3L, "me@test.com", ERole.ROLE_STUDENT)));

        UserResponseDTO dto = userService.getMyProfile("me@test.com");

        assertEquals("me@test.com", dto.getEmail());
        assertEquals("User 3", dto.getFullName());
    }

    @Test
    void getMyProfile_notFound_throwsResourceNotFound() {
        when(userRepository.findByEmail("missing@test.com")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> userService.getMyProfile("missing@test.com"));
    }

    @Test
    void updateProfile_updatesOnlyNonNullFields() {
        User existing = buildUser(1L, "me@test.com", ERole.ROLE_STUDENT);
        when(userRepository.findByEmail("me@test.com")).thenReturn(Optional.of(existing));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UserUpdateRequestDTO req = new UserUpdateRequestDTO();
        req.setFullName("Updated Name");
        req.setBio("New Bio");
        // phoneNumber intentionally null -> should keep old value

        UserResponseDTO updated = userService.updateProfile("me@test.com", req);

        assertEquals("Updated Name", updated.getFullName());
        assertEquals("New Bio", updated.getBio());
        assertEquals("0900000001", updated.getPhoneNumber());
    }

    @Test
    void deleteUser_exists_deletesById() {
        when(userRepository.existsById(1L)).thenReturn(true);

        userService.deleteUser(1L);

        verify(userRepository).deleteById(1L);
    }

    @Test
    void deleteUser_notExists_throwsResourceNotFound() {
        when(userRepository.existsById(99L)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class, () -> userService.deleteUser(99L));
        verify(userRepository, never()).deleteById(any());
    }

    @Test
    void getNewUsersStats_mapsObjectArrayToChartData() {
        List<Object[]> rows = List.of(
                new Object[]{"2026-01", 12L},
                new Object[]{"2026-02", 25}
        );
        when(userRepository.getNewUsersPerMonth()).thenReturn(rows);

        List<ChartDataDTO> stats = userService.getNewUsersStats();

        assertEquals(2, stats.size());
        assertEquals("2026-01", stats.get(0).getLabel());
        assertEquals(12L, stats.get(0).getValue());
        assertEquals("2026-02", stats.get(1).getLabel());
        assertEquals(25L, stats.get(1).getValue());
    }

    @Test
    void registerAsTeacher_success_addsTeacherRole() {
        User student = buildUser(1L, "student@test.com", ERole.ROLE_STUDENT);
        Role teacherRole = new Role(ERole.ROLE_TEACHER);

        when(userRepository.findByEmail("student@test.com")).thenReturn(Optional.of(student));
        when(roleRepository.findByName(ERole.ROLE_TEACHER)).thenReturn(Optional.of(teacherRole));

        userService.registerAsTeacher("student@test.com");

        assertTrue(student.getRoles().stream().anyMatch(r -> r.getName() == ERole.ROLE_TEACHER));
        verify(userRepository).save(student);
    }

    @Test
    void registerAsTeacher_alreadyTeacher_throwsRuntimeException() {
        User teacher = buildUser(2L, "teacher@test.com", ERole.ROLE_TEACHER);
        when(userRepository.findByEmail("teacher@test.com")).thenReturn(Optional.of(teacher));
        when(roleRepository.findByName(ERole.ROLE_TEACHER)).thenReturn(Optional.of(new Role(ERole.ROLE_TEACHER)));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> userService.registerAsTeacher("teacher@test.com"));
        assertTrue(ex.getMessage().contains("giáo viên"));
        verify(userRepository, never()).save(any());
    }
}
