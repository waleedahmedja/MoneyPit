# Security Policy

## Supported versions

Only the latest release receives fixes.

## Reporting a vulnerability

Please do **not** open a public issue for a security problem.

Use GitHub's private reporting instead: open the repository's **Security** tab, choose
**Report a vulnerability**, and describe what you found and how to reproduce it. Please do not
attach real financial records or real backup files; made-up example data is perfect.

You can expect a first reply within a few days. Once a fix is released you will be credited
in the changelog, unless you prefer to stay anonymous.

## What counts

Money Pit works offline and keeps its data on your phone, so the main risks are things like:

- another app being able to read your records, backups or restore snapshots
- a crafted backup file that crashes the app, or damages your data when it is restored
- any way to make the app send information over a network
- a problem in a library the app depends on

## What does not count

Maths or display mistakes are normal bugs, not security issues. Please report those as regular
issues. Backup files being readable, unencrypted text is documented behaviour (see the Privacy
Policy), not a vulnerability, although ideas for optional encrypted backups are welcome as a
feature request.
