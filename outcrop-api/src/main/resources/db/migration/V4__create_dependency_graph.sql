create table source_class_reference (
    source_class_id uuid not null references source_class (id) on delete cascade,
    referenced varchar(200) not null
);

create table class_dependency (
    id uuid primary key,
    analysis_id uuid not null references analysis (id) on delete cascade,
    from_class_id uuid not null references source_class (id) on delete cascade,
    to_class_id uuid not null references source_class (id) on delete cascade
);

create index idx_source_class_reference on source_class_reference (source_class_id);
create index idx_class_dependency_analysis on class_dependency (analysis_id);
create unique index uq_class_dependency_edge on class_dependency (from_class_id, to_class_id);

alter table analysis add column dependency_count integer;
