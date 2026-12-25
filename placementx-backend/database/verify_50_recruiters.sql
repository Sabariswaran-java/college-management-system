-- Seeded recruiter credentials created by this script.
WITH expected AS (
    SELECT lower(name) || lpad(position::TEXT, 2, '0') AS login_id
    FROM unnest(ARRAY[
        'Amudhan','Hannah','Mohammed','Priya','Joseph','Ayesha','Karthik','Mary',
        'Salman','Grace','Praveen','Zoya','Daniel','Keerthana','Abdul','Rebecca',
        'Farooq','Ann','Deepak','Shabana','Kevin','Ramya','Yusuf','Esther',
        'Gokul','Amreen','Arockia','Kavya','Riyas','Mercy','Harish','Sana',
        'Jaison','Anitha','Naveen','Heena','George','Varsha','Ashraf','Jenifer',
        'Surya','Afrin','Thomas','Pavithra','Tariq','Lydia','Dinesh','Benazir',
        'Joshua','Sandhya'
    ]) WITH ORDINALITY AS names(name, position)
    UNION ALL
    SELECT lower(name) || lpad((position + 500)::TEXT, 3, '0') AS login_id
    FROM unnest(ARRAY[
        'Amudhan','Hannah','Mohammed','Priya','Joseph','Ayesha','Karthik','Mary',
        'Salman','Grace','Praveen','Zoya','Daniel','Keerthana','Abdul','Rebecca',
        'Farooq','Ann','Deepak','Shabana','Kevin','Ramya','Yusuf','Esther',
        'Gokul','Amreen','Arockia','Kavya','Riyas','Mercy','Harish','Sana',
        'Jaison','Anitha','Naveen','Heena','George','Varsha','Ashraf','Jenifer',
        'Surya','Afrin','Thomas','Pavithra','Tariq','Lydia','Dinesh','Benazir',
        'Joshua','Sandhya'
    ]) WITH ORDINALITY AS names(name, position)
)
SELECT COUNT(*) AS seeded_recruiter_count
FROM public.users u
JOIN public.roles r ON r.role_id = u.role_id
JOIN expected e ON e.login_id = u.user_email
WHERE upper(r.role_name) = 'RECRUITER';

-- Duplicate login IDs among the 50 seeded profiles.
SELECT COUNT(*) AS duplicate_seeded_recruiter_user_ids
FROM (
    SELECT lower(u.user_email)
    FROM public.users u
    JOIN public.roles r ON r.role_id = u.role_id
    WHERE upper(r.role_name) = 'RECRUITER'
      AND u.user_email IN (
          'amudhan01','hannah02','mohammed03','priya04','joseph05','ayesha06','karthik07','mary08',
          'salman09','grace10','praveen11','zoya12','daniel13','keerthana14','abdul15','rebecca16',
          'farooq17','ann18','deepak19','shabana20','kevin21','ramya22','yusuf23','esther24',
          'gokul25','amreen26','arockia27','kavya28','riyas29','mercy30','harish31','sana32',
          'jaison33','anitha34','naveen35','heena36','george37','varsha38','ashraf39','jenifer40',
          'surya41','afrin42','thomas43','pavithra44','tariq45','lydia46','dinesh47','benazir48',
          'joshua49','sandhya50'
      )
    GROUP BY lower(u.user_email)
    HAVING COUNT(*) > 1
) duplicate_ids;

-- Duplicate full names among the 50 seeded profiles.
SELECT COUNT(*) AS duplicate_seeded_recruiter_full_names
FROM (
    SELECT u.user_name
    FROM public.users u
    JOIN public.roles r ON r.role_id = u.role_id
    WHERE upper(r.role_name) = 'RECRUITER'
      AND u.user_email IN (
          'amudhan01','hannah02','mohammed03','priya04','joseph05','ayesha06','karthik07','mary08',
          'salman09','grace10','praveen11','zoya12','daniel13','keerthana14','abdul15','rebecca16',
          'farooq17','ann18','deepak19','shabana20','kevin21','ramya22','yusuf23','esther24',
          'gokul25','amreen26','arockia27','kavya28','riyas29','mercy30','harish31','sana32',
          'jaison33','anitha34','naveen35','heena36','george37','varsha38','ashraf39','jenifer40',
          'surya41','afrin42','thomas43','pavithra44','tariq45','lydia46','dinesh47','benazir48',
          'joshua49','sandhya50'
      )
    GROUP BY u.user_name
    HAVING COUNT(*) > 1
) duplicate_names;

-- Protected account and student counts.
SELECT COUNT(*) AS management_count
FROM public.users u
JOIN public.roles r ON r.role_id = u.role_id
WHERE upper(r.role_name) = 'MANAGEMENT';

SELECT COUNT(*) AS student_count
FROM public.users u
JOIN public.roles r ON r.role_id = u.role_id
WHERE upper(r.role_name) = 'STUDENT';

-- Requested sample check.
SELECT u.user_id, u.user_email AS login_user_id,
       u.user_name AS full_name, r.role_name,
       u.user_password AS password
FROM public.users u
JOIN public.roles r ON r.role_id = u.role_id
WHERE u.user_email = 'amudhan01';
