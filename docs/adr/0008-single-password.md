# ADR 0008 — A single password opens Mindora

- **Status:** Accepted
- **Date:** 2026-12-20

## Context

Mindora is about to be deployed on a public URL. It has one user. Everything behind `/api` is
personal data that must not be readable or writable by anyone else. The learner wants the simplest
protection: type a password once per device, then forget about it.

## Decision

- **One password, no accounts.** `mindora.auth.password` is required configuration: it is never
  committed (a local, Git-ignored settings file; an environment variable when deployed), and the
  application does not start without it.
- `POST /api/session` with the right password sets a **cookie valid for a year**: an HMAC of a fixed
  message keyed by the password. It survives restarts, needs no session storage, and changing the
  password signs every device out. It is HttpOnly, SameSite=Lax, and Secure over HTTPS.
- **A servlet filter** answers 401 to every `/api` request without the cookie, except
  `/api/session`. The web app's files and the API documentation stay public: the code is public.
- SameSite=Lax keeps other sites from sending the cookie with their requests, which protects the API
  against CSRF without tokens. A wrong password costs a one-second delay, to slow down guessing.
- The frontend shows a password screen until the session is open, and again on any 401.

## Alternatives considered

- **Spring Security with form login, sessions and CSRF tokens.** The standard choice for real users,
  but heavy for one shared password; it remains the path if accounts are ever needed.
- **A private network (Tailscale) instead of a password.** No code at all, but every device needs the
  VPN, and there is no public URL.

## Consequences

- The protection is only as strong as the password: the deployed one should not be guessable.
- A stolen cookie works until the password changes; there is no per-device sign-out.
- Integration tests send the session cookie by default; the session's own tests do not.
