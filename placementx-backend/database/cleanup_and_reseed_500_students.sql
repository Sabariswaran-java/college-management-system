BEGIN;

DELETE FROM public.users u
WHERE lower(u.user_email) LIKE 'seed-stu-%@placementx.test'
   OR u.user_name LIKE '% Seed%'
   OR EXISTS (
       SELECT 1
       FROM public.roles r
       WHERE r.role_id = u.role_id
         AND upper(r.role_name) = 'STUDENT'
         AND u.user_email ~ '^[a-z]+[0-9]{2,3}$'
         AND u.user_password ~ '^[a-z]+123$'
   );

UPDATE public.users
SET role_id = (
    SELECT role_id
    FROM public.roles
    WHERE upper(role_name) = 'MANAGEMENT'
)
WHERE lower(user_email) = 'admin';

UPDATE public.users
SET role_id = (
    SELECT role_id
    FROM public.roles
    WHERE upper(role_name) = 'TPO_ADMIN'
)
WHERE role_id = (
    SELECT role_id
    FROM public.roles
    WHERE upper(role_name) = 'MANAGEMENT'
)
AND lower(user_email) <> 'admin';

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
    initials TEXT[] := ARRAY['S','R','K','M','A','P','V','N','J','D','T','G','B','H','L'];
    student_role_id INTEGER;
    i INTEGER;
    base_name TEXT;
    full_name TEXT;
    user_id TEXT;
    v_password TEXT;
    v_login_id TEXT;
    collision_suffix INTEGER;
    batch_number INTEGER;
    position_in_batch INTEGER;
    initial_index INTEGER;
BEGIN
    SELECT role_id
      INTO student_role_id
      FROM public.roles
     WHERE upper(role_name) = 'STUDENT';

    IF student_role_id IS NULL THEN
        RAISE EXCEPTION 'No role_name = STUDENT exists in public.roles';
    END IF;

    FOR i IN 1..500 LOOP
        base_name := first_names[((i - 1) % array_length(first_names, 1)) + 1];
        batch_number := (i - 1) / 100;
        position_in_batch := (i - 1) % 100;
        initial_index := ((batch_number * 7 + position_in_batch) % array_length(initials, 1)) + 1;
        full_name := base_name || ' ' || initials[initial_index];
        v_password := lower(base_name) || '123';
        collision_suffix := i;
        v_login_id := lower(base_name) || lpad(collision_suffix::TEXT, 2, '0');

        WHILE EXISTS (
            SELECT 1
            FROM public.users u
            WHERE lower(u.user_email) = lower(v_login_id)
        ) LOOP
            collision_suffix := collision_suffix + 500;
            v_login_id := lower(base_name) || lpad(collision_suffix::TEXT, 3, '0');
        END LOOP;

        INSERT INTO public.users (user_name, user_email, role_id, user_password)
        VALUES (full_name, v_login_id, student_role_id, v_password)
        ON CONFLICT (user_email) DO NOTHING;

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
        WHERE u.user_email = v_login_id
          AND u.role_id = student_role_id
        ON CONFLICT (user_email) DO NOTHING;
    END LOOP;
END;
$$;

COMMIT;
