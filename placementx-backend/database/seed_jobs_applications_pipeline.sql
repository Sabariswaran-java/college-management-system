BEGIN;

-- Pre-flight: verify the exact live API role values and recruiter company source.
DO $$
DECLARE
    student_count integer;
    recruiter_count integer;
BEGIN
    SELECT count(*)
      INTO student_count
      FROM public.users u
      JOIN public.roles r ON r.role_id = u.role_id
     WHERE upper(r.role_name) = 'STUDENT';

    SELECT count(*)
      INTO recruiter_count
      FROM public.users u
      JOIN public.roles r ON r.role_id = u.role_id
     WHERE upper(r.role_name) = 'RECRUITER';

    IF student_count <> 498 THEN
        RAISE EXCEPTION 'Pre-flight aborted: expected 498 STUDENT accounts, found %', student_count;
    END IF;

    IF recruiter_count <> 54 THEN
        RAISE EXCEPTION 'Pre-flight aborted: expected 54 RECRUITER accounts, found %', recruiter_count;
    END IF;

    IF EXISTS (
        SELECT 1
          FROM public.users u
          JOIN public.roles r ON r.role_id = u.role_id
         WHERE upper(r.role_name) = 'RECRUITER'
           AND NULLIF(btrim(u.company_name), '') IS NULL
    ) THEN
        RAISE EXCEPTION 'Pre-flight aborted: every recruiter must have a valid company_name';
    END IF;
END;
$$;

-- Remove only the old placeholder jobs and their dependent applications.
DELETE FROM public.applications a
 USING public.jobs j
 WHERE a.job_id = j.job_id
   AND j.title LIKE 'PlacementX Seed |%';

DELETE FROM public.jobs
 WHERE title LIKE 'PlacementX Seed |%';

-- Remove old applications for target students that point to non-clean legacy jobs.
DELETE FROM public.applications a
 USING public.jobs j,
       public.users u,
       public.roles r
 WHERE a.job_id = j.job_id
   AND lower(a.student_id) = lower(u.user_email)
   AND u.role_id = r.role_id
   AND upper(r.role_name) = 'STUDENT'
   AND j.title NOT IN (
       'Software Development Engineer (SDE - I)',
       'Associate Software Engineer',
       'Graduate Engineer Trainee',
       'Junior Java Developer',
       'Full Stack Developer Trainee',
       'Data Analyst',
       'QA Automation Engineer',
       'Cloud Support Associate',
       'Business Analyst',
       'Systems Engineer',
       'Frontend Developer',
       'DevOps Engineer Trainee'
   );

-- Rebuild the target students' application set exactly once per clean seed run.
DELETE FROM public.applications a
 USING public.users u,
       public.roles r
 WHERE lower(a.student_id) = lower(u.user_email)
   AND u.role_id = r.role_id
   AND upper(r.role_name) = 'STUDENT';

-- Correct legacy/non-seed jobs and applications to the recruiter's actual company_name.
UPDATE public.jobs j
   SET company = u.company_name
  FROM public.users u
 WHERE lower(j.recruiter_id) = lower(u.user_email)
   AND j.company IS DISTINCT FROM u.company_name;

UPDATE public.applications a
   SET company = j.company
  FROM public.jobs j
 WHERE a.job_id = j.job_id
   AND a.company IS DISTINCT FROM j.company;

-- Insert clean, realistic jobs with a deterministic 5/6 mix and varied dates.
WITH recruiter_targets AS (
    SELECT u.user_id,
           u.user_email,
           u.company_name,
           row_number() OVER (ORDER BY u.user_id) AS recruiter_index,
           count(j.job_id) AS existing_job_count
      FROM public.users u
      JOIN public.roles r ON r.role_id = u.role_id
      LEFT JOIN public.jobs j ON lower(j.recruiter_id) = lower(u.user_email)
     WHERE upper(r.role_name) = 'RECRUITER'
     GROUP BY u.user_id, u.user_email, u.company_name
),
job_slots AS (
    SELECT rt.user_id,
           rt.user_email,
           rt.company_name,
           rt.recruiter_index,
           rt.existing_job_count,
           CASE WHEN rt.recruiter_index % 2 = 0 THEN 5 ELSE 6 END AS target_count,
           slot
      FROM recruiter_targets rt
      CROSS JOIN generate_series(1, 6) AS slot
     WHERE slot <= CASE WHEN rt.recruiter_index % 2 = 0 THEN 5 ELSE 6 END
       AND slot > rt.existing_job_count
),
job_titles AS (
    SELECT title, row_number() OVER () AS title_index
      FROM (
          VALUES
              ('Software Development Engineer (SDE - I)'),
              ('Associate Software Engineer'),
              ('Graduate Engineer Trainee'),
              ('Junior Java Developer'),
              ('Full Stack Developer Trainee'),
              ('Data Analyst'),
              ('QA Automation Engineer'),
              ('Cloud Support Associate'),
              ('Business Analyst'),
              ('Systems Engineer'),
              ('Frontend Developer'),
              ('DevOps Engineer Trainee')
      ) AS titles(title)
)
INSERT INTO public.jobs (recruiter_id, company, title, salary, vacancy, posted_date)
SELECT js.user_email,
       js.company_name,
       jt.title,
       CASE (js.recruiter_index + js.slot) % 6
           WHEN 0 THEN '4 LPA'
           WHEN 1 THEN '5 LPA'
           WHEN 2 THEN '6 LPA'
           WHEN 3 THEN '8 LPA'
           WHEN 4 THEN '10 LPA'
           ELSE '12 LPA'
       END,
       CASE (js.recruiter_index + js.slot) % 5
           WHEN 0 THEN 10
           WHEN 1 THEN 15
           WHEN 2 THEN 20
           WHEN 3 THEN 25
           ELSE 30
       END,
       DATE '2026-11-18' + (((js.recruiter_index * 7 + js.slot * 3) % 36)::integer)
  FROM job_slots js
  JOIN job_titles jt
    ON jt.title_index = ((js.recruiter_index + js.slot - 2) % 12) + 1
 WHERE NOT EXISTS (
     SELECT 1
       FROM public.jobs j
      WHERE lower(j.recruiter_id) = lower(js.user_email)
        AND j.title = jt.title
 );

