BEGIN;

-- Compatible detail columns for account-list API responses.
ALTER TABLE public.users
    ADD COLUMN IF NOT EXISTS roll_number varchar(12),
    ADD COLUMN IF NOT EXISTS register_number varchar(12),
    ADD COLUMN IF NOT EXISTS batch_year varchar(20),
    ADD COLUMN IF NOT EXISTS company_name varchar(100);

ALTER TABLE public.student_profiles
    ADD COLUMN IF NOT EXISTS roll_number varchar(12),
    ADD COLUMN IF NOT EXISTS register_number varchar(12),
    ADD COLUMN IF NOT EXISTS batch_year varchar(20);

ALTER TABLE public.students
    ADD COLUMN IF NOT EXISTS register_number varchar(12),
    ADD COLUMN IF NOT EXISTS batch_year varchar(20);

DO $$
BEGIN
    IF (SELECT count(*)
          FROM public.users u
          JOIN public.roles r ON r.role_id = u.role_id
         WHERE upper(r.role_name) = 'STUDENT') <> 498 THEN
        RAISE EXCEPTION 'Expected 498 STUDENT accounts, found %',
            (SELECT count(*)
               FROM public.users u
               JOIN public.roles r ON r.role_id = u.role_id
              WHERE upper(r.role_name) = 'STUDENT');
    END IF;

    IF (SELECT count(*)
          FROM public.users u
          JOIN public.roles r ON r.role_id = u.role_id
         WHERE upper(r.role_name) = 'RECRUITER') <> 54 THEN
        RAISE EXCEPTION 'Expected 54 RECRUITER accounts, found %',
            (SELECT count(*)
               FROM public.users u
               JOIN public.roles r ON r.role_id = u.role_id
              WHERE upper(r.role_name) = 'RECRUITER');
    END IF;
END;
$$;

-- Assign unique 12-digit register numbers and the 2023-2027 batch.
WITH ordered_students AS (
    SELECT u.user_id,
           u.user_email,
           row_number() OVER (ORDER BY u.user_id) AS rn
      FROM public.users u
      JOIN public.roles r ON r.role_id = u.role_id
     WHERE upper(r.role_name) = 'STUDENT'
),
seeded_students AS (
    SELECT user_id,
           user_email,
           CASE
               WHEN rn <= 166 THEN lpad((923823104000 + rn)::text, 12, '0')
               WHEN rn <= 332 THEN lpad((923823105000 + rn - 166)::text, 12, '0')
               ELSE lpad((923823107000 + rn - 332)::text, 12, '0')
           END AS register_number
      FROM ordered_students
)
UPDATE public.users u
   SET roll_number = s.register_number,
       register_number = s.register_number,
       batch_year = '2023 - 2027'
  FROM seeded_students s
 WHERE u.user_id = s.user_id;

WITH ordered_students AS (
    SELECT u.user_id,
           u.user_email,
           row_number() OVER (ORDER BY u.user_id) AS rn
      FROM public.users u
      JOIN public.roles r ON r.role_id = u.role_id
     WHERE upper(r.role_name) = 'STUDENT'
),
seeded_students AS (
    SELECT user_id,
           user_email,
           CASE
               WHEN rn <= 166 THEN lpad((923823104000 + rn)::text, 12, '0')
               WHEN rn <= 332 THEN lpad((923823105000 + rn - 166)::text, 12, '0')
               ELSE lpad((923823107000 + rn - 332)::text, 12, '0')
           END AS register_number
      FROM ordered_students
)
UPDATE public.student_profiles sp
   SET roll_number = s.register_number,
       register_number = s.register_number,
       batch_year = '2023 - 2027'
  FROM seeded_students s
 WHERE lower(sp.user_email) = lower(s.user_email);

-- Keep the legacy students table consistent for any linked account.
WITH student_numbers AS (
    SELECT u.user_id,
           u.user_email,
           u.roll_number,
           u.register_number,
           u.batch_year
      FROM public.users u
)
UPDATE public.students st
   SET roll_number = sn.roll_number,
       register_number = sn.register_number,
       batch_year = sn.batch_year
  FROM student_numbers sn
 WHERE lower(st.email) = lower(sn.user_email);

-- Explicitly seed the three known recruiter company names.
UPDATE public.users u
   SET company_name = CASE lower(u.user_email)
       WHEN 'awsrec01' THEN 'Amazon Web Services'
       WHEN 'tcsrec01' THEN 'Tata Consultancy Services'
       WHEN 'zohorec01' THEN 'Zoho Corporation'
   END
 WHERE lower(u.user_email) IN ('awsrec01', 'tcsrec01', 'zohorec01');

-- Assign the remaining 51 recruiters distinct top-company names.
WITH remaining_recruiters AS (
    SELECT u.user_id,
           row_number() OVER (ORDER BY u.user_id) AS rn
      FROM public.users u
      JOIN public.roles r ON r.role_id = u.role_id
     WHERE upper(r.role_name) = 'RECRUITER'
       AND lower(u.user_email) NOT IN ('awsrec01', 'tcsrec01', 'zohorec01')
),
top_companies AS (
    SELECT company_name, row_number() OVER () AS rn
      FROM (
          VALUES
              ('Infosys'),
              ('Wipro'),
              ('Cognizant'),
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
              ('EY'),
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
              ('Larsen & Toubro'),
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
  JOIN top_companies c ON c.rn = r.rn
 WHERE u.user_id = r.user_id;

-- Verification inside the transaction.
SELECT
    'Student register numbers' AS check_name,
    count(*) AS row_count,
    count(*) FILTER (WHERE NULLIF(btrim(register_number), '') IS NULL) AS missing_register_numbers,
    count(*) FILTER (WHERE NULLIF(btrim(batch_year), '') IS NULL) AS missing_batch_year
  FROM public.users u
  JOIN public.roles r ON r.role_id = u.role_id
 WHERE upper(r.role_name) = 'STUDENT';

SELECT
    'Duplicate student register numbers' AS check_name,
    count(*) AS duplicate_register_number_rows
  FROM (
      SELECT register_number
        FROM public.users u
        JOIN public.roles r ON r.role_id = u.role_id
       WHERE upper(r.role_name) = 'STUDENT'
         AND NULLIF(btrim(register_number), '') IS NOT NULL
       GROUP BY register_number
      HAVING count(*) > 1
  ) duplicates;

SELECT
    'Recruiter company names' AS check_name,
    count(*) AS row_count,
    count(*) FILTER (WHERE NULLIF(btrim(company_name), '') IS NULL) AS missing_company_names
  FROM public.users u
  JOIN public.roles r ON r.role_id = u.role_id
 WHERE upper(r.role_name) = 'RECRUITER';

SELECT
    'Duplicate recruiter company names' AS check_name,
    count(*) AS duplicate_company_name_rows
  FROM (
      SELECT company_name
        FROM public.users u
        JOIN public.roles r ON r.role_id = u.role_id
       WHERE upper(r.role_name) = 'RECRUITER'
         AND NULLIF(btrim(company_name), '') IS NOT NULL
       GROUP BY company_name
      HAVING count(*) > 1
  ) duplicates;

COMMIT;
