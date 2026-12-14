--liquibase formatted sql
--changeset g1ggl3r:1
--description create outbox table

create table outbox (
    id bigserial primary key,
    entity varchar(32) not null,
    entity_id varchar(255) not null,
    payload jsonb not null,
    status varchar(32) not null,
    created_at timestamp with time zone not null,
    updated_at timestamp with time zone not null
);

comment on column outbox.entity is 'Entity name (USER)';
comment on column outbox.status is 'Outbox status (NEW, IN_PROGRESS, DONE, ERROR)';
comment on column outbox.entity_id is 'Kafka message key (USER: userId)';
comment on column outbox.payload is 'Event payload';
