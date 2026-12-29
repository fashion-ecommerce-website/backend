---
name: deliver-feature
description: >-
  End-to-end delivery workflow for FIT Backend. Activate when the user gives a
  feature requirement, enhancement, or bug fix to implement, test, regression
  test, and open a GitHub Pull Request (MR) against main.
---

# Deliver Feature — End-to-End Workflow

Follow this procedure whenever implementing a requirement or bug fix from start to Pull Request. Project coding standards and guardrails are defined in `AGENTS.md`.

---

## Workflow Overview

| Phase | Goal | Exit Gate |
| :--- | :--- | :--- |
| **1. Analyze** | Understand requirement & affected modules | Scope and edge cases are clear |
| **2. Branch** | Isolate work off `main` | New `feat/...` or `fix/...` branch checked out |
| **3. Implement** | Write production code & migrations | Compiles cleanly, follows `AGENTS.md` |
| **4. Test** | Add unit/controller tests | Targeted tests pass |
| **5. Regression** | Verify nothing existing broke | Full `mvn test` passes 100% |
| **6. Review & Commit** | Clean, scoped commit | Diff checked, no secrets or unrelated files |
| **7. Pull Request** | Push & open PR on GitHub | PR created targeting `main` with full report |

---

## Step-by-Step Procedure

### 1. Analyze Requirement & Impact
- Read the user's requirement carefully and inspect the relevant module(s) under `src/main/java/com/spring/fit/backend/<module>/`.
- Identify affected layers: Controller, DTOs, Service, Repository, Liquibase schema, Redis cache, and Security rules.
- If a critical requirement is ambiguous (e.g., API contract, permission role, or business rule), ask concise clarifying questions **before** coding.

### 2. Create a Dedicated Branch
- Check `git status` first. Keep any unrelated local changes untouched.
- Create a new branch from the latest `main` (never commit directly to `main`):
  ```powershell
  git fetch origin main
  git checkout -b feat/<kebab-case-summary> origin/main
  ```
  Use `fix/<kebab-case-summary>` for bug fixes, `refactor/<...>` for refactoring, or `chore/<...>` for tooling/config.

### 3. Implement Changes
- Follow all conventions in `AGENTS.md`:
  - Constructor injection via `@RequiredArgsConstructor` + `private final`.
  - Thin controllers under `/api/...` returning `ResponseEntity<T>` and `PageResult<T>` for pagination.
  - Input validation with Jakarta Validation (`@Valid`, `@NotBlank`, `@Min`, `@Max`, ...).
  - Throw `ErrorException(HttpStatus.<STATUS>, "message")` for business errors.
  - Add `@CacheEvict` if mutating cached entities.
- If DB schema or seed data changes, create a **new** versioned SQL file in `src/main/resources/db/changelog/changes/vX.Y.Z_<description>.sql` and include it in `src/main/resources/db/changelog/db.changelog-master.xml`. Never edit existing changelog files.

### 4. Write Automated Tests
- Add or update tests under `src/test/java/com/spring/fit/backend/<module>/...`:
  - **Service unit tests** (`@ExtendWith(MockitoExtension.class)`): happy paths, edge cases, and `ErrorException` status/message assertions.
  - **Controller tests** (`@WebMvcTest` + `@MockitoBean`): request validation, HTTP status codes, JSON payload, and auth checks.
  - **Bug fixes**: include a regression test that would have failed before the fix.
- For `@SpringBootTest` tests, always annotate with `@ActiveProfiles("test")` so tests run against the self-contained H2 profile in `src/test/resources/application-test.properties`.

### 5. Run Targeted & Full Regression Tests
1. Run targeted tests for the changed module:
   ```powershell
   mvn test -Dtest=<TestClassName>
   ```
2. Run the full regression test suite:
   ```powershell
   mvn test
   ```

> [!CAUTION]
> Every test in the suite must pass (`Failures: 0, Errors: 0`). Never use `-DskipTests` to bypass failures.

### 6. Self-Review & Commit
- Inspect `git status` and `git diff` to verify:
  - Only files belonging to the current requirement are staged.
  - Zero secrets or forbidden files (`account.txt`, `.env*`, `*_accessKeys.csv`, `*.csv`) are staged.
  - No leftover debug logs, dead code, or accidental edits.
- Commit using Conventional Commits (`feat: ...`, `fix: ...`, `test: ...`, `refactor: ...`, `chore: ...`).

### 7. Push & Open Pull Request
- Push the branch to `origin`:
  ```powershell
  git push -u origin <branch-name>
  ```
- Create the Pull Request targeting `main` using GitHub CLI (`gh`), following `.github/pull_request_template.md`:
  ```powershell
  gh pr create --base main --title "<type>: <concise title>" --body "<structured PR description>"
  ```
- **Auto-delete branch after merge:** PR branches must be deleted automatically once merged (ensure GitHub repo setting *Automatically delete head branches* is enabled; if asked to merge via CLI, always pass `--delete-branch`, e.g. `gh pr merge <pr-number> --squash --delete-branch`).
- Report back to the user with:
  - PR link
  - Concise summary of changes
  - Exact test & regression test results (`Tests run / Failures / Errors`)
