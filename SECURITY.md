# Security Policy

## Reporting a Vulnerability
If you discover a security issue in Rabitar, please report it privately to the maintainers instead of opening a public issue.

## Secret Management
- Never commit `app/google-services.json`, signing keystores (`*.jks`, `*.keystore`), or API keys to version control.
- Use `local.properties` or environment variables for sensitive build-time configuration.
- Firebase Security Rules must restrict user profile and resume access to authenticated owners only.
