BEGIN;

-- Pre-flight: the live API sources accounts through role_id joined to roles.role_name.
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
END;
$$;

ALTER TABLE public.users
    ADD COLUMN IF NOT EXISTS register_number VARCHAR(32),
    ADD COLUMN IF NOT EXISTS batch_year VARCHAR(32),
    ADD COLUMN IF NOT EXISTS company_name VARCHAR(120);

CREATE UNIQUE INDEX IF NOT EXISTS uq_users_register_number
    ON public.users(register_number)
    WHERE register_number IS NOT NULL;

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
        RAISE EXCEPTION 'Expected 498 student accounts, found %', student_count;
    END IF;

    IF recruiter_count <> 54 THEN
        RAISE EXCEPTION 'Expected 54 recruiter accounts, found %', recruiter_count;
    END IF;
END;
$$;

-- Deterministic student numbering by user_id.
WITH ordered_students AS (
    SELECT u.user_id,
           row_number() OVER (ORDER BY u.user_id) AS rn
      FROM public.users u
      JOIN public.roles r ON r.role_id = u.role_id
     WHERE upper(r.role_name) = 'STUDENT'
),
student_values AS (
    SELECT user_id,
           CASE
               WHEN rn <= 166
                   THEN lpad((923823104000 + rn)::text, 12, '0')
               WHEN rn <= 332
                   THEN lpad((923823105000 + rn - 166)::text, 12, '0')
               ELSE
                   lpad((923823107000 + rn - 332)::text, 12, '0')
           END AS register_number
      FROM ordered_students
)
UPDATE public.users u
   SET register_number = s.register_number,
       batch_year = '2023 - 2027'
  FROM student_values s
 WHERE u.user_id = s.user_id;

-- Sync optional profile tables only where matching detail columns already exist.
DO $$
BEGIN
    IF to_regclass('public.student_profiles') IS NOT NULL
       AND EXISTS (
           SELECT 1
             FROM information_schema.columns
            WHERE table_schema = 'public'
              AND table_name = 'student_profiles'
              AND column_name = 'register_number'
       )
       AND EXISTS (
           SELECT 1
             FROM information_schema.columns
            WHERE table_schema = 'public'
              AND table_name = 'student_profiles'
              AND column_name = 'batch_year'
       ) THEN
        UPDATE public.student_profiles sp
           SET register_number = u.register_number,
               batch_year = u.batch_year
          FROM public.users u
         WHERE lower(sp.user_email) = lower(u.user_email);
    END IF;
END;
$$;

DO $$
BEGIN
    IF to_regclass('public.students') IS NOT NULL
       AND EXISTS (
           SELECT 1
             FROM information_schema.columns
            WHERE table_schema = 'public'
              AND table_name = 'students'
              AND column_name = 'roll_number'
       )
       AND EXISTS (
           SELECT 1
             FROM information_schema.columns
            WHERE table_schema = 'public'
              AND table_name = 'students'
              AND column_name = 'batch_year'
       ) THEN
        UPDATE public.students st
           SET roll_number = u.register_number,
               batch_year = u.batch_year
          FROM public.users u
         WHERE lower(st.email) = lower(u.user_email);
    END IF;
END;
$$;

-- Explicit recruiter mappings.
UPDATE public.users u
   SET company_name = CASE lower(u.user_email)
       WHEN 'awsrec01' THEN 'Amazon Web Services'
       WHEN 'tcsrec01' THEN 'Tata Consultancy Services'
       WHEN 'zohorec01' THEN 'Zoho Corporation'
   END
 WHERE lower(u.user_email) IN ('awsrec01', 'tcsrec01', 'zohorec01');

-- Deterministically assign the 51 remaining company names.
WITH remaining_recruiters AS (
    SELECT u.user_id,
           row_number() OVER (ORDER BY u.user_id) AS rn
      FROM public.users u
      JOIN public.roles r ON r.role_id = u.role_id
     WHERE upper(r.role_name) = 'RECRUITER'
       AND lower(u.user_email) NOT IN ('awsrec01', 'tcsrec01', 'zohorec01')
),
company_list AS (
    SELECT company_name,
           row_number() OVER () AS rn
      FROM (
          VALUES
              ('Infosys'),
              ('Wipro'),
              ('Cognizant (CTS)'),
              ('Accenture'),
              ('HCLTech'),
              ('Capgemini'),
              ('Tech Mahindra'),
              ('Microsoft'),
              ('Google'),
              ('Oracle'),
              ('IBM'),
              ('Cisco'),
              ('SAP Labs'),
              ('Adobe'),
              ('Salesforce'),
              ('Deloitte'),
              ('EY (Ernst & Young)'),
              ('PwC'),
              ('KPMG'),
              ('JPMorgan Chase'),
              ('Goldman Sachs'),
              ('Morgan Stanley'),
              ('Bank of America'),
              ('Wells Fargo'),
              ('Barclays'),
              ('Citi'),
              ('HSBC'),
              ('PayPal'),
              ('Stripe'),
              ('Razorpay'),
              ('Flipkart'),
              ('Swiggy'),
              ('Freshworks'),
              ('Chargebee'),
              ('Postman'),
              ('BrowserStack'),
              ('Atlassian'),
              ('Nvidia'),
              ('Intel'),
              ('Qualcomm'),
              ('Bosch'),
              ('Siemens'),
              ('Schneider Electric'),
              ('L&T Technology Services'),
              ('Larsen & Toubro (L&T)'),
              ('Ashok Leyland'),
              ('TVS Motor Company'),
              ('Caterpillar'),
              ('Honeywell'),
              ('Hyundai Motor India'),
              ('Saint-Gobain')
      ) AS companies(company_name)
)
UPDATE public.users u
   SET company_name = c.company_name
  FROM remaining_recruiters r
  JOIN company_list c ON c.rn = r.rn
 WHERE u.user_id = r.user_id;

-- Verification output.
SELECT
    'Students' AS check_name,
    count(*) AS total_students,
    count(DISTINCT register_number) AS distinct_register_numbers,
    count(*) FILTER (
        WHERE NULLIF(btrim(register_number), '') IS NULL
    ) AS blank_register_numbers,
    count(*) FILTER (
        WHERE batch_year <> '2023 - 2027'
           OR NULLIF(btrim(batch_year), '') IS NULL
    ) AS wrong_or_blank_batch_year
  FROM public.users u
  JOIN public.roles r ON r.role_id = u.role_id
 WHERE upper(r.role_name) = 'STUDENT';

SELECT
    'Recruiters' AS check_name,
    count(*) AS total_recruiters,
    count(*) FILTER (
        WHERE NULLIF(btrim(company_name), '') IS NULL
    ) AS blank_company_names,
    count(DISTINCT company_name) AS distinct_company_names
  FROM public.users u
  JOIN public.roles r ON r.role_id = u.role_id
 WHERE upper(r.role_name) = 'RECRUITER';

COMMIT;
