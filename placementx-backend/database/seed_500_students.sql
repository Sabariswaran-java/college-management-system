BEGIN;

DO $$
DECLARE
    first_names TEXT[] := ARRAY[
        'Arun','Aishwarya','Mohammed','Mary','Karthik','Fathima','Joseph','Divya',
        'Syed','Sneha','Vignesh','Ayesha','Antony','Priya','Imran','Grace',
        'Praveen','Zoya','Daniel','Keerthana','Abdul','Rebecca','Sathish','Nasreen',
        'Samuel','Nithya','Salman','Sharon','Manoj','Rifana','Stephen','Swathi',
        'Farooq','Ann','Deepak','Shabana','Kevin','Ramya','Yusuf','Esther',
        'Gokul','Amreen','Arockia','Kavya','Riyas','Mercy','Harish','Sana',
        'Jaison','Anitha','Naveen','Heena','George','Varsha','Ashraf','Jenifer',
        'Surya','Afrin','Thomas','Pavithra','Tariq','Lydia','Dinesh','Benazir',
        'Joshua','Sandhya','Nizam','Steffi','Bala','Meher','Francis','Sowmya',
        'Bilal','Hannah','Rohan','Sadiya','Victor','Janani','Irfan','Ruth',
        'Kishore','Asma','Paul','Bhavya','Mustafa','Angel','Madhan','Zainab',
        'David','Harini','Karim','Nancy','Vasanth','Tabassum','Philip','Revathi',
        'Arshad','Deborah','Selvam','Firdous'
    ];
    student_role_id integer;
    starting_id integer;
    i integer;
    base_name text;
    v_full_name text;
    v_user_email text;
    v_password text;
BEGIN
    SELECT role_id
      INTO student_role_id
      FROM public.roles
     WHERE upper(role_name) = 'STUDENT';

    IF student_role_id IS NULL THEN
        RAISE EXCEPTION 'No role_name = STUDENT exists in public.roles';
    END IF;

    SELECT COALESCE(MAX(user_id), 0)
      INTO starting_id
      FROM public.users;

    FOR i IN 1..500 LOOP
        base_name := first_names[((i - 1) % array_length(first_names, 1)) + 1];
        v_full_name := base_name || ' Seed' || lpad(i::text, 3, '0');
        v_user_email := 'seed-stu-' || lpad(i::text, 3, '0') || '@placementx.test';
        v_password := lower(regexp_replace(base_name, '[^a-zA-Z]', '', 'g')) || lpad(i::text, 3, '0') || '123';

        IF NOT EXISTS (
            SELECT 1
            FROM public.users u
            WHERE lower(u.user_email) = lower(v_user_email)
        ) THEN
            INSERT INTO public.users (user_id, user_name, user_email, role_id, user_password)
            VALUES (starting_id + i, v_full_name, v_user_email, student_role_id, v_password)
            ON CONFLICT (user_id) DO NOTHING;
        END IF;

        INSERT INTO public.student_profiles (user_email, name, department, cgpa)
        SELECT u.user_email, u.user_name,
               CASE ((i - 1) % 6)
                   WHEN 0 THEN 'Computer Science'
                   WHEN 1 THEN 'Information Technology'
                   WHEN 2 THEN 'ECE'
                   WHEN 3 THEN 'EEE'
                   WHEN 4 THEN 'Mechanical'
                   ELSE 'Civil'
               END,
               round((7.0 + ((i - 1) % 30) * 0.1)::numeric, 1)::double precision
        FROM public.users u
        WHERE u.user_email = v_user_email
          AND u.role_id = student_role_id
        ON CONFLICT (user_email) DO NOTHING;
    END LOOP;
END;
$$;

COMMIT;
