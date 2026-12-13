create table password_reset_token (
    expiry_date datetime(6),
    id bigint not null auto_increment,
    user_id bigint not null,
    token varchar(255),
    primary key (id)
) engine=InnoDB;

create table roles (
    id integer not null auto_increment,
    name enum ('ROLE_STUDENT','ROLE_TEACHER','ROLE_ADMIN'),
    primary key (id)
) engine=InnoDB;

create table user_roles (
    role_id integer not null,
    user_id bigint not null,
    primary key (role_id, user_id)
) engine=InnoDB;

create table users (
    created_at datetime(6),
    id bigint not null auto_increment,
    email varchar(255) not null,
    full_name varchar(255) not null,
    password varchar(255) not null,
    phone_number varchar(255),
    bio tinytext,
    primary key (id)
) engine=InnoDB;

alter table password_reset_token
   add constraint UK_f90ivichjaokvmovxpnlm5nin unique (user_id);

alter table roles
   add constraint UK_ofx66keruapi6vyqpv6f2or37 unique (name);

alter table users
   add constraint UK_6dotkott2kjsp8vw4d0m25fb7 unique (email);

alter table password_reset_token
   add constraint FK83nsrttkwkb6ym0anu051mtxn
   foreign key (user_id)
   references users (id);

alter table user_roles
   add constraint FKh8ciramu9cc9q3qcqiv4ue8a6
   foreign key (role_id)
   references roles (id);

alter table user_roles
   add constraint FKhfh9dx7w3ubf1co1vdev94g3f
   foreign key (user_id)
   references users (id);
