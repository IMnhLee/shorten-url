-- Drop FK constraint on click_events
ALTER TABLE click_events DROP CONSTRAINT click_events_url_id_fkey;

-- Drop index before column changes
DROP INDEX IF EXISTS idx_click_events_url_id;

-- Remove existing click_events since they reference old BIGINT ids
-- that cannot be mapped to new UUIDs
DELETE FROM click_events;

-- Change click_events.url_id from BIGINT to UUID
ALTER TABLE click_events DROP COLUMN url_id;

-- Change urls.id from BIGSERIAL to UUID
ALTER TABLE urls DROP COLUMN id;
ALTER TABLE urls ADD COLUMN id UUID PRIMARY KEY DEFAULT gen_random_uuid();

-- Add url_id back with FK to new UUID ids
ALTER TABLE click_events ADD COLUMN url_id UUID NOT NULL REFERENCES urls(id) ON DELETE CASCADE;

-- Recreate index
CREATE INDEX idx_click_events_url_id ON click_events (url_id);
