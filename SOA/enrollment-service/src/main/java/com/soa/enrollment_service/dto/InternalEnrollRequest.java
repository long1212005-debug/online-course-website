package com.soa.enrollment_service.dto;

public class InternalEnrollRequest {

    private Long studentId;
    private Double amount;
    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }
    public Double getAmount() { return amount; }
    public void setAmount(Double amount) { this.amount = amount; }

    private Long courseId;
    private String courseTitle;
    private String studentEmail;
    private String imageUrl;

    // 🔥 MỚI THÊM: ID giáo viên (để lưu vào Enrollment)
    private Long teacherId;

    public Long getCourseId() {
        return courseId;
    }

    public void setCourseId(Long courseId) {
        this.courseId = courseId;
    }

    public String getCourseTitle() {
        return courseTitle;
    }

    public void setCourseTitle(String courseTitle) {
        this.courseTitle = courseTitle;
    }

    public String getStudentEmail() {
        return studentEmail;
    }

    public void setStudentEmail(String studentEmail) {
        this.studentEmail = studentEmail;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    // 🔥 Getter & Setter cho TeacherId
    public Long getTeacherId() {
        return teacherId;
    }

    public void setTeacherId(Long teacherId) {
        this.teacherId = teacherId;
    }
}
