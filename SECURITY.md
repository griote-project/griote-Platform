# Security policy

## Reporting a vulnerability

Please do not open a public issue for a security problem.

Report it privately, either:

- through GitHub: **Security** → **Report a vulnerability** on this repository (private
  vulnerability reporting), or
- by e-mail to **contact@griote-project.org**, with "Security" in the subject.

Give the steps to reproduce it, what an attacker gains, and the version or commit you tested.
We acknowledge a report within a few days, keep you informed while we fix it, and credit you in
the fix if you wish. Please give us reasonable time to deploy a fix before you disclose it.

## What is in scope

The code of this repository and the production site it deploys (`griote-project.org` and its
API). Testing must stay non-destructive: no denial of service, no access to other people's data
beyond what is needed to prove the problem, no social engineering of members or of the team.

## Supported versions

Only what runs in production, that is the latest commit of `main`, is supported.
