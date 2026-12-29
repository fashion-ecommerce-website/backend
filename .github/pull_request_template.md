## Summary

<!-- Short summary of the requirement or bug fix and what this PR changes. -->

## Type of Change

- [ ] `feat` — New feature
- [ ] `fix` — Bug fix
- [ ] `refactor` — Code refactoring (no behavior change)
- [ ] `test` — Adding or updating tests
- [ ] `chore` / `ci` — Tooling, config, or CI/CD

## Key Changes

- **API / Controller:**
- **Service / Business Logic:**
- **Database / Liquibase:** *(N/A or list new `vX.Y.Z_*.sql` changelog)*

## Test & Regression Results

- **Targeted Tests:** `mvn test -Dtest=<TestClass>` — PASS
- **Full Regression Suite:** `mvn test` — `X` run, `0` failures, `0` errors

## Checklist

- [ ] Code follows conventions in `AGENTS.md`
- [ ] Unit / Controller tests added for new logic & edge cases
- [ ] Full regression test suite (`mvn test`) passes locally
- [ ] No previously applied Liquibase changelogs were modified
- [ ] No secrets or sensitive files (`account.txt`, `.env*`, `*.csv`) included
