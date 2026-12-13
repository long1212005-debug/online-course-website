package com.soa.payment_service.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;

@Entity
@Table(name = "checkout_orders")
@Getter
@Setter
public class CheckoutOrder {
    @Id private String reference;
    private Long courseId;
    private String courseTitle;
    private String imageUrl;
    private Long studentId;
    private String studentEmail;
    private Long teacherId;
    private String teacherEmail;
    private BigDecimal amount;
    private boolean paid;
}
