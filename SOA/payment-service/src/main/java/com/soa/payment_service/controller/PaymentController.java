package com.soa.payment_service.controller;

import java.util.Locale;
import com.soa.payment_service.config.VNPayConfig;
import com.soa.payment_service.dto.ChartDataDTO;
import com.soa.payment_service.dto.PaymentDTO;
import com.soa.payment_service.dto.RestResponse;
import com.soa.payment_service.entity.TransactionHistory;
import com.soa.payment_service.repository.TransactionRepository;
import com.soa.payment_service.service.CheckoutService;
import com.soa.payment_service.entity.CheckoutOrder;
import com.soa.payment_service.security.UserPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import java.security.MessageDigest;
import java.util.TreeMap;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.ZonedDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private static final Logger logger = LoggerFactory.getLogger(PaymentController.class);

    private final VNPayConfig vnPayConfig;
    private final RestTemplate restTemplate;

    @Value("${app.frontend.url:http://localhost:5173}")
    private String frontendUrl;

    @Value("${service.enrollment.url:http://localhost:8084}")
    private String enrollmentServiceUrl;

    @Value("${INTERNAL_SECRET}")
    private String internalSecret;

    @Value("${payment.test-mode.enabled:false}")
    private boolean paymentTestModeEnabled;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private CheckoutService checkout;

    public PaymentController(VNPayConfig vnPayConfig, RestTemplate restTemplate) {
        this.vnPayConfig = vnPayConfig;
        this.restTemplate = restTemplate;
    }

    @GetMapping("/create_payment")
    public ResponseEntity<PaymentDTO> createPayment(
            HttpServletRequest req,
            @RequestParam Long courseId, @AuthenticationPrincipal UserPrincipal buyer) {
        if (vnPayConfig.secretKey.isBlank() || vnPayConfig.vnp_TmnCode.isBlank()) {
            return ResponseEntity.status(503).build();
        }
        CheckoutOrder order = checkout.open(courseId, buyer);
        long amountVal = order.getAmount().movePointRight(2).longValueExact();

        Map<String, String> vnpParams = new HashMap<>();
        vnpParams.put("vnp_Version", vnPayConfig.vnp_Version);
        vnpParams.put("vnp_Command", vnPayConfig.vnp_Command);
        vnpParams.put("vnp_TmnCode", vnPayConfig.vnp_TmnCode);
        vnpParams.put("vnp_Amount", String.valueOf(amountVal));
        vnpParams.put("vnp_CurrCode", "VND");
        vnpParams.put("vnp_BankCode", "NCB");
        vnpParams.put("vnp_TxnRef", order.getReference());
        vnpParams.put("vnp_OrderInfo", "Thanh toan khoa hoc " + courseId);
        vnpParams.put("vnp_OrderType", vnPayConfig.orderType);
        vnpParams.put("vnp_Locale", "vn");
        vnpParams.put("vnp_IpAddr", vnPayConfig.getIpAddress(req));

        vnpParams.put("vnp_ReturnUrl", vnPayConfig.vnp_ReturnUrl);
        ZonedDateTime now = ZonedDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh"));
        DateTimeFormatter format = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
        vnpParams.put("vnp_CreateDate", format.format(now));
        vnpParams.put("vnp_ExpireDate", format.format(now.plusMinutes(15)));
        String query = signedFields(vnpParams);
        String paymentUrl = vnPayConfig.vnp_PayUrl + "?" + query + "&vnp_SecureHash="
                + vnPayConfig.hmacSHA512(vnPayConfig.secretKey, query);

        PaymentDTO paymentDTO = new PaymentDTO();
        paymentDTO.setStatus("OK");
        paymentDTO.setMessage("Successfully");
        paymentDTO.setURL(paymentUrl);
        return ResponseEntity.ok(paymentDTO);
    }

    private String signedFields(Map<String, String> fields) {
        return new TreeMap<>(fields).entrySet().stream()
                .filter(e -> e.getKey().startsWith("vnp_") && !e.getValue().isEmpty())
                .filter(e -> !e.getKey().equals("vnp_SecureHash") && !e.getKey().equals("vnp_SecureHashType"))
                .map(e -> e.getKey() + "=" + URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8))
                .collect(Collectors.joining("&"));
    }

    @GetMapping("/vnpay-return")
    public void vnpayReturn(@RequestParam Map<String, String> fields, HttpServletResponse response) throws IOException {
        String received = fields.getOrDefault("vnp_SecureHash", "");
        String expected = vnPayConfig.secretKey.isBlank() ? "" : vnPayConfig.hmacSHA512(vnPayConfig.secretKey, signedFields(fields));
        if (expected.isEmpty() || !MessageDigest.isEqual(expected.getBytes(StandardCharsets.US_ASCII),
                received.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.US_ASCII))
                || !vnPayConfig.vnp_TmnCode.equals(fields.get("vnp_TmnCode"))
                || !"00".equals(fields.get("vnp_ResponseCode")) || !"00".equals(fields.get("vnp_TransactionStatus"))) {
            response.sendRedirect(frontendUrl + "/payment-failed?code=vnpay_failed");
            return;
        }
        try {
            CheckoutOrder order = checkout.settle(fields.get("vnp_TxnRef"), new BigDecimal(fields.get("vnp_Amount")).movePointLeft(2));
            grantAccess(order);
            response.sendRedirect(frontendUrl + "/payment-success?courseId=" + order.getCourseId());
        } catch (Exception e) {
            logger.error("Không thể hoàn tất giao dịch VNPay", e);
            response.sendRedirect(frontendUrl + "/payment-failed?code=vnpay_processing_failed");
        }
    }

    @PostMapping("/test/success")
    public ResponseEntity<RestResponse<Map<String, Object>>> simulateSuccessfulPayment(
            @RequestParam Long courseId, @AuthenticationPrincipal UserPrincipal buyer) {
        if (!paymentTestModeEnabled) return ResponseEntity.status(403).build();
        CheckoutOrder order = checkout.open(courseId, buyer);
        checkout.settle(order.getReference(), order.getAmount());
        grantAccess(order);
        return ResponseEntity.ok(RestResponse.success(Map.of("transactionId", order.getReference(),
                "courseId", courseId, "amount", order.getAmount()), "Giao dịch thử nghiệm thành công"));
    }

    private void grantAccess(CheckoutOrder order) {
        String enrollmentUrl = enrollmentServiceUrl + "/api/v1/enrollments/internal/enroll";
        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("courseId", order.getCourseId());
        requestBody.put("courseTitle", order.getCourseTitle());
        requestBody.put("studentId", order.getStudentId());
        requestBody.put("studentEmail", order.getStudentEmail());
        requestBody.put("teacherId", order.getTeacherId());
        requestBody.put("amount", order.getAmount());
        requestBody.put("imageUrl", order.getImageUrl());
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-Internal-Secret", internalSecret);

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);
        restTemplate.postForObject(enrollmentUrl, entity, String.class);
    }

    @GetMapping("/history")
    public ResponseEntity<List<TransactionHistory>> getAllTransactions() {
        List<TransactionHistory> list = transactionRepository.findAll();
        list.sort((a, b) -> b.getId().compareTo(a.getId()));
        return ResponseEntity.ok(list);
    }

    @GetMapping("/stats/monthly-revenue")
    public ResponseEntity<RestResponse<List<ChartDataDTO>>> getMonthlyRevenue() {
        List<ChartDataDTO> stats = transactionRepository.getMonthlyRevenue();
        return ResponseEntity.ok(RestResponse.success(stats, "Lay doanh thu thang thanh cong"));
    }

    @GetMapping("/stats/dashboard")
    public ResponseEntity<RestResponse<Map<String, Object>>> getDashboardStats() {
        Map<String, Object> data = new HashMap<>();

        List<ChartDataDTO> dailyRevenue = transactionRepository.getDailyRevenue();
        List<ChartDataDTO> topCourses = transactionRepository.getTopSellingCourses()
                .stream().limit(5).collect(Collectors.toList());
        List<TransactionHistory> recentTransactions = transactionRepository.findTop5ByOrderByCreatedAtDesc();

        BigDecimal totalRevenue = dailyRevenue.stream()
                .map(ChartDataDTO::getValue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        data.put("revenueChart", dailyRevenue);
        data.put("topCourses", topCourses);
        data.put("recentTransactions", recentTransactions);
        data.put("totalRevenue", totalRevenue);

        return ResponseEntity.ok(RestResponse.success(data, "Lay Dashboard thanh cong"));
    }
}
