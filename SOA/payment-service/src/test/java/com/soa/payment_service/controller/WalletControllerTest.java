package com.soa.payment_service.controller;

import com.soa.payment_service.dto.WalletDTO;
import com.soa.payment_service.dto.WalletTransactionDTO;
import com.soa.payment_service.security.UserPrincipal;
import com.soa.payment_service.service.WalletService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WalletControllerTest {

    @Mock
    private WalletService walletService;
    @Mock
    private Authentication authentication;

    @InjectMocks
    private WalletController walletController;

    @Test
    void getMyWallet_unauthenticated_returns401() {
        ResponseEntity<?> res = walletController.getMyWallet(null);
        assertEquals(HttpStatus.UNAUTHORIZED, res.getStatusCode());
    }

    @Test
    void getMyWallet_authenticated_returns200() {
        UserPrincipal principal = UserPrincipal.build(10L, "t@test.com", List.of("ROLE_TEACHER"));
        when(authentication.getPrincipal()).thenReturn(principal);
        when(walletService.getMyWallet(10L))
                .thenReturn(new WalletDTO(1L, new BigDecimal("500000"), 10L, LocalDateTime.now()));

        ResponseEntity<?> res = walletController.getMyWallet(authentication);

        assertEquals(HttpStatus.OK, res.getStatusCode());
    }

    @Test
    void getHistory_authenticated_returns200() {
        UserPrincipal principal = UserPrincipal.build(10L, "t@test.com", List.of("ROLE_TEACHER"));
        when(authentication.getPrincipal()).thenReturn(principal);
        when(walletService.getMyHistory(10L)).thenReturn(List.of(
                new WalletTransactionDTO(1L, new BigDecimal("60000"), "Income", "INCOME", LocalDateTime.now())
        ));

        ResponseEntity<?> res = walletController.getHistory(authentication);

        assertEquals(HttpStatus.OK, res.getStatusCode());
    }

    @Test
    void requestWithdraw_serviceThrows_returns400() {
        UserPrincipal principal = UserPrincipal.build(10L, "t@test.com", List.of("ROLE_TEACHER"));
        when(authentication.getPrincipal()).thenReturn(principal);
        doThrow(new RuntimeException("Số dư không đủ"))
                .when(walletService).requestWithdrawal(10L, new BigDecimal("999999"), "VCB");

        ResponseEntity<?> res = walletController.requestWithdraw(authentication, new BigDecimal("999999"), "VCB");

        assertEquals(HttpStatus.BAD_REQUEST, res.getStatusCode());
    }

    @Test
    void approveWithdrawal_success_returns200() {
        ResponseEntity<?> res = walletController.approveWithdrawal(5L);
        assertEquals(HttpStatus.OK, res.getStatusCode());
        verify(walletService).approveWithdrawal(5L);
    }
}
