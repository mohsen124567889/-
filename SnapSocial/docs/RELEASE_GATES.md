# Release Gates

A build is not a release. Production rollout is blocked until all gates pass.

1. Email signup, verification, sign-in, password reset and account deletion tested end-to-end.
2. Authorization tests prove cross-account reads/writes fail for every private resource.
3. E2EE protocol and Android library selected after security review; known-answer, tampering, replay, device rotation and multi-device tests pass.
4. R2 bucket is private; upload/download authorization is scoped, expiring and ownership-checked.
5. No secrets or private content in APK, logs, analytics, crash reports or push payloads.
6. MASVS-aligned mobile assessment and API penetration test completed; no unresolved critical/high findings.
7. Backup restore, data export/deletion, abuse reports and incident response tested.
8. Load, battery, network-loss and Android-version compatibility tests pass.
9. Privacy policy, data inventory, retention schedule and Saudi PDPL review completed.
10. Release signing key stored outside source control; reproducible release process and rollback plan documented.
