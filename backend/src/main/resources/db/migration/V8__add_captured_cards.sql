-- Quick capture (ADR 0007): cards the learner adds in the app go to an inbox deck per domain.
-- Such decks and cards are personal data; the content import never updates or archives them.
alter table deck add column captured boolean not null default false;
alter table card add column captured_at timestamptz;

-- At most one inbox per domain.
create unique index uq_deck_inbox on deck (domain_id) where captured;
create index ix_card_captured_at on card (captured_at desc) where captured_at is not null;
