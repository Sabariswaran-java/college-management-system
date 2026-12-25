CREATE TABLE IF NOT EXISTS public.student_profiles (
    user_email character varying(100) PRIMARY KEY
        REFERENCES public.users(user_email) ON DELETE CASCADE,
    name character varying(100) NOT NULL,
    department character varying(50) NOT NULL,
    cgpa double precision NOT NULL CHECK (cgpa >= 0 AND cgpa <= 10),
    updated_at timestamp without time zone NOT NULL DEFAULT CURRENT_TIMESTAMP
);

DO $$
BEGIN
    IF to_regclass('public.students') IS NOT NULL THEN
        INSERT INTO public.student_profiles (user_email, name, department, cgpa)
        SELECT DISTINCT ON (u.user_email)
            u.user_email, s.name, s.department, s.cgpa
        FROM public.users u
        JOIN public.students s ON LOWER(s.email) = LOWER(u.user_email)
        WHERE u.role_id = 2
          AND s.name IS NOT NULL
          AND s.department IS NOT NULL
          AND s.cgpa BETWEEN 0 AND 10
        ORDER BY u.user_email, s.id DESC
        ON CONFLICT (user_email) DO NOTHING;
    END IF;
END;
$$;
