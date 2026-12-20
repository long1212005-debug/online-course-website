CREATE TABLE checkout_orders (
    reference VARCHAR(64) PRIMARY KEY,
    course_id BIGINT NOT NULL,
    course_title VARCHAR(255) NOT NULL,
    image_url VARCHAR(255),
    student_id BIGINT NOT NULL,
    student_email VARCHAR(255) NOT NULL,
    teacher_id BIGINT NOT NULL,
    teacher_email VARCHAR(255) NOT NULL,
    amount DECIMAL(38,2) NOT NULL,
    paid BIT NOT NULL DEFAULT 0
) ENGINE=InnoDB;
