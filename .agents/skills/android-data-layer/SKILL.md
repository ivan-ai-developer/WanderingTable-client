---
name: android-data-layer
description: |
  Data layer patterns for Android - data sources, repositories, DTOs, mappers, Room entities (DBO - Database Object), Retrofit HttpClient, safe call helpers, token storage, and offline-first. Use this skill whenever writing or reviewing a data source or repository, creating DTOs or Room entities, writing mappers, setting up the Retrofit HttpClient, handling network errors, or implementing token refresh. Trigger on phrases like "create a repository", "create a data source", "add a DAO", "Retrofit client", "write a mapper", "DTO", "Room entity", "network call", "token storage", or "offline-first".
---

# Data implementations

Implement the owning :domain:<area> contracts in :data:<area> under ru.gohasoft.wanderingtable.data.<area> (remoteui). Use internal implementations named by behavior, constructor injection and one Hilt binding per contract. Use local, remote, repository, mapper and di as top-level packages. In :data:game group by catalog, event, table or history inside each layer, e.g. remote/event/api, remote/event/dto, local/event/dao, local/event/dbo, mapper/history and repository/catalog. Share one local/LocalDataSource for GameDatabase and one remote/RemoteDataSource for all game APIs across the three repositories. Keep shared bindings in di. One top-level type per matching file, including tests.

- Use ResultFlow only in repositories. Wrap source operations with withErrorHandling and preserve cancellation. Map DTOs and DBOs separately. Drop unsupported list rows, report invalid single objects. Offline-first reads expose Room Flow during refresh and preserve cached values on failure.
- Use qualified Retrofit from :core:network, plain for public auth and authenticated for protected requests. Preserve SkipBodyLogging. Token handling belongs to auth, account and cleaner contracts to :core:data.
- Each owner keeps its own storage. Use one lazy singleton Room instance per file, internal database, DAOs, entities and relations. Use Room implementation dependencies and KSP. Export schema v1 in the owner. No database modules, cross-database queries, legacy migrations or destructive fallback. Test with a clean installation during this pre-release transition. Revisit compatibility before release.
- Use typed columns and related tables with positions and explicit page/window parents even when empty. Replace children atomically and read relations in a transaction. Use typed Preferences DataStore keys and string sets updated in one edit. No serialized local objects or collections, including JSON in bytes, encoded strings or converters. Network JSON, published documents, binary Remote Compose and canonical deep links remain supported.
- Bind a CacheCleaner into the set per database. Clear atomically within one owner. Keep notification device settings. Auth clears its own encrypted session separately and obtains cleaners lazily. Test account changes, offline reads, ordering, replacement and rollback.
