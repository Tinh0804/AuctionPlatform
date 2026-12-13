---
name: secrets-and-external-access
description: "Never read .env secrets, commit credentials, or bypass authentication, sandbox, or CAPTCHA checks."
type: constraint
applies_when: [always]
priority: critical
enforcement: hard
on_violation: stop-and-escalate
---

# Secrets and External Access

1. **No `.env` Reading Without Approval:** Never inspect `.env`, `.env.*`, `deploy/.env`, keystores, or credential dumps unless the user explicitly grants permission for a specific debugging need.
2. **No Hardcoded or Committed Secrets:** Never hardcode or commit JWT signer keys, database passwords, Cloudinary keys, VNPay/MoMo merchant secrets, Firebase admin credentials, or user passwords/PINs. Use `@ConfigurationProperties` bound from environment variables.
3. **Access Control Boundaries:** Never bypass authentication (`@PreAuthorize`, JWT verification, WebSocket channel ownership checks), sandbox limits, network restrictions, or CAPTCHA/anti-bot gates.
