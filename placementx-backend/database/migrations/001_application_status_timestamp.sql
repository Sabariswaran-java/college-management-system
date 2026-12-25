ALTER TABLE public.applications
    ADD COLUMN IF NOT EXISTS status_updated_at timestamp without time zone;
