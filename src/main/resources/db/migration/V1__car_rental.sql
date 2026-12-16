create sequence branches_id_seq start with 1 increment by 1;
create sequence technical_passports_id_seq start with 1 increment by 1;
create sequence cars_id_seq start with 1 increment by 1;
create sequence clients_id_seq start with 1 increment by 1;
create sequence rental_contracts_id_seq start with 1 increment by 1;

create table branches (
    id bigint primary key default nextval('branches_id_seq'),
    name varchar(255) not null unique,
    address varchar(255) not null
);

create table technical_passports (
    id bigint primary key default nextval('technical_passports_id_seq'),
    passport_number varchar(255) not null unique,
    vin varchar(17) not null unique check (char_length(vin) = 17),
    manufacture_year integer not null,
    color varchar(255) not null
);

create table cars (
    id bigint primary key default nextval('cars_id_seq'),
    brand varchar(255) not null,
    model varchar(255) not null,
    registration_number varchar(255) not null unique,
    branch_id bigint not null references branches(id),
    passport_id bigint not null unique references technical_passports(id)
);

create table clients (
    id bigint primary key default nextval('clients_id_seq'),
    full_name varchar(255) not null,
    phone varchar(255) not null unique
);

create table rental_contracts (
    id bigint primary key default nextval('rental_contracts_id_seq'),
    client_id bigint not null references clients(id),
    car_id bigint not null references cars(id),
    start_date date not null,
    end_date date not null,
    total_cost numeric(12,2) not null check (total_cost > 0),
    status varchar(20) not null check (status in ('BOOKED', 'ACTIVE', 'COMPLETED', 'CANCELLED')),
    version bigint not null default 0,
    constraint valid_rental_dates check (end_date > start_date)
);

alter sequence branches_id_seq owned by branches.id;
alter sequence technical_passports_id_seq owned by technical_passports.id;
alter sequence cars_id_seq owned by cars.id;
alter sequence clients_id_seq owned by clients.id;
alter sequence rental_contracts_id_seq owned by rental_contracts.id;

create index idx_cars_branch on cars(branch_id);
create index idx_contracts_client on rental_contracts(client_id);
create index idx_contracts_car on rental_contracts(car_id);
create index idx_contracts_status on rental_contracts(status);
