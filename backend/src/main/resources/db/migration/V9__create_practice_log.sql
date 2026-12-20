-- Free practice (issue #15): cards answered outside their schedule, e.g. a deck reviewed in a loop.
-- Never used to schedule cards (card_state is not touched), kept as history: append-only.
create table practice_log
(
    id           uuid        not null,
    user_id      uuid        not null,
    card_id      uuid        not null,
    direction    varchar(16) not null,
    rating       varchar(8)  not null,
    practised_at timestamptz not null,
    duration_ms  integer,

    constraint pk_practice_log primary key (id),
    constraint fk_practice_log_user foreign key (user_id) references app_user (id),
    constraint fk_practice_log_card foreign key (card_id) references card (id),
    constraint ck_practice_log_direction check (direction in ('FORWARD', 'REVERSE')),
    constraint ck_practice_log_rating check (rating in ('AGAIN', 'HARD', 'GOOD', 'EASY')),
    constraint ck_practice_log_duration check (duration_ms is null or duration_ms >= 0)
);

create index ix_practice_log_user_practised_at on practice_log (user_id, practised_at);

alter table activity_event drop constraint ck_activity_event_type;
alter table activity_event add constraint ck_activity_event_type
    check (type in ('CARD_REVIEWED', 'CARD_PRACTISED', 'LESSON_COMPLETED', 'DECK_COMPLETED'));
