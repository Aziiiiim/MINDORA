create table learning_domain
(
    id          uuid          not null,
    slug        varchar(100)  not null,
    name        varchar(100)  not null,
    description varchar(1000),
    created_at  timestamptz   not null,

    constraint pk_learning_domain primary key (id),
    constraint uq_learning_domain_slug unique (slug)
);
