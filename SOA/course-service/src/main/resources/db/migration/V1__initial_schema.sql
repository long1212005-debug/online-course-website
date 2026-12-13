create table banners (
    is_active bit,
    id bigint not null auto_increment,
    button_link varchar(255),
    button_text varchar(255),
    image_url varchar(255),
    subtitle varchar(255),
    title varchar(255),
    primary key (id)
) engine=InnoDB;

create table courses (
    price decimal(38,2),
    student_count integer,
    created_at datetime(6),
    id bigint not null auto_increment,
    teacher_id bigint,
    image_url varchar(255),
    teacher_email varchar(255),
    title varchar(255),
    description TEXT,
    status enum ('PENDING','APPROVED','REJECTED'),
    primary key (id)
) engine=InnoDB;

create table exercise_submissions (
    score float(53),
    exercise_id bigint not null,
    id bigint not null auto_increment,
    submitted_at datetime(6),
    answer_file_url varchar(255),
    student_email varchar(255) not null,
    answer_text TEXT,
    teacher_feedback TEXT,
    primary key (id)
) engine=InnoDB;

create table exercises (
    is_free bit,
    id bigint not null auto_increment,
    section_id bigint,
    video_id bigint,
    question_url varchar(255),
    title varchar(255),
    description TEXT,
    type enum ('VOCABULARY','GRAMMAR','LISTENING','SPEAKING','READING','WRITING'),
    primary key (id)
) engine=InnoDB;

create table sections (
    order_index integer,
    course_id bigint,
    id bigint not null auto_increment,
    title varchar(255),
    primary key (id)
) engine=InnoDB;

create table user_lesson_progress (
    is_completed bit,
    completed_at datetime(6),
    id bigint not null auto_increment,
    user_id bigint not null,
    video_id bigint not null,
    primary key (id)
) engine=InnoDB;

create table videos (
    duration_in_seconds integer,
    order_index integer,
    course_id bigint,
    id bigint not null auto_increment,
    section_id bigint,
    status varchar(255),
    title varchar(255),
    video_url varchar(255),
    primary key (id)
) engine=InnoDB;

alter table user_lesson_progress
   add constraint UK6js8l6l50g7ddxcc8id44mnt5 unique (user_id, video_id);

alter table exercise_submissions
   add constraint FKc2q8c0rhcoj3qtcamvgcp29r2
   foreign key (exercise_id)
   references exercises (id);

alter table exercises
   add constraint FKumk7jfgj6rorv1847tbmqcot
   foreign key (section_id)
   references sections (id);

alter table exercises
   add constraint FKaphv8qca9xcm1gdxkbitqkh25
   foreign key (video_id)
   references videos (id);

alter table sections
   add constraint FK7ty9cevpq04d90ohtso1q8312
   foreign key (course_id)
   references courses (id);

alter table videos
   add constraint FKrccvc1a5qx2dqsyienwhuk66j
   foreign key (course_id)
   references courses (id);

alter table videos
   add constraint FK5pbmp2i4a97q92m4uo9b5v1iu
   foreign key (section_id)
   references sections (id);
