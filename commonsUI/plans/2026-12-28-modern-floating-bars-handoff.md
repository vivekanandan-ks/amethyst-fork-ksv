# Amethyst Modern Chrome Handoff (Portable Context)

Date: 2026-12-28
Repo: `/home/ksvnixospc/Documents/amethyst-fork-ksv`
VCS: **Use `jj --no-pager` (not `git`).**
Bookmark: `feat-modern-floating-bars` (`nskxtxpn`, stacked on `feat-thread-enhancements` / `wmxzrqut f98c75a4`).
Remotes:
- `origin`: `git@github.com:vivekanandan-ks/amethyst-fork-ksv.git` (push only here)
- `upstream`: `git@github.com:vitorpamplona/amethyst.git` (never touch)

## Locked Decisions
1. **Modern settings section** (`ModernSettingsSection` inside `AppSettingsScreen.kt`):
   - `modernFloatingBars: Boolean = true` — floats top bar, secondary tab bar, and bottom bar as rounded pills above the feed (temporarily default `true` for verification).
   - `modernTranslucentBlur: Boolean = true` — independent toggle; makes chrome translucent with frosted blur where supported (temporarily default `true` for verification; works both floating and docked; falls back to translucent tint + hairline rim on Android API < 31 or `performanceMode`).
   - All 4 combinations valid: docked+solid, docked+blur, floating+solid, floating+blur.
2. **Two separate top pills** (not one wrapper card):
   - Pill 1: `ShorterTopAppBar` (keeps status-bar inset & macOS `windowDragRegion(maxTop = 48.dp)` outside the pill).
   - Pill 2: `FloatingTabBarPill` wrapping secondary tab rows (`HomeScreen`, `DiscoverScreen`, `NotificationScreen` + `SummaryBar(transparent = true)`, `ChatroomListTabs` with `MoreVert` inside the pill). Transparent gap (`6.dp`) between pill 1 and pill 2 lets the scrolling feed peek through.
   - Bottom pill: `AppBottomBar` (leaves iOS `nativeBottomBar` branch and `BrowserScreen` untouched; adds `FloatingBottomBarGap` in `FabBottomBarPadding`).
3. **Explicitly skipped / deferred**:
   - **Liquid Glass** (refraction shader) — skipped to avoid custom AGSL/SkSL shaders, 26-slot RenderEffect phase pools, API 33+ branching, and custom Skiko fork risk.
   - **Stories** (Instagram/WhatsApp/Telegram style) — deferred. For future reference: no official merged Stories NIP exists; building blocks are NIP-38 (`kind: 30315` user status), NIP-40 (`expiration` tag), NIP-68 (`kind: 20` picture), NIP-71 (`kind: 22` / `34236` short portrait video). Avoid NIP-01 ephemeral `20000–29999` (not stored by relays).

## Telegram 13.4.6 Analysis Notes
Cloned at `/tmp/Telegram-Android` (commit `4a0740d`, **GPLv2** — Amethyst is MIT; **never copy Telegram code/shaders**, architecture concepts only):
- Region-only capture, `10x` downsample for frosted blur (`36dp`), API 31+ / perf-class gate (`LiteMode`), soft edge fade gradient (`BlurredBackgroundWithFadeDrawable`), 3-button Android nav-bar protection scrim (`drawNavigationBarProtection`), `0.4dp` hairline rim, `2.67dp` main / `1.75dp` secondary tab shadow, `0.76f` tint alpha.

## Dependency Added
- `dev.chrisbanes.haze:haze:2.3.0` and `dev.chrisbanes.haze:haze-blur:2.3.0` (verified **Apache-2.0** via Maven Central POMs for `haze`, `haze-blur`, `haze-utils` and `-jvm`/`-android`/`-iossimulatorarm64` variants + `chrisbanes/haze` GitHub `LICENSE`; built against CMP `1.13.0` — exact match with `gradle/libs.versions.toml`). Transitive deps are only Compose/Kotlin/AndroidX/`haze-utils`.
- Verified Haze 2.3.0 JVM API (differs from Haze 1.x):
  - `dev.chrisbanes.haze.rememberHazeState()`
  - `Modifier.hazeSource(hazeState)`
  - `Modifier.hazeBlur(input = HazeInput.Sources(hazeState), style = HazeBlurStyle { ... }, performanceMode = HazePerformanceMode.Performance)`
  - `HazeBlurStyleScope`: `blurEnabled(Boolean)`, `blurRadius(Dp)`, `backgroundColor(Color)`, `colorEffects(List<HazeColorEffect>)`, `fallbackColorEffect(HazeColorEffect)`
  - `HazeBlurDefaults.isBlurEnabledByDefault()` (Kotlin **function**, not property!)

