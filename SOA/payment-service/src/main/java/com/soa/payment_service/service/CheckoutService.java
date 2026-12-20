package com.soa.payment_service.service;

import com.soa.payment_service.entity.CheckoutOrder;
import com.soa.payment_service.entity.TransactionHistory;
import com.soa.payment_service.repository.CheckoutRepository;
import com.soa.payment_service.repository.TransactionRepository;
import com.soa.payment_service.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CheckoutService {
    private final CheckoutRepository orders;
    private final TransactionRepository history;
    private final WalletService wallets;
    private final RestTemplate http;

    @Value("${COURSE_SERVICE_URL:http://localhost:8082}")
    private String courseUrl;

    record Course(Long id, String title, BigDecimal price, String status, Long teacherId,
                  String teacherEmail, String imageUrl) {}

    public CheckoutOrder open(Long courseId, UserPrincipal buyer) {
        Course course = http.getForObject(courseUrl + "/api/v1/courses/{id}", Course.class, courseId);
        if (course == null || !"APPROVED".equals(course.status()) || course.price() == null
                || course.price().signum() <= 0 || course.teacherId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Khóa học chưa mở thanh toán");
        }
        CheckoutOrder order = new CheckoutOrder();
        order.setReference(UUID.randomUUID().toString().replace("-", ""));
        order.setCourseId(course.id());
        order.setCourseTitle(course.title());
        order.setImageUrl(course.imageUrl());
        order.setTeacherId(course.teacherId());
        order.setTeacherEmail(course.teacherEmail());
        order.setStudentId(buyer.getId());
        order.setStudentEmail(buyer.getUsername());
        order.setAmount(course.price());
        return orders.save(order);
    }

    @Transactional
    public CheckoutOrder settle(String reference, BigDecimal amount) {
        CheckoutOrder order = orders.findByReference(reference).orElseThrow();
        if (order.getAmount().compareTo(amount) != 0) throw new IllegalArgumentException("Sai số tiền");
        if (order.isPaid()) return order;

        BigDecimal commission = amount.multiply(new BigDecimal("0.40"));
        TransactionHistory row = new TransactionHistory();
        row.setTransactionId(reference);
        row.setStudentId(order.getStudentId());
        row.setStudentEmail(order.getStudentEmail());
        row.setTeacherId(order.getTeacherId());
        row.setTeacherEmail(order.getTeacherEmail());
        row.setCourseId(order.getCourseId());
        row.setCourseTitle(order.getCourseTitle());
        row.setTotalAmount(amount);
        row.setAdminCommission(commission);
        row.setTeacherReceived(amount.subtract(commission));
        history.save(row);
        wallets.processRevenueShare(order.getTeacherId(), amount, order.getCourseTitle());
        order.setPaid(true);
        return order;
    }
}
