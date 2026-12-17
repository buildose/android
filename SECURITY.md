# Security Policy

## Supported Versions

Security fixes apply to the latest version on the default branch (`main`).

## Reporting a Vulnerability

**Please do not open a public GitHub issue for security vulnerabilities.**

If you discover a security issue in Buildose Android (including OAuth 2.1 / PKCE token handling, deep-link validation, biometric/credential integration, GraphQL transport, or APK configuration):

1. Use **GitHub Private Vulnerability Reporting** (`Security` -> `Advisories` -> `Report a vulnerability`) if enabled on this repository, **or**
2. Contact the Buildose team privately at **security@buildose.com**.

Please include:
- A description of the vulnerability and potential impact
- Steps to reproduce or a minimal proof of concept
- Affected app version / commit SHA and Android OS version (if applicable)

## Security Architecture Notes

- Authentication uses OAuth 2.1 Authorization Code flow with mandatory PKCE (`com.buildose.android://oauth2redirect`).
- Access and refresh tokens are encrypted locally via DataStore + Google Tink AEAD (`AES256_GCM` master key backed by Android Keystore).
- Production release builds enable R8 code shrinking and resource shrinking (`isMinifyEnabled = true`, `isShrinkResources = true`). Release keystores (`*.jks`, `*.keystore`) and `local.properties` must never be committed.
