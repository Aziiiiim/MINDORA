-- Review without statuses (ADR 0010): the learner picks the cards, reveals each answer and moves on.
-- Nothing is recorded about a card any more, so its status, every past answer and the review
-- activity go, at the learner's request.
drop table card_state;
drop table review_log;

delete from activity_event where type in ('CARD_REVIEWED', 'CARD_PRACTISED');
alter table activity_event drop constraint ck_activity_event_type;
alter table activity_event add constraint ck_activity_event_type
    check (type in ('LESSON_COMPLETED', 'DECK_COMPLETED'));

-- Only answers had a duration.
alter table activity_event drop column duration_ms;