## Files Created / Modified
- `gradle/libs.versions.toml` (`haze = "2.3.0"`, `haze`, `haze-blur`)
- `commonsUI/build.gradle.kts` (`implementation(libs.haze)`, `implementation(libs.haze.blur)`)
- `commons/src/commonMain/kotlin/com/vitorpamplona/amethyst/commons/model/UiSettings.kt`
- `commons/src/commonMain/kotlin/com/vitorpamplona/amethyst/commons/model/UiSettingsFlow.kt`
- `commons/src/commonMain/kotlin/com/vitorpamplona/amethyst/commons/model/preferences/UiSettingsStore.kt`
- `commons/src/commonMain/kotlin/com/vitorpamplona/amethyst/commons/settings/registry/AmethystSettings.kt`
- `commons/src/commonTest/kotlin/com/vitorpamplona/amethyst/commons/model/UiSettingsSerializationTest.kt`
- `commons/src/jvmTest/kotlin/com/vitorpamplona/amethyst/commons/model/preferences/UiSettingsStoreTest.kt`
- `commonsUI/src/commonMain/kotlin/com/vitorpamplona/amethyst/commons/ui/screen/DisplaySettings.kt`
- `commonsUI/src/commonMain/kotlin/com/vitorpamplona/amethyst/commons/ui/screen/loggedIn/settings/AppSettingsScreen.kt` (`ModernSettingsSection` using `MaterialSymbols.SplitscreenBottom` and `MaterialSymbols.AutoAwesome`)
- `commonsUI/src/commonMain/composeResources/values*/strings.xml` (35 files: default + 34 required base locales; `settings_section_modern`, `modern_floating_bars`, `modern_floating_bars_description`, `modern_translucent_blur`, `modern_translucent_blur_description`)
- `commonsUI/src/commonMain/kotlin/com/vitorpamplona/amethyst/commons/ui/layouts/ModernChrome.kt` (NEW: `LocalChromeHazeState`, `modernChromeSurface`, `FloatingTabBarPill`, `TopChromeFadeScrim`, `BottomNavBarProtectionScrim`)
- `commonsUI/src/commonMain/kotlin/com/vitorpamplona/amethyst/commons/ui/layouts/DisappearingScaffold.kt`
- `commonsUI/src/commonMain/kotlin/com/vitorpamplona/amethyst/commons/ui/navigation/topbars/ShorterTopAppBar.kt`
- `commonsUI/src/commonMain/kotlin/com/vitorpamplona/amethyst/commons/ui/navigation/bottombars/AppBottomBar.kt`
- `commonsUI/src/commonMain/kotlin/com/vitorpamplona/amethyst/commons/ui/navigation/bottombars/FabBottomBarPadding.kt`
- `commonsUI/src/commonMain/kotlin/com/vitorpamplona/amethyst/commons/ui/screen/loggedIn/home/HomeScreen.kt`
- `commonsUI/src/commonMain/kotlin/com/vitorpamplona/amethyst/commons/ui/screen/loggedIn/discover/DiscoverScreen.kt`
- `commonsUI/src/commonMain/kotlin/com/vitorpamplona/amethyst/commons/ui/screen/loggedIn/notifications/NotificationScreen.kt`
- `commonsUI/src/commonMain/kotlin/com/vitorpamplona/amethyst/commons/ui/screen/loggedIn/notifications/NotificationSummaryView.kt` (`transparent: Boolean = false` keeps `NotificationSidePanel` opaque)
- `commonsUI/src/commonMain/kotlin/com/vitorpamplona/amethyst/commons/ui/screen/loggedIn/chats/rooms/feed/ChatroomListTabs.kt`

