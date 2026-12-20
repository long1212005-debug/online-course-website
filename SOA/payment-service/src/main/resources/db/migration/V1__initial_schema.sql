create table transaction_history (
    admin_commission decimal(38,2),
    teacher_received decimal(38,2),
    total_amount decimal(38,2),
    course_id bigint,
    created_at datetime(6),
    id bigint not null auto_increment,
    student_id bigint,
    teacher_id bigint,
    course_title varchar(255),
    student_email varchar(255),
    teacher_email varchar(255),
    transaction_id varchar(255),
    primary key (id)
) engine=InnoDB;

create table wallet_transactions (
    amount decimal(38,2),
    created_at datetime(6),
    id bigint not null auto_increment,
    wallet_id bigint,
    description varchar(255),
    type enum ('INCOME','WITHDRAWAL','REFUND'),
    primary key (id)
) engine=InnoDB;

create table wallets (
    balance decimal(38,2),
    id bigint not null auto_increment,
    updated_at datetime(6),
    user_id bigint not null,
    primary key (id)
) engine=InnoDB;

create table withdrawal_requests (
    amount decimal(38,2),
    created_at datetime(6),
    id bigint not null auto_increment,
    user_id bigint,
    bank_info varchar(255),
    status enum ('PENDING','APPROVED','REJECTED'),
    primary key (id)
) engine=InnoDB;

alter table wallets
   add constraint UK_sswfdl9fq40xlkove1y5kc7kv unique (user_id);

alter table wallet_transactions
   add constraint FK8seu7b87ifqi09ghhssusmb0x
   foreign key (wallet_id)
   references wallets (id);
