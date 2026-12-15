# Security policy

Seeker is pre-1.0; security fixes land on `main`.

## Reporting a vulnerability

Please use GitHub's private vulnerability reporting: open the repository's
**Security** tab and choose **Report a vulnerability**. Do not open a public
issue for anything that could let another app act without the user's intent.

Include the affected version or commit, Android version, steps to reproduce and
the impact you expect. Please redact device serials, notification contents and
any personal data.

## Scope

In scope:

- The accessibility service, overlay windows and touch handling
  (`overlay/`).
- Action dispatch and capability checks (`core/action/`).
- Backup import (`core/BackupManager.kt`) and stored preferences.
- The settings, sound and icon synthesis paths.

Out of scope:

- Issues that require a rooted device or a modified system.
- Third-party apps that Seeker can launch or control.

## Design commitments

- No `INTERNET` permission, no ads, no analytics, no accounts.
- Screen content is read only to locate a Force stop control when the user
  presses a Current-app button, and is never stored or transmitted.
- Notification access is optional and used only for the Now-playing ring and
  clearing notifications.
