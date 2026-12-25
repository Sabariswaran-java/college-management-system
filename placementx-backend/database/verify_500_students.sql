-- Management accounts: in the live/app schema, MANAGEMENT is role_id 4.
SELECT r.role_name, u.user_email, u.user_name, u.user_password
FROM public.users u
JOIN public.roles r ON r.role_id = u.role_id
WHERE upper(r.role_name) = 'MANAGEMENT'
ORDER BY u.user_id;

-- Exact student account count and leftover seed-row check.
SELECT COUNT(*) AS student_count
FROM public.users u
JOIN public.roles r ON r.role_id = u.role_id
WHERE upper(r.role_name) = 'STUDENT';

SELECT COUNT(*) AS leftover_seed_rows
FROM public.users
WHERE lower(user_email) LIKE 'seed-stu-%@placementx.test'
   OR user_name LIKE '% Seed%';

-- Credential uniqueness and full-name uniqueness.
SELECT COUNT(*) AS duplicate_student_user_ids
FROM (
    SELECT lower(user_email)
    FROM public.users u
    JOIN public.roles r ON r.role_id = u.role_id
    WHERE upper(r.role_name) = 'STUDENT'
    GROUP BY lower(user_email)
    HAVING COUNT(*) > 1
) duplicate_ids;

SELECT COUNT(*) AS duplicate_student_full_names
FROM (
    SELECT u.user_name
    FROM public.users u
    JOIN public.roles r ON r.role_id = u.role_id
    WHERE upper(r.role_name) = 'STUDENT'
    GROUP BY u.user_name
    HAVING COUNT(*) > 1
) duplicate_names;

-- Sample requested format: arun01 / Arun S / STUDENT / arun123.
SELECT u.user_id, u.user_email AS login_user_id,
       u.user_name AS full_name, r.role_name,
       u.user_password AS password
FROM public.users u
JOIN public.roles r ON r.role_id = u.role_id
WHERE lower(u.user_email) IN ('arun01', 'aishwarya02', 'mohammed03')
ORDER BY u.user_email;
