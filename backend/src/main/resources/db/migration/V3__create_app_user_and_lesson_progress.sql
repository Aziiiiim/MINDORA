-- Mindora has a single user (ADR 0006). It is created here with a fixed id, known to the application.
create table app_user
(
    id         uuid        not null,
    created_at timestamptz not null,

    constraint pk_app_user primary key (id)
);

insert into app_user (id, created_at)
values ('00000000-0000-0000-0000-000000000001', now());

-- Progress references lessons, never path rows, so that a path can be reorganized (ADR 0003).
create table lesson_progress
(
    id           uuid        not null,
    user_id      uuid        not null,
    lesson_id    uuid        not null,
    completed_at timestamptz not null,

    constraint pk_lesson_progress primary key (id),
    constraint fk_lesson_progress_user foreign key (user_id) references app_user (id),
    constraint fk_lesson_progress_lesson foreign key (lesson_id) references lesson (id),
    constraint uq_lesson_progress unique (user_id, lesson_id)
);
