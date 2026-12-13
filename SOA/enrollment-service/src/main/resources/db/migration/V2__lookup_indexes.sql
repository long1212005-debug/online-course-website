ALTER TABLE enrollments ADD CONSTRAINT uq_enrollment_student_course UNIQUE (student_email, course_id);
