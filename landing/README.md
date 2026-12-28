# Landing site operations

Vercel is the primary deployment control plane for this landing site and its API.
Use the Vercel project `dvorinkas-projects/nothing-modes` (root directory `landing`)
as the source of truth when repairing or redeploying the admin surface.

Hostnames:

- `https://nothing-modes.vercel.app` - Vercel deployment URL and API/admin control plane.
- `https://nothing-modes-infos-team.tdvorak.dev` - public branded entry point served through
  the self-hosted Runway deployment behind Cloudflare, including the static `/fdroid/`
  repository. Do not treat the Vercel deployment as stale while this branded entry exists.

Runway is the second, self-hosted hosting target for the landing site and F-Droid mirror
(project config lives in gitignored `landing/.runway/project.json`; deploy with `runway deploy`
from `landing/`). Vercel remains the source of truth for the serverless API and admin surface.

Required Vercel environment variables for both Production and Preview:

- `DATABASE_URL` - Neon Postgres connection string (secret; never commit it).
- `ADMIN_TOKEN` or `CRASH_ADMIN_TOKEN` - bearer token used by `/admin` and moderation agents.

Notification variables required when crash/feedback email alerts are enabled:

- `RESEND_API_KEY`
- `CRASH_NOTIFY_EMAIL`
- `FEEDBACK_NOTIFY_EMAIL`

Crash and feedback rows are always stored. Email is best-effort and deduplicated
for one hour so crash loops do not spam the recipient.

Post-deploy smoke checks:

```sh
curl -i https://nothing-modes-infos-team.tdvorak.dev/api/feedback   # expect 401 without a token, not 500
curl -i https://nothing-modes-infos-team.tdvorak.dev/api/crashes    # expect 401 without a token, not 500
```

Then sign in at `https://nothing-modes-infos-team.tdvorak.dev/admin` and verify the Crash reports,
Submissions, and Feedback tabs load live Neon rows.
