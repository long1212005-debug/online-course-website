package com.soa.payment_service.controller;

import com.soa.payment_service.config.VNPayConfig;
import com.soa.payment_service.dto.ChartDataDTO;
import com.soa.payment_service.dto.PaymentDTO;
import com.soa.payment_service.dto.RestResponse;
import com.soa.payment_service.entity.CheckoutOrder;
import com.soa.payment_service.entity.TransactionHistory;
import com.soa.payment_service.repository.TransactionRepository;
import com.soa.payment_service.security.UserPrincipal;
import com.soa.payment_service.service.CheckoutService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Collectors;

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
    private CheckoutService checkoutService;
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
        ReflectionTestUtils.setField(paymentController, "internalSecret", "internal-sec");
        ReflectionTestUtils.setField(paymentController, "paymentTestModeEnabled", false);
        ReflectionTestUtils.setField(paymentController, "transactionRepository", transactionRepository);
        ReflectionTestUtils.setField(paymentController, "checkout", checkoutService);
    }

    private CheckoutOrder sampleOrder() {
        CheckoutOrder order = new CheckoutOrder();
        order.setReference("ORD12345");
        order.setCourseId(2L);
        order.setCourseTitle("React");
        order.setStudentId(10L);
        order.setStudentEmail("s@test.com");
        order.setTeacherId(7L);
        order.setAmount(new BigDecimal("100000"));
        order.setImageUrl("/react.png");
        return order;
    }

    @Test
    void createPayment_generatesSignedVnPayUrl() {
        UserPrincipal buyer = UserPrincipal.build(10L, "s@test.com", List.of("ROLE_STUDENT"));
        when(request.getHeader("X-FORWARDED-FOR")).thenReturn("127.0.0.1");
        when(checkoutService.open(2L, buyer)).thenReturn(sampleOrder());

        ResponseEntity<PaymentDTO> res = paymentController.createPayment(request, 2L, buyer);

        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertEquals("OK", res.getBody().getStatus());
        String url = res.getBody().getURL();
        assertTrue(url.startsWith(vnPayConfig.vnp_PayUrl + "?"));
        assertTrue(url.contains("vnp_Amount=10000000"));
        assertTrue(url.contains("vnp_SecureHash="));
    }

    @Test
    void vnpayReturn_invalidSignatureOrFailedCode_redirectsToPaymentFailed() throws Exception {
        Map<String, String> fields = Map.of(
                "vnp_ResponseCode", "24",
                "vnp_TransactionStatus", "24",
                "vnp_TmnCode", "DEMO_TMN",
                "vnp_SecureHash", "invalid"
        );

        paymentController.vnpayReturn(fields, response);

        verify(response).sendRedirect("http://localhost:5173/payment-failed?code=vnpay_failed");
        verify(checkoutService, never()).settle(any(), any());
    }

    @Test
    void vnpayReturn_validSignatureAndSuccessCode_settlesGrantsAccessAndRedirects() throws Exception {
        Map<String, String> fields = new HashMap<>();
        fields.put("vnp_TmnCode", "DEMO_TMN");
        fields.put("vnp_ResponseCode", "00");
        fields.put("vnp_TransactionStatus", "00");
        fields.put("vnp_TxnRef", "ORD12345");
        fields.put("vnp_Amount", "10000000");

        String query = new TreeMap<>(fields).entrySet().stream()
                .map(e -> e.getKey() + "=" + URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8))
                .collect(Collectors.joining("&"));
        fields.put("vnp_SecureHash", vnPayConfig.hmacSHA512(vnPayConfig.secretKey, query));

        CheckoutOrder order = sampleOrder();
        when(checkoutService.settle("ORD12345", new BigDecimal("100000.00"))).thenReturn(order);

        paymentController.vnpayReturn(fields, response);

        verify(restTemplate).postForObject(
                eq("http://enrollment-service:8084/api/v1/enrollments/internal/enroll"),
                any(HttpEntity.class),
                eq(String.class));
        verify(response).sendRedirect("http://localhost:5173/payment-success?courseId=2");
    }

    @Test
    void simulateSuccessfulPayment_whenTestModeDisabled_returns403() {
        UserPrincipal buyer = UserPrincipal.build(10L, "s@test.com", List.of("ROLE_STUDENT"));
        ResponseEntity<RestResponse<Map<String, Object>>> res =
                paymentController.simulateSuccessfulPayment(2L, buyer);

        assertEquals(HttpStatus.FORBIDDEN, res.getStatusCode());
        verify(checkoutService, never()).open(any(), any());
    }

    @Test
    void simulateSuccessfulPayment_whenTestModeEnabled_returns200() {
        ReflectionTestUtils.setField(paymentController, "paymentTestModeEnabled", true);
        UserPrincipal buyer = UserPrincipal.build(10L, "s@test.com", List.of("ROLE_STUDENT"));
        CheckoutOrder order = sampleOrder();
        when(checkoutService.open(2L, buyer)).thenReturn(order);

        ResponseEntity<RestResponse<Map<String, Object>>> res =
                paymentController.simulateSuccessfulPayment(2L, buyer);

        assertEquals(HttpStatus.OK, res.getStatusCode());
        verify(checkoutService).settle("ORD12345", new BigDecimal("100000"));
        verify(restTemplate).postForObject(
                eq("http://enrollment-service:8084/api/v1/enrollments/internal/enroll"),
                any(HttpEntity.class),
                eq(String.class));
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
