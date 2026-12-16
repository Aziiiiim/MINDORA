-- Learning content imported from the content repository (see ADR 0004).
-- Content that disappears from the files is archived, never deleted: learner state will reference it.

alter table learning_domain add column archived_at timestamptz;

create table lesson
(
    id          uuid         not null,
    domain_id   uuid         not null,
    external_id varchar(100) not null,
    title       varchar(200) not null,
    body        text         not null,
    archived_at timestamptz,

    constraint pk_lesson primary key (id),
    constraint fk_lesson_domain foreign key (domain_id) references learning_domain (id),
    constraint uq_lesson_external_id unique (domain_id, external_id)
);

create table deck
(
    id          uuid         not null,
    domain_id   uuid         not null,
    external_id varchar(100) not null,
    title       varchar(200) not null,
    directions  varchar(10)  not null,
    archived_at timestamptz,

    constraint pk_deck primary key (id),
    constraint fk_deck_domain foreign key (domain_id) references learning_domain (id),
    constraint uq_deck_external_id unique (domain_id, external_id),
    constraint ck_deck_directions check (directions in ('FORWARD', 'BOTH'))
);

create table card
(
    id          uuid          not null,
    deck_id     uuid          not null,
    external_id varchar(100)  not null,
    position    integer       not null,
    front       varchar(500)  not null,
    back        varchar(500)  not null,
    note        varchar(1000),
    archived_at timestamptz,

    constraint pk_card primary key (id),
    constraint fk_card_deck foreign key (deck_id) references deck (id),
    constraint uq_card_external_id unique (deck_id, external_id)
);

create table learning_path
(
    id          uuid          not null,
    domain_id   uuid          not null,
    external_id varchar(100)  not null,
    title       varchar(200)  not null,
    description varchar(1000),
    archived_at timestamptz,

    constraint pk_learning_path primary key (id),
    constraint fk_learning_path_domain foreign key (domain_id) references learning_domain (id),
    constraint uq_learning_path_external_id unique (domain_id, external_id)
);

-- The structure of a path is rebuilt on every import: progress references lessons and cards, not these rows.
create table path_module
(
    id          uuid         not null,
    path_id     uuid         not null,
    external_id varchar(100) not null,
    position    integer      not null,
    title       varchar(200) not null,

    constraint pk_path_module primary key (id),
    constraint fk_path_module_path foreign key (path_id) references learning_path (id) on delete cascade,
    constraint uq_path_module_external_id unique (path_id, external_id)
);

create table path_item
(
    id        uuid    not null,
    module_id uuid    not null,
    position  integer not null,
    lesson_id uuid,
    deck_id   uuid,

    constraint pk_path_item primary key (id),
    constraint fk_path_item_module foreign key (module_id) references path_module (id) on delete cascade,
    constraint fk_path_item_lesson foreign key (lesson_id) references lesson (id),
    constraint fk_path_item_deck foreign key (deck_id) references deck (id),
    constraint ck_path_item_single_target check ((lesson_id is null) <> (deck_id is null))
);

create index ix_path_item_module on path_item (module_id);
