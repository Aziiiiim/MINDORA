-- Review on demand (ADR 0009): the learner decides what to review and when, so cards no longer have a
-- due date. A card has one status, both ways, set by the learner's answers.

-- Answers get new names. Past answers keep theirs: the log is append-only.
alter table review_log alter column rating type varchar(16);
alter table review_log drop constraint ck_review_log_rating;
alter table review_log add constraint ck_review_log_rating
    check (rating in ('NOT_KNOWN', 'HARD', 'KNOWN', 'MASTERED', 'AGAIN', 'GOOD', 'EASY'));

-- Free practice and scheduled review are now the same thing: one log for every answer.
insert into review_log (id, user_id, card_id, direction, rating, reviewed_at, duration_ms)
select id, user_id, card_id, direction, rating, practised_at, duration_ms
from practice_log;
drop table practice_log;

-- The scheduling state was derived from the log; the new one starts from the last answer to each card.
-- A card never answered has no row.
drop table card_state;
create table card_state
(
    id         uuid        not null,
    user_id    uuid        not null,
    card_id    uuid        not null,
    status     varchar(16) not null,
    updated_at timestamptz not null,

    constraint pk_card_state primary key (id),
    constraint fk_card_state_user foreign key (user_id) references app_user (id),
    constraint fk_card_state_card foreign key (card_id) references card (id),
    constraint uq_card_state unique (user_id, card_id),
    constraint ck_card_state_status check (status in ('NOT_KNOWN', 'HARD', 'KNOWN', 'MASTERED'))
);

insert into card_state (id, user_id, card_id, status, updated_at)
select distinct on (user_id, card_id) gen_random_uuid(),
                                      user_id,
                                      card_id,
                                      case rating
                                          when 'AGAIN' then 'NOT_KNOWN'
                                          when 'HARD' then 'HARD'
                                          else 'KNOWN' end,
                                      reviewed_at
from review_log
order by user_id, card_id, reviewed_at desc;
