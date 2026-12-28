import { neon, type NeonQueryFunction } from '@neondatabase/serverless';

let ensured = false;

export function getSql(): NeonQueryFunction<false, false> | null {
  const url = process.env.DATABASE_URL;
  if (!url) return null;
  return neon(url);
}

/**
 * Creates the shared_items table on first use of a cold edge instance.
 * IF NOT EXISTS keeps this safe to run on every cold start.
 */
export async function ensureSharedTable(sql: NeonQueryFunction<false, false>) {
  if (ensured) return;
  await sql`
    CREATE TABLE IF NOT EXISTS shared_items (
      id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
      created_at timestamptz NOT NULL DEFAULT now(),
      updated_at timestamptz NOT NULL DEFAULT now(),
      type text NOT NULL CHECK (type IN ('template','glyph')),
      status text NOT NULL DEFAULT 'pending'
        CHECK (status IN ('pending','approved','rejected')),
      title text NOT NULL,
      description text NOT NULL DEFAULT '',
      handle text NOT NULL,
      email text NOT NULL DEFAULT '',
      github text NOT NULL DEFAULT '',
      payload jsonb NOT NULL,
      analysis jsonb NOT NULL DEFAULT '{}'::jsonb,
      content_hash text NOT NULL DEFAULT '',
      summary text NOT NULL DEFAULT '',
      capabilities text[] NOT NULL DEFAULT '{}',
      moderated_by text,
      moderated_at timestamptz,
      moderation_reason text NOT NULL DEFAULT '',
      ip_hash text NOT NULL DEFAULT '',
      downloads integer NOT NULL DEFAULT 0
    )
  `;
  await sql`
    CREATE INDEX IF NOT EXISTS shared_items_list_idx
      ON shared_items (status, type, created_at DESC)
  `;
  ensured = true;
}

let feedbackEnsured = false;

/** Same lazy-create pattern as ensureSharedTable; runs once per cold edge. */
export async function ensureFeedbackTable(sql: NeonQueryFunction<false, false>) {
  if (feedbackEnsured) return;
  await sql`
    CREATE TABLE IF NOT EXISTS feedback (
      id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
      created_at timestamptz NOT NULL DEFAULT now(),
      category text NOT NULL DEFAULT 'other'
        CHECK (category IN ('bug','idea','other')),
      message text NOT NULL,
      contact text NOT NULL DEFAULT '',
      app_version text NOT NULL DEFAULT '',
      version_code integer NOT NULL DEFAULT 0,
      flavor text NOT NULL DEFAULT '',
      device text NOT NULL DEFAULT '',
      android_release text NOT NULL DEFAULT '',
      sdk_int integer NOT NULL DEFAULT 0,
      client_time bigint NOT NULL DEFAULT 0,
      image_mime text NOT NULL DEFAULT '',
      image_data text NOT NULL DEFAULT '',
      raw jsonb NOT NULL DEFAULT '{}'::jsonb
    )
  `;
  await sql`
    ALTER TABLE feedback ADD COLUMN IF NOT EXISTS image_mime text NOT NULL DEFAULT ''
  `;
  await sql`
    ALTER TABLE feedback ADD COLUMN IF NOT EXISTS image_data text NOT NULL DEFAULT ''
  `;
  await sql`
    CREATE INDEX IF NOT EXISTS feedback_list_idx
      ON feedback (created_at DESC)
  `;
  feedbackEnsured = true;
}

export function canonicalJson(value: unknown): string {
  if (value === null || typeof value !== 'object') return JSON.stringify(value);
  if (Array.isArray(value)) {
    return '[' + value.map(canonicalJson).join(',') + ']';
  }
  const keys = Object.keys(value as Record<string, unknown>).sort();
  const pairs = keys.map((k) => `${JSON.stringify(k)}:${canonicalJson((value as Record<string, unknown>)[k])}`);
  return '{' + pairs.join(',') + '}';
}

export async function sha256Hex(input: string): Promise<string> {
  const buf = await crypto.subtle.digest('SHA-256', new TextEncoder().encode(input));
  return Array.from(new Uint8Array(buf))
    .map((b) => b.toString(16).padStart(2, '0'))
    .join('');
}

/** Bearer auth — accepts ADMIN_TOKEN, falls back to CRASH_ADMIN_TOKEN. */
export function isAdmin(req: Request): boolean {
  const h = req.headers as any;
  const auth =
    typeof h.get === 'function' ? h.get('authorization') ?? '' : h['authorization'] ?? '';
  const token = auth.startsWith('Bearer ') ? auth.slice(7) : '';
  if (!token) return false;
  const allowed = [process.env.ADMIN_TOKEN, process.env.CRASH_ADMIN_TOKEN].filter(Boolean);
  return allowed.includes(token);
}
