---
name: android-module-structure
description: Module layout, dependency rules, and Gradle convention plugins for Android and Kotlin Multiplatform (KMP) projects. Use this skill whenever setting up a new Android project, deciding where a new module should live, asking "how should I structure this", creating a new feature module, adding a core submodule, configuring Gradle convention plugins, working with version catalogs, or making any decision about project-level architecture. Trigger on phrases like "set up the project", "add a module", "create a feature", "how should I structure", "project structure", "convention plugin", "build-logic", or "where does X live".
---

# Wandering Table modules

Use Gradle paths in settings.gradle.kts. The composition root is :app. Only :app may directly include :data:* with implementation. Keep Android entry points there or in their owning library. Never inject DAOs in the app.

- :feature:* uses individual :domain:* contracts, :core:domain, :core:deeplink, presentation, uikit and the player as needed. Check both compile and runtime paths for other features and Data. Auth screens only see auth and user contracts.
- :domain:* follows android-domain-layer. Shared :core:domain contains Result, flow helpers and AppException types only.
- :data:* follows android-data-layer. Depend on the matching Domain and required infrastructure. Auth also uses user models. Never import another implementation, feature or UI.
- :core:data, :core:network and :core:image provide reusable infrastructure independent of subject contracts. :core:presentation uses common contracts and deeplink. :core:remote-compose plays documents using :domain:remote-ui without storage or network dependencies.
- :remote-ui:authoring uses remote-ui contracts and exports deeplink for the DSL. Keep publishing and preview tools independent of Data.
- No database modules, aggregate contract exports or cycles. Use api for public signature types, implementation for internals and appropriate test configurations for fixtures.

Use wanderingtable.android.application, .android.library, .domain.module, .compose and .hilt from build-logic/convention and dependencies from gradle/libs.versions.toml. Keep JVM 11 library compatibility. Verify changes with Gradle check, affected tests and :app:assembleDebug. During the transition follow the order and temporary dependencies in DATA_DOMAIN_MODULARIZATION.md.
