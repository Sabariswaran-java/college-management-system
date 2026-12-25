# PlacementX backend configuration

Tomcat connects to PostgreSQL using `PLACEMENT_DB_PASSWORD`. Set `PLACEMENT_DB_URL`
and `PLACEMENT_DB_USER` on the Tomcat process when the defaults do not match the
deployment. The backend fails explicitly when the password is not configured.

Apply the database migrations to `placementx_db` before using profile writes or
application status updates:

```powershell
psql -d placementx_db `
  -f database/migrations/001_application_status_timestamp.sql `
  -f database/migrations/002_student_profiles.sql
```

The frontend calls the servlet API at the `window.TOMCAT_URL` configured in
`../placementx-frontend/views/index.html`. Mutations are displayed as saved only
after a subsequent API read confirms their PostgreSQL state.