-- Seed exactly six unique applications per student using exact portal status values.
WITH ordered_students AS (
    SELECT u.user_id,
           u.user_email,
           u.user_name,
           u.register_number,
           p.department,
           p.cgpa,
           row_number() OVER (ORDER BY u.user_id) AS student_rn
      FROM public.users u
      JOIN public.roles r ON r.role_id = u.role_id
      LEFT JOIN public.student_profiles p ON p.user_email = u.user_email
     WHERE upper(r.role_name) = 'STUDENT'
),
ordered_jobs AS (
    SELECT j.job_id,
           j.recruiter_id,
           j.company,
           j.title,
           row_number() OVER (ORDER BY j.posted_date DESC, j.job_id) AS job_rn
      FROM public.jobs j
),
application_slots AS (
    SELECT s.user_id,
           s.user_email,
           s.user_name,
           s.register_number,
           s.department,
           s.cgpa,
           s.student_rn,
           slot
      FROM ordered_students s
      CROSS JOIN generate_series(1, 6) AS slot
)
INSERT INTO public.applications (
    job_id,
    student_id,
    student_name,
    roll_number,
    dept,
    cgpa,
    company,
    role,
    recruiter_id,
    status,
    applied_date
)
SELECT j.job_id,
       s.user_email,
       coalesce(p.name, s.user_name),
       s.register_number,
       coalesce(p.department, s.department),
       coalesce(p.cgpa::text, s.cgpa::text),
       j.company,
       j.title,
       j.recruiter_id,
       CASE
           WHEN s.slot IN (1, 3) THEN 'SELECTED'
           WHEN s.slot IN (2, 4) THEN 'REJECTED'
           ELSE 'PENDING'
       END,
       CURRENT_TIMESTAMP
  FROM application_slots s
  JOIN (
      SELECT count(*) AS job_count
        FROM public.jobs
  ) jc ON true
  JOIN ordered_jobs j
    ON j.job_rn = (((s.student_rn - 1) * 6 + s.slot - 1) % jc.job_count) + 1
  LEFT JOIN public.student_profiles p ON p.user_email = s.user_email
 WHERE NOT EXISTS (
     SELECT 1
       FROM public.applications a
      WHERE lower(a.student_id) = lower(s.user_email)
        AND a.job_id = j.job_id
 );

-- Verification output.
SELECT
    'Recruiter job counts' AS check_name,
    count(*) AS recruiter_count,
    count(*) FILTER (WHERE job_count = 5) AS recruiters_with_5_jobs,
    count(*) FILTER (WHERE job_count = 6) AS recruiters_with_6_jobs,
    count(*) FILTER (WHERE job_count NOT IN (5, 6)) AS recruiters_outside_range
  FROM (
      SELECT u.user_id,
             count(j.job_id) AS job_count
        FROM public.users u
        JOIN public.roles r ON r.role_id = u.role_id
        LEFT JOIN public.jobs j ON lower(j.recruiter_id) = lower(u.user_email)
       WHERE upper(r.role_name) = 'RECRUITER'
       GROUP BY u.user_id
  ) totals;

SELECT
    'Job title and company quality' AS check_name,
    count(*) FILTER (WHERE title LIKE '%PlacementX Seed%' OR title LIKE '%|%') AS placeholder_titles,
    count(*) FILTER (
        WHERE NULLIF(btrim(company), '') IS NULL
           OR lower(company) IN (
               SELECT lower(u.user_name)
                 FROM public.users u
                WHERE lower(u.user_name) <> lower(u.user_email)
           )
    ) AS person_name_or_blank_companies,
    count(DISTINCT posted_date) AS distinct_posted_dates
  FROM public.jobs;

SELECT
    'Student application counts' AS check_name,
    count(*) AS student_count,
    count(*) FILTER (WHERE application_count BETWEEN 5 AND 6) AS students_with_5_to_6,
    count(*) FILTER (WHERE application_count < 5 OR application_count > 6) AS students_outside_range
  FROM (
      SELECT u.user_id,
             count(a.app_id) AS application_count
        FROM public.users u
        JOIN public.roles r ON r.role_id = u.role_id
        LEFT JOIN public.applications a ON lower(a.student_id) = lower(u.user_email)
       WHERE upper(r.role_name) = 'STUDENT'
       GROUP BY u.user_id
  ) totals;

SELECT
    'Portal status counts' AS check_name,
    count(*) FILTER (WHERE status = 'SELECTED') AS selected_count,
    count(*) FILTER (WHERE status = 'REJECTED') AS rejected_count,
    count(*) FILTER (WHERE status = 'PENDING') AS pending_count,
    count(*) FILTER (WHERE status NOT IN ('SELECTED', 'REJECTED', 'PENDING')) AS unexpected_status_count
  FROM public.applications;

COMMIT;
