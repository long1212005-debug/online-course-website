create table enrollments (
    amount float(53),
    course_id bigint not null,
    enrolled_at datetime(6) not null,
    id bigint not null auto_increment,
    teacher_id bigint,
    user_id bigint not null,
    course_title varchar(255),
    image_url varchar(255),
    student_email varchar(255) not null,
    primary key (id)
) engine=InnoDB;
