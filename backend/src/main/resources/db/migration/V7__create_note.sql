-- Personal notes, written in the app (unlike content). A note belongs to a domain, and optionally to
-- one of its lessons. Notes are the learner's own text: they can be edited and deleted.
create table note
(
    id         uuid        not null,
    user_id    uuid        not null,
    domain_id  uuid        not null,
    lesson_id  uuid,
    body       text        not null,
    created_at timestamptz not null,
    updated_at timestamptz not null,

    constraint pk_note primary key (id),
    constraint fk_note_user foreign key (user_id) references app_user (id),
    constraint fk_note_domain foreign key (domain_id) references learning_domain (id),
    constraint fk_note_lesson foreign key (lesson_id) references lesson (id),
    constraint ck_note_body check (length(body) between 1 and 20000)
);

create index ix_note_user_updated_at on note (user_id, updated_at desc);
