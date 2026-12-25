BEGIN;

DO $$
DECLARE
    names TEXT[] := ARRAY[
        'Amudhan','Hannah','Mohammed','Priya','Joseph','Ayesha','Karthik','Mary',
        'Salman','Grace','Praveen','Zoya','Daniel','Keerthana','Abdul','Rebecca',
        'Farooq','Ann','Deepak','Shabana','Kevin','Ramya','Yusuf','Esther',
        'Gokul','Amreen','Arockia','Kavya','Riyas','Mercy','Harish','Sana',
        'Jaison','Anitha','Naveen','Heena','George','Varsha','Ashraf','Jenifer',
        'Surya','Afrin','Thomas','Pavithra','Tariq','Lydia','Dinesh','Benazir',
        'Joshua','Sandhya'
    ];
    i INTEGER;
    base_name TEXT;
BEGIN
    FOR i IN 1..50 LOOP
        base_name := lower(names[i]);
        DELETE FROM public.users u
        WHERE EXISTS (
            SELECT 1
            FROM public.roles r
            WHERE r.role_id = u.role_id
              AND upper(r.role_name) = 'RECRUITER'
        )
        AND (
            u.user_email = base_name || lpad(i::TEXT, 2, '0')
            OR u.user_email = base_name || lpad((i + 500)::TEXT, 3, '0')
        );
    END LOOP;
END;
$$;

INSERT INTO public.roles (role_name, role_desc)
SELECT 'RECRUITER', 'Company Recruiter Access'
WHERE NOT EXISTS (
    SELECT 1
    FROM public.roles
    WHERE upper(role_name) = 'RECRUITER'
);

DO $$
DECLARE
    names TEXT[] := ARRAY[
        'Amudhan','Hannah','Mohammed','Priya','Joseph','Ayesha','Karthik','Mary',
        'Salman','Grace','Praveen','Zoya','Daniel','Keerthana','Abdul','Rebecca',
        'Farooq','Ann','Deepak','Shabana','Kevin','Ramya','Yusuf','Esther',
        'Gokul','Amreen','Arockia','Kavya','Riyas','Mercy','Harish','Sana',
        'Jaison','Anitha','Naveen','Heena','George','Varsha','Ashraf','Jenifer',
        'Surya','Afrin','Thomas','Pavithra','Tariq','Lydia','Dinesh','Benazir',
        'Joshua','Sandhya'
    ];
    initials TEXT[] := ARRAY[
        'S','H','A','P','J','N','K','M','D','G','V','Z','L','R','B','C',
        'F','A','D','S','K','R','Y','E','G','A','O','K','R','M','H','S',
        'J','A','N','H','G','V','A','J','S','A','T','P','T','L','D','B',
        'J','S'
    ];
    recruiter_role_id INTEGER;
    i INTEGER;
    base_name TEXT;
    full_name TEXT;
    login_id TEXT;
    password TEXT;
    collision_suffix INTEGER;
BEGIN
    SELECT role_id
      INTO recruiter_role_id
      FROM public.roles
     WHERE upper(role_name) = 'RECRUITER';

    IF recruiter_role_id IS NULL THEN
        RAISE EXCEPTION 'RECRUITER role is unavailable';
    END IF;

    FOR i IN 1..50 LOOP
        base_name := names[i];
        full_name := base_name || ' ' || initials[i];
        password := lower(base_name) || '123';
        collision_suffix := i;
        login_id := lower(base_name) || lpad(collision_suffix::TEXT, 2, '0');

        WHILE EXISTS (
            SELECT 1
            FROM public.users u
            WHERE lower(u.user_email) = lower(login_id)
        ) LOOP
            collision_suffix := collision_suffix + 500;
            login_id := lower(base_name) || lpad(collision_suffix::TEXT, 3, '0');
        END LOOP;

        INSERT INTO public.users (user_name, user_email, role_id, user_password)
        VALUES (full_name, login_id, recruiter_role_id, password)
        ON CONFLICT (user_email) DO NOTHING;
    END LOOP;
END;
$$;

COMMIT;
