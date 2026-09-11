ALTER TABLE outbox_events
    ALTER COLUMN processing_at drop not null,
    ALTER COLUMN processed_at drop not null