create table account (
    id            bigint       not null auto_increment primary key,
    email         varchar(160) not null unique,
    password_hash varchar(100) not null,
    first_name    varchar(60)  not null,
    last_name     varchar(60)  not null,
    role          varchar(10)  not null
);

create table university (
    id   bigint       not null auto_increment primary key,
    name varchar(100) not null unique,
    city varchar(60)  not null
);

create table residence (
    id            bigint       not null auto_increment primary key,
    name          varchar(100) not null unique,
    capacity      int          not null,
    university_id bigint       unique,
    constraint residence_university foreign key (university_id) references university (id) on delete set null
);

create table block (
    id           bigint      not null auto_increment primary key,
    residence_id bigint      not null,
    name         varchar(60) not null,
    capacity     int         not null,
    unique (residence_id, name),
    constraint block_residence foreign key (residence_id) references residence (id)
);

create table room (
    id              bigint      not null auto_increment primary key,
    block_id        bigint      not null,
    number          int         not null,
    type            varchar(10) not null,
    last_cleaned_on date        not null,
    unique (block_id, number),
    constraint room_block foreign key (block_id) references block (id)
);

create table reservation (
    id            bigint      not null auto_increment primary key,
    student_id    bigint      not null,
    room_id       bigint      not null,
    academic_year varchar(9)  not null,
    status        varchar(10) not null,
    created_at    datetime(6) not null,
    constraint reservation_student foreign key (student_id) references account (id),
    constraint reservation_room foreign key (room_id) references room (id) on delete cascade,
    index reservation_room_year (room_id, academic_year, status),
    index reservation_student_year (student_id, academic_year, status)
);
