# Hosted build reliability

The Alpha.11 hosted run 48691396249 failed before compilation while resolving the pinned Kotlin Compose plugin marker 2.2.10. A previous workflow had also failed on this marker. The locally cached published marker POM names org.jetbrains.kotlin:compose-compiler-gradle-plugin:2.2.10 as its implementation.

Use the exact plugin-resolution rule in settings.gradle.kts to select that module directly, retaining the original requested version. Exclude the Kotlin group from the Google plugin repository; continue to use the existing Maven Central and Gradle Plugin Portal repositories. This removes an unnecessary marker lookup and inappropriate repository query, but is not proof that remote repository availability has been fixed. Application dependency repositories and pinned versions are unchanged. Verify the full local build, resolved runtime input inventory and both hosted jobs. Do not disable checks or downgrade dependencies to force a pass.

The smoke helper preserves the original failure if diagnostic collection also fails. Hosted failures retain only the scoped foreground activity receipt (one-day retention); no screenshot, raw UI hierarchy, family data or device log is uploaded by this step. Existing strict acceptance assertions and disposable-emulator restrictions remain unchanged.

Reference: https://docs.gradle.org/current/userguide/plugins_intermediate.html
