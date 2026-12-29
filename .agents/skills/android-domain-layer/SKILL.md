---
name: android-domain-layer
description: Use for Kotlin business models, repository contracts, use cases and dependencies between Wandering Table domain modules.
---

# Domain contracts

Select the owner by business capability independently of screens. Use :domain:<area> with wanderingtable.domain.module, Kotlin/JVM, api(:core:domain) and coroutines for Flow<Result<T>>. Keep Android, Hilt, Room, Compose, transport and implementation types out.

- auth owns Session and AuthRepository. It exports user via api because Session and sign-up expose User. user owns User, Role, profile, stats, favorites and UserRepository.
- game groups types under model and repository first, then catalog, event, table or history as appropriate. For example, use model/history/GameHistoryPage.kt and repository/event/GameEventRepository.kt. Keep independent GameRepository, GameEventRepository (including history) and ClubTableRepository contracts.
- news owns feed and post models. Keep document IDs as strings.
- notification owns push, device, channel, settings and feed contracts. remote-ui owns variants, actions, validation and document access contracts. Both export :core:deeplink for public types.

These are the only subject dependencies. Refer to other areas by ID when possible. Keep screen coordination in ViewModels and introduce a use case only for reusable business logic. Keep new shared Result helpers and common exceptions in :core:domain. Use ru.gohasoft.wanderingtable.domain.<area> (remoteui), with model, repository and optional push, usecase or exception packages. One named top-level type per matching file, including tests. Preserve nested sealed variants. Test behavior and update all consumers and fakes when moving a contract.
