package com.soa.user_service.controller;

import com.soa.user_service.dto.ChartDataDTO;
import com.soa.user_service.dto.UserResponseDTO;
import com.soa.user_service.dto.UserUpdateRequestDTO;
import com.soa.user_service.service.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    @Mock
    private UserService userService;
    @Mock
    private Authentication authentication;

    @InjectMocks
    private UserController userController;

    @Test
    void getAllUsers_returnsList() {
        UserResponseDTO dto = new UserResponseDTO();
        dto.setId(1L);
        when(userService.getAllUsers()).thenReturn(List.of(dto));

        ResponseEntity<List<UserResponseDTO>> res = userController.getAllUsers();

        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertEquals(1, res.getBody().size());
    }

    @Test
    void getUserById_returnsUser() {
        UserResponseDTO dto = new UserResponseDTO();
        dto.setId(5L);
        when(userService.getUserById(5L)).thenReturn(dto);

        ResponseEntity<UserResponseDTO> res = userController.getUserById(5L);

        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertEquals(5L, res.getBody().getId());
    }

    @Test
    void getMyProfile_usesAuthenticationEmail() {
        when(authentication.getName()).thenReturn("me@test.com");
        UserResponseDTO dto = new UserResponseDTO();
        dto.setEmail("me@test.com");
        when(userService.getMyProfile("me@test.com")).thenReturn(dto);

        ResponseEntity<UserResponseDTO> res = userController.getMyProfile(authentication);

        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertEquals("me@test.com", res.getBody().getEmail());
    }

    @Test
    void updateMyProfile_delegatesToService() {
        when(authentication.getName()).thenReturn("me@test.com");
        UserUpdateRequestDTO req = new UserUpdateRequestDTO();
        req.setFullName("New Name");
        UserResponseDTO dto = new UserResponseDTO();
        dto.setFullName("New Name");
        when(userService.updateProfile("me@test.com", req)).thenReturn(dto);

        ResponseEntity<UserResponseDTO> res = userController.updateMyProfile(req, authentication);

        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertEquals("New Name", res.getBody().getFullName());
    }

    @Test
    void deleteUser_returns204NoContent() {
        ResponseEntity<Void> res = userController.deleteUser(3L);

        assertEquals(HttpStatus.NO_CONTENT, res.getStatusCode());
        verify(userService).deleteUser(3L);
    }

    @Test
    void getUserStats_returnsChartData() {
        when(userService.getNewUsersStats()).thenReturn(List.of(new ChartDataDTO("2026-01", 10L)));

        ResponseEntity<List<ChartDataDTO>> res = userController.getUserStats();

        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertEquals(1, res.getBody().size());
    }

    @Test
    void becomeTeacher_success_returns200() {
        when(authentication.getName()).thenReturn("student@test.com");

        ResponseEntity<?> res = userController.becomeTeacher(authentication);

        assertEquals(HttpStatus.OK, res.getStatusCode());
        verify(userService).registerAsTeacher("student@test.com");
    }

    @Test
    void becomeTeacher_alreadyTeacher_returns400() {
        when(authentication.getName()).thenReturn("teacher@test.com");
        doThrow(new RuntimeException("Bạn đã là giáo viên rồi!")).when(userService).registerAsTeacher("teacher@test.com");

        ResponseEntity<?> res = userController.becomeTeacher(authentication);

        assertEquals(HttpStatus.BAD_REQUEST, res.getStatusCode());
        assertEquals("Bạn đã là giáo viên rồi!", res.getBody());
    }
}
