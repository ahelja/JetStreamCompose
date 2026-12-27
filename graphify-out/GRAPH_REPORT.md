# Graph Report - JetStreamCompose  (2026-12-27)

## Corpus Check
- 35 files · ~22,597 words
- Verdict: corpus is large enough that graph structure adds value.

## Summary
- 192 nodes · 250 edges · 29 communities (20 shown, 9 thin omitted)
- Extraction: 97% EXTRACTED · 3% INFERRED · 0% AMBIGUOUS · INFERRED: 7 edges (avg confidence: 0.8)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `9009052c`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- [[_COMMUNITY_Community 0|Community 0]]
- [[_COMMUNITY_Community 1|Community 1]]
- [[_COMMUNITY_Community 2|Community 2]]
- [[_COMMUNITY_Community 3|Community 3]]
- [[_COMMUNITY_Community 4|Community 4]]
- [[_COMMUNITY_Community 5|Community 5]]
- [[_COMMUNITY_Community 6|Community 6]]
- [[_COMMUNITY_Community 7|Community 7]]
- [[_COMMUNITY_Community 8|Community 8]]
- [[_COMMUNITY_Community 9|Community 9]]
- [[_COMMUNITY_Community 10|Community 10]]
- [[_COMMUNITY_Community 11|Community 11]]
- [[_COMMUNITY_Community 12|Community 12]]
- [[_COMMUNITY_Community 13|Community 13]]
- [[_COMMUNITY_Community 14|Community 14]]
- [[_COMMUNITY_Community 15|Community 15]]
- [[_COMMUNITY_Community 16|Community 16]]
- [[_COMMUNITY_Community 17|Community 17]]
- [[_COMMUNITY_Community 18|Community 18]]
- [[_COMMUNITY_Community 19|Community 19]]
- [[_COMMUNITY_Community 20|Community 20]]
- [[_COMMUNITY_Community 22|Community 22]]
- [[_COMMUNITY_Community 23|Community 23]]
- [[_COMMUNITY_Community 24|Community 24]]

## God Nodes (most connected - your core abstractions)
1. `RadioViewModel` - 23 edges
2. `RadioStation` - 15 edges
3. `What You Must Do When Invoked` - 12 edges
4. `NowPlayingPanel()` - 11 edges
5. `CoverflowScreen()` - 10 edges
6. `/graphify` - 10 edges
7. `Build per Xiaomi MiTV-AFKR0 ("jaws") da GitHub Codespaces` - 10 edges
8. `RadioApp()` - 9 edges
9. `graphify reference: extra exports and benchmark` - 8 edges
10. `RadioPlaybackService` - 7 edges

## Surprising Connections (you probably didn't know these)
- `LoadingScreen()` --calls--> `BufferingDots()`  [INFERRED]
  jetstream/src/main/java/com/google/jetstream/presentation/RadioApp.kt → jetstream/src/main/java/com/google/jetstream/presentation/components/NowPlaying.kt
- `RadioRepository` --references--> `RadioStation`  [EXTRACTED]
  jetstream/src/main/java/com/google/jetstream/data/RadioRepository.kt → jetstream/src/main/java/com/google/jetstream/data/RadioStation.kt
- `NowPlayingBar()` --references--> `RadioStation`  [EXTRACTED]
  jetstream/src/main/java/com/google/jetstream/presentation/components/NowPlaying.kt → jetstream/src/main/java/com/google/jetstream/data/RadioStation.kt
- `NowPlayingPanel()` --references--> `RadioStation`  [EXTRACTED]
  jetstream/src/main/java/com/google/jetstream/presentation/components/NowPlaying.kt → jetstream/src/main/java/com/google/jetstream/data/RadioStation.kt
- `StationArtwork()` --references--> `RadioStation`  [EXTRACTED]
  jetstream/src/main/java/com/google/jetstream/presentation/components/StationCard.kt → jetstream/src/main/java/com/google/jetstream/data/RadioStation.kt

## Import Cycles
- None detected.

## Communities (29 total, 9 thin omitted)

### Community 0 - "Community 0"
Cohesion: 0.12
Nodes (8): AndroidViewModel, RadioStation, MediaController, MediaItem, Player, RadioViewModel, toMediaItem(), StateFlow

### Community 1 - "Community 1"
Cohesion: 0.24
Nodes (18): Boolean, Color, BufferingDots(), EmptyNowPlaying(), LiveBadge(), NowPlayingBar(), NowPlayingPanel(), PlaybackError() (+10 more)

