# Contributing to Rabitar

## Code Style
- Follow official Kotlin coding conventions (`kotlin.code.style=official`).
- Keep Composables small, reusable, and stateless where possible.
- Use `Theme.kt` tokens (`RabitarLime`, `RabitarDark`, `RabitarBackground`, etc.) instead of hardcoded hex colors.

## Branching & Commits
- `main`: Production-ready code.
- `feat/<feature-name>`: New features.
- `fix/<bug-name>`: Bug fixes.
- Write clear, concise commit messages (e.g., `feat: add Firebase Auth login`).

## Pull Requests
- Ensure the project compiles cleanly without new lint warnings.
- Do not commit `google-services.json`, keystores (`*.jks`), or `local.properties`.
