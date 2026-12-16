-- Scheduling state of each card, per user and per direction (front to back, back to front).
-- Derived data: it can be rebuilt by replaying review_log through the scheduler (ADR 0005).
-- A card that has never been reviewed has no row.
create table card_state
(
    id               uuid             not null,
    user_id          uuid             not null,
    card_id          uuid             not null,
    direction        varchar(16)      not null,
    phase            varchar(16)      not null,
    step             integer,
    stability        double precision not null,
    difficulty       double precision not null,
    due_at           timestamptz      not null,
    last_reviewed_at timestamptz      not null,
    introduced_at    timestamptz      not null,
    version          bigint           not null,

    constraint pk_card_state primary key (id),
    constraint fk_card_state_user foreign key (user_id) references app_user (id),
    constraint fk_card_state_card foreign key (card_id) references card (id),
    constraint uq_card_state unique (user_id, card_id, direction),
    constraint ck_card_state_direction check (direction in ('FORWARD', 'REVERSE')),
    constraint ck_card_state_phase check (phase in ('LEARNING', 'REVIEW', 'RELEARNING')),
    constraint ck_card_state_step check ((phase = 'REVIEW') = (step is null))
);

create index ix_card_state_user_due on card_state (user_id, due_at);

-- Every answer, never updated or deleted.
create table review_log
(
    id          uuid        not null,
    user_id     uuid        not null,
    card_id     uuid        not null,
    direction   varchar(16) not null,
    rating      varchar(8)  not null,
    reviewed_at timestamptz not null,
    duration_ms integer,

    constraint pk_review_log primary key (id),
    constraint fk_review_log_user foreign key (user_id) references app_user (id),
    constraint fk_review_log_card foreign key (card_id) references card (id),
    constraint ck_review_log_direction check (direction in ('FORWARD', 'REVERSE')),
    constraint ck_review_log_rating check (rating in ('AGAIN', 'HARD', 'GOOD', 'EASY')),
    constraint ck_review_log_duration check (duration_ms is null or duration_ms >= 0)
);

create index ix_review_log_user_reviewed_at on review_log (user_id, reviewed_at);
