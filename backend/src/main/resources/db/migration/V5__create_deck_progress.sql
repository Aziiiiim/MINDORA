-- A deck marked as done by the learner, to move on in the path. Its cards stay in review:
-- "done" means "next step", not "no longer reviewed".
create table deck_progress
(
    id           uuid        not null,
    user_id      uuid        not null,
    deck_id      uuid        not null,
    completed_at timestamptz not null,

    constraint pk_deck_progress primary key (id),
    constraint fk_deck_progress_user foreign key (user_id) references app_user (id),
    constraint fk_deck_progress_deck foreign key (deck_id) references deck (id),
    constraint uq_deck_progress unique (user_id, deck_id)
);
