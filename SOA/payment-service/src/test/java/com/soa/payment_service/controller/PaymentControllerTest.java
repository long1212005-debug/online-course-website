package com.soa.payment_service.controller;

import com.soa.payment_service.config.VNPayConfig;
import com.soa.payment_service.dto.ChartDataDTO;
import com.soa.payment_service.dto.PaymentDTO;
import com.soa.payment_service.dto.RestResponse;
import com.soa.payment_service.entity.TransactionHistory;
import com.soa.payment_service.repository.TransactionRepository;
import com.soa.payment_service.service.WalletService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentControllerTest {

    @Mock
    private RestTemplate restTemplate;
    @Mock
    private TransactionRepository transactionRepository;
    @Mock
    private WalletService walletService;
    @Mock
    private HttpServletRequest request;
    @Mock
    private HttpServletResponse response;

    private VNPayConfig vnPayConfig;
    private PaymentController paymentController;

    @BeforeEach
    void setUp() {
        vnPayConfig = new VNPayConfig();
        vnPayConfig.vnp_PayUrl = "https://sandbox.vnpayment.vn/paymentv2/vpcpay.html";
        vnPayConfig.vnp_ReturnUrl = "http://localhost:8080/api/v1/payments/vnpay-return";
        vnPayConfig.vnp_TmnCode = "DEMO_TMN";
        vnPayConfig.secretKey = "TEST_VNPAY_SECRET_KEY_1234567890";
        vnPayConfig.vnp_Version = "2.1.0";
        vnPayConfig.vnp_Command = "pay";
        vnPayConfig.orderType = "other";

        paymentController = new PaymentController(vnPayConfig, restTemplate);
        ReflectionTestUtils.setField(paymentController, "frontendUrl", "http://localhost:5173");
        ReflectionTestUtils.setField(paymentController, "enrollmentServiceUrl", "http://enrollment-service:8084");
        ReflectionTestUtils.setField(paymentController, "paymentTestModeEnabled", false);
        ReflectionTestUtils.setField(paymentController, "transactionRepository", transactionRepository);
        ReflectionTestUtils.setField(paymentController, "walletService", walletService);
    }

    @Test
    void createPayment_generatesSignedVnPayUrl() throws Exception {
        when(request.getHeader("X-FORWARDED-FOR")).thenReturn("127.0.0.1");

        ResponseEntity<PaymentDTO> res = paymentController.createPayment(
                request, 200000L, 1L, "Spring Boot", "s@test.com", "t@test.com", 5L);

        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertEquals("OK", res.getBody().getStatus());
        String url = res.getBody().getURL();
        assertTrue(url.startsWith(vnPayConfig.vnp_PayUrl + "?"));
        assertTrue(url.contains("vnp_Amount=20000000"));
        assertTrue(url.contains("vnp_SecureHash="));
    }

    @Test
    void vnpayReturn_failedCode_redirectsToPaymentFailed() throws Exception {
        paymentController.vnpayReturn("24", "10000000", "TXN1", 1L, "Java", "s@test.com", "t@test.com", 5L, response);

        verify(response).sendRedirect("http://localhost:5173/payment-failed?code=vnpay_failed");
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void vnpayReturn_successCode_saves40_60SplitCreditsWalletCallsEnrollmentAndRedirects() throws Exception {
        paymentController.vnpayReturn("00", "10000000", "TXN99", 2L, "React", "s@test.com", "t@test.com", 7L, response);

        ArgumentCaptor<TransactionHistory> captor = ArgumentCaptor.forClass(TransactionHistory.class);
        verify(transactionRepository).save(captor.capture());
        TransactionHistory saved = captor.getValue();
        assertEquals(0, new BigDecimal("100000").compareTo(saved.getTotalAmount()));
        assertEquals(0, new BigDecimal("40000").compareTo(saved.getAdminCommission()));
        assertEquals(0, new BigDecimal("60000").compareTo(saved.getTeacherReceived()));

        verify(walletService).processRevenueShare(eq(7L), eq(new BigDecimal("100000")), eq("React"));
        verify(restTemplate).postForObject(
                eq("http://enrollment-service:8084/api/v1/enrollments/internal/enroll"),
                any(HttpEntity.class),
                eq(String.class));
        verify(response).sendRedirect("http://localhost:5173/payment-success?courseId=2");
    }

    @Test
    void simulateSuccessfulPayment_whenTestModeDisabled_returns403() {
        ResponseEntity<RestResponse<Map<String, Object>>> res = paymentController.simulateSuccessfulPayment(
                new BigDecimal("100000"), 1L, "Java", "s@test.com", "t@test.com", 5L);

        assertEquals(HttpStatus.FORBIDDEN, res.getStatusCode());
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void simulateSuccessfulPayment_whenTestModeEnabled_returns200AndProcessesPayment() {
        ReflectionTestUtils.setField(paymentController, "paymentTestModeEnabled", true);

        ResponseEntity<RestResponse<Map<String, Object>>> res = paymentController.simulateSuccessfulPayment(
                new BigDecimal("100000"), 1L, "Java", "s@test.com", "t@test.com", 5L);

        assertEquals(HttpStatus.OK, res.getStatusCode());
        verify(transactionRepository).save(any(TransactionHistory.class));
        verify(walletService).processRevenueShare(eq(5L), eq(new BigDecimal("100000")), eq("Java"));
    }

    @Test
    void getAllTransactions_sortsByIdDescending() {
        TransactionHistory t1 = new TransactionHistory();
        t1.setId(1L);
        TransactionHistory t2 = new TransactionHistory();
        t2.setId(5L);
        when(transactionRepository.findAll()).thenReturn(new ArrayList<>(List.of(t1, t2)));

        ResponseEntity<List<TransactionHistory>> res = paymentController.getAllTransactions();

        assertEquals(5L, res.getBody().get(0).getId());
        assertEquals(1L, res.getBody().get(1).getId());
    }

    @Test
    void getDashboardStats_calculatesTotalRevenue() {
        when(transactionRepository.getDailyRevenue()).thenReturn(List.of(
                new ChartDataDTO("2026-01-01", new BigDecimal("100000")),
                new ChartDataDTO("2026-01-02", new BigDecimal("250000"))
        ));
        when(transactionRepository.getTopSellingCourses()).thenReturn(List.of(new ChartDataDTO("Java", 10L)));
        when(transactionRepository.findTop5ByOrderByCreatedAtDesc()).thenReturn(List.of());

        ResponseEntity<RestResponse<Map<String, Object>>> res = paymentController.getDashboardStats();

        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertEquals(0, new BigDecimal("350000").compareTo((BigDecimal) res.getBody().getData().get("totalRevenue")));
    }
}