### Community 2 - "Community 2"
Cohesion: 0.16
Nodes (6): PlaylistPreferences, PendingEntry, RadioPlaylistParser, RadioRepository, List, String

### Community 3 - "Community 3"
Cohesion: 0.13
Nodes (15): Part A - Structural extraction for code files, Part B - Semantic extraction (parallel subagents), Part C - Merge AST + semantic into final extraction, Step 0 - GitHub repos and multi-path merge (only if a URL or several paths), Step 1 - Ensure graphify is installed, Step 2.5 - Video and audio (only if video files detected), Step 2 - Detect files, Step 3 - Extract entities and relationships (+7 more)

### Community 4 - "Community 4"
Cohesion: 0.18
Nodes (10): Build per Xiaomi MiTV-AFKR0 ("jaws") da GitHub Codespaces, Comandi, Controllare le ABI, Firma dell'APK release, Il device, Installare sulla TV, Note, Perché appare "App not installed" (+2 more)

### Community 5 - "Community 5"
Cohesion: 0.44
Nodes (9): FocusRequester, CoverflowScreen(), LoadingScreen(), PlaylistUrlButton(), PlaylistUrlScreen(), RadioActions, RadioApp(), RadioBackground() (+1 more)

### Community 6 - "Community 6"
Cohesion: 0.20
Nodes (9): For /graphify add and --watch, For /graphify query, For the commit hook and native CLAUDE.md integration, For --update and --cluster-only, /graphify, Honesty Rules, Interpreter guard for subcommands, Usage (+1 more)

### Community 7 - "Community 7"
Cohesion: 0.28
Nodes (4): Intent, MediaSession, MediaSessionService, RadioPlaybackService

### Community 8 - "Community 8"
Cohesion: 0.22
Nodes (8): graphify reference: extra exports and benchmark, Step 6b - Wiki (only if --wiki flag), Step 7 - Neo4j export (only if --neo4j or --neo4j-push flag), Step 7a - FalkorDB export (only if --falkordb or --falkordb-push flag), Step 7b - SVG export (only if --svg flag), Step 7c - GraphML export (only if --graphml flag), Step 7d - MCP server (only if --mcp flag), Step 8 - Token reduction benchmark (only if total_words > 5000)

### Community 9 - "Community 9"
Cohesion: 0.29
Nodes (4): Bundle, ComponentActivity, MainActivity, JetStreamTheme()

### Community 10 - "Community 10"
Cohesion: 0.25
Nodes (7): Comandi, Formato della playlist, Funzionalità, JetStream Radio, Licenza, Struttura, Test

### Community 12 - "Community 12"
Cohesion: 0.33
Nodes (5): For /graphify explain, For /graphify path, graphify reference: query, path, explain, Step 0 — Constrained query expansion (REQUIRED before traversal), Step 1 — Traversal

### Community 13 - "Community 13"
Cohesion: 0.50
Nodes (3): For /graphify add, For --watch, graphify reference: add a URL and watch a folder

### Community 14 - "Community 14"
Cohesion: 0.50
Nodes (3): For git commit hook, For native CLAUDE.md integration, graphify reference: commit hook and native CLAUDE.md integration

### Community 15 - "Community 15"
Cohesion: 0.50
Nodes (3): For --cluster-only, For --update (incremental re-extraction), graphify reference: incremental update and cluster-only

## Knowledge Gaps
- **60 isolated node(s):** `publish-github-release.sh script`, `verify-apk.sh script`, `Usage`, `What graphify is for`, `Step 0 - GitHub repos and multi-path merge (only if a URL or several paths)` (+55 more)
  These have ≤1 connection - possible missing edges or undocumented components.
- **9 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `RadioViewModel` connect `Community 0` to `Community 1`, `Community 2`, `Community 5`?**
  _High betweenness centrality (0.069) - this node is a cross-community bridge._
- **Why does `RadioStation` connect `Community 0` to `Community 1`, `Community 2`, `Community 5`?**
  _High betweenness centrality (0.060) - this node is a cross-community bridge._
- **Why does `RadioApp()` connect `Community 5` to `Community 0`, `Community 9`?**
  _High betweenness centrality (0.040) - this node is a cross-community bridge._
- **What connects `publish-github-release.sh script`, `verify-apk.sh script`, `Usage` to the rest of the system?**
  _60 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `Community 0` be split into smaller, more focused modules?**
  _Cohesion score 0.1225296442687747 - nodes in this community are weakly interconnected._
- **Should `Community 3` be split into smaller, more focused modules?**
  _Cohesion score 0.13333333333333333 - nodes in this community are weakly interconnected._