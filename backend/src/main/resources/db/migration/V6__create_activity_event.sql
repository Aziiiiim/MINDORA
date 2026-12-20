-- What the learner did, one row per action, never updated or deleted. It is written in the same
-- transaction as the action itself, so that the two never disagree.
-- ref_id is the card, lesson or deck the action is about.
create table activity_event
(
    id          uuid        not null,
    user_id     uuid        not null,
    type        varchar(32) not null,
    ref_id      uuid        not null,
    occurred_at timestamptz not null,
    duration_ms integer,

    constraint pk_activity_event primary key (id),
    constraint fk_activity_event_user foreign key (user_id) references app_user (id),
    constraint ck_activity_event_type check (type in ('CARD_REVIEWED', 'LESSON_COMPLETED', 'DECK_COMPLETED')),
    constraint ck_activity_event_duration check (duration_ms is null or duration_ms >= 0)
);

create index ix_activity_event_user_occurred_at on activity_event (user_id, occurred_at);

-- Reviews made before this table existed are in review_log: carry them over so that history starts
-- with the first review, not with this migration. Completions keep their dates too.
insert into activity_event (id, user_id, type, ref_id, occurred_at, duration_ms)
select gen_random_uuid(), user_id, 'CARD_REVIEWED', card_id, reviewed_at, duration_ms
from review_log;

insert into activity_event (id, user_id, type, ref_id, occurred_at, duration_ms)
select gen_random_uuid(), user_id, 'LESSON_COMPLETED', lesson_id, completed_at, null
from lesson_progress;

insert into activity_event (id, user_id, type, ref_id, occurred_at, duration_ms)
select gen_random_uuid(), user_id, 'DECK_COMPLETED', deck_id, completed_at, null
from deck_progress;