## Verification Done So Far
- `missing_translations_check.py`, `compose_escaping_check.py`, `unicode_controls_check.py` all passed (using `/nix/store/dh2hgxaqi0cdid471g38nicnb7c5x72b-python3-3.14.10/bin/python3`).
- In progress: `:commons:jvmTest` (`UiSettingsSerializationTest`, `UiSettingsStoreTest`) + `:desktopApp:compileKotlin` with swap-safe flags tuned for this host (7.7 GiB RAM):
  - `JAVA_HOME=/nix/store/xn3xi12is22mdyy38qa4k0sdbr7wd6a4-openjdk-headless-25.0.5.0.3+1/lib/openjdk`
  - `--no-parallel --max-workers=1 -Pkotlin.native.parallelThreads=1 -Dorg.gradle.jvmargs="-Xmx2g -XX:MaxMetaspaceSize=512m -XX:+UseG1GC -XX:MinHeapFreeRatio=10 -XX:MaxHeapFreeRatio=25 -XX:+ExitOnOutOfMemoryError -Dfile.encoding=UTF-8" -Pkotlin.daemon.jvmargs="-Xmx5500m -XX:MaxMetaspaceSize=1g -XX:+UseG1GC -XX:SoftRefLRUPolicyMSPerMB=0 -XX:MinHeapFreeRatio=10 -XX:MaxHeapFreeRatio=25 -XX:GCTimeLimit=50 -XX:GCHeapFreeLimit=10 -XX:+ExitOnOutOfMemoryError"`
  - Raise Gradle daemon to `-Xmx4g`+ only for R8 / `lintAnalyze` (`gradle.properties` notes both fail at 4g).

## Environment & Swap-Safe Notes (this host: 7.7 GiB RAM, 7.7 GiB zram0 + 16 GiB /dev/sda4 disk swap, 4 CPUs)
- Repo defaults (`org.gradle.jvmargs=-Xmx6g`, `kotlin.daemon.jvmargs=-Xmx10g` with ParallelGC) exceed this host's RAM+zram (15.4 GiB); the flags above cap combined max heap at ~7.5 GiB and use G1GC + aggressive heap shrink so committed pages don't linger in zram/swap.
- Note from `gradle.properties`: a cold `:commonsUI` compile peaks at **5.0 GB live** (ParallelGC needed `-Xmx7g`+ only because its old gen is 2/3 of heap; G1GC avoids that fixed split, so `-Xmx5500m` is the leanest workable floor without falling back and OOMing). With ~2.3 GiB free RAM (5.4 GiB already in zram), close heavy apps before compiling or expect zram/disk-swap pressure.
- Cached `openjdk-headless-25` has NO `libawt_xawt.so` (compile/tests only). Launching the Desktop GUI requires a non-headless JDK 25 via `nix develop path:$HOME/Documents/amethyst-nix` (note: earlier `nix develop` was slow copying nixpkgs source tarball).
- Always run `./gradlew --stop` after compiling to free daemon RAM before launching Desktop app with `-Damethyst.dataDir=/tmp/amethyst-modern-profile -Damethyst.agentsDir=/tmp/amethyst-modern-agents` and lean JVM flags (e.g. `-Xmx512m -XX:+UseG1GC -XX:SoftRefLRUPolicyMSPerMB=0`).
- Android devShell: `nix develop path:$HOME/Documents/amethyst-nix#android` (SDK 37.1, build-tools 36.0.0, NDK 30.0.16248370).
- Build one target at a time:
  1. `:commons:jvmTest` (UiSettings tests) + `:desktopApp:compileKotlin`
  2. `:amethyst:compilePlayDebugKotlin`
  3. `:iosApp:compileKotlinIosSimulatorArm64`
  4. `./gradlew spotlessApply` (if formatting changed)
  5. Desktop run in `/tmp/amethyst-modern-profile` checking all 4 toggle combos on `Home` (1 tab & 2+ tabs), `Discover`, `Notifications`, `Messages`, `ThreadScreen`, and `BrowserScreen`.

## Open Risks / Remaining Checks
- Haze `2.3.0` runtime behavior with Linux `skikoFork = "0.156.1-1"` has not been run yet.
- `androidMain` (`:amethyst:compilePlayDebugKotlin`) and iOS (`:iosApp:compileKotlinIosSimulatorArm64`) have not been compiled yet.
- Not all 70 `DisappearingScaffold` screens were individually audited for extra hardcoded opaque backgrounds beyond `Home`, `Discover`, `Notifications`, `Messages`, `Profile`, `Browser`, `AllSettings`.
