## Summary
Describe what this pull request changes and why.

## Related Issues
Closes #

## Changes Made
- 

## Offline & Privacy Checklist
- [ ] No `INTERNET`, `ACCESS_NETWORK_STATE`, or `MANAGE_EXTERNAL_STORAGE` permission introduced.
- [ ] No analytics, ads, cloud SDKs, or secrets committed.
- [ ] Application ID remains `com.arisu.gallery`.
- [ ] Originals are never silently overwritten.
- [ ] Heavy work stays off the main thread.

## Verification
- [ ] `./gradlew testDebugUnitTest` passed
- [ ] `./gradlew lintDebug` passed (`0` errors)
- [ ] `./gradlew assembleDebug assembleRelease bundleRelease` succeeded
- [ ] Physical device tested (device / Android version):
