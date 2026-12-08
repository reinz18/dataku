# DATAKU v1.0.4 release checklist

CI APK and AAB are test artifacts unless signed with a privately managed production key. Existing installations signed with the debug key cannot be upgraded in place with a different key. Do not distribute debug-signed builds as production releases. Keep production keystore and passwords outside Git. Configure keystore.properties locally or via protected CI secrets; never commit them.

Before public release: verify signatures, test upgrade and Room migrations on Android 8–15, profile battery and memory, validate VPN consent and revoke, review Google Play declarations for VPN, foreground services and QUERY_ALL_PACKAGES. Publish privacy policy with developer contact and actual distribution practices. Review backup behavior. No production signing or Play approval is implied by CI success.

Install the same APK variant as the existing installation for testing. AAB is intended for bundle distribution, not direct installation.
