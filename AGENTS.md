# Repository Guidelines

## Working on this Freeplane fork

1. Before implementing a fix, check whether Freeplane has already fixed it
   upstream. If so, identify the fix and suggest a backport or an upgrade.
2. Decide whether this is a personal preference, a regression introduced by
   this fork, or a bug that could affect other users. Explain the evidence.
   Keep personal choices and fork-specific repairs on the fixes branch.
3. For a bug that still affects upstream, ask the user whether they want to
   submit a PR. Wait for explicit approval before publishing. If approved,
   start one branch per independent fix from current upstream, cherry-pick only
   the relevant changes and run focused regression tests there. Use synthetic
   maps for public examples. Keep unrelated customizations out of the PR.

## Project Structure & Module Organization
- Gradle multi-project: `freeplane/` (app), `freeplane_api/`, `freeplane_framework/`, platform helpers (e.g., `freeplane_mac/`), and plugins in `freeplane_plugin_*`.
- Build artifacts and launchers in `BIN/` (e.g., `BIN/freeplane.sh`, `BIN/freeplane.bat`, `BIN/core/...`).
- Tests under each module’s `src/test/java` (e.g., `freeplane/src/test/java/...`, `freeplane_api/src/test/java/...`).
- Packaging helpers live in `*.dist.gradle` and `DIST/`.
- Project task directory is `ai-specs/tasks`

## Build, Test, and Development Commands
- Use any Java 21 installation for builds and tests.
- If the default `java` is Java 21, keep it. Do not change `JAVA_HOME` or `PATH` to select another Java installation.
- If the default `java` is not Java 21, select an available Java 21 installation. `~/.sdkman/candidates/java/` is one possible location; SDKMAN is not required.
- Use `gradle` (not `gradlew`/`maven`). Examples:
  - Compile app: `gradle :freeplane:compileJava`
  - Test all or module: `gradle test` / `gradle :freeplane:test`
  - Distributions: `gradle dist` | `gradle mac.dist` | `gradle win.dist` | `gradle linux-packages`
- After a full build, run:
  - Unix/macOS: `BIN/freeplane.sh`
  - Windows: `BIN\freeplane.bat`

## Coding Style & Naming Conventions
- Java 8 target; runtime Java 8 or 11–23. Encoding: UTF-8. Indent: 4 spaces.
- Packages: `org.freeplane.*`. New plugins: `freeplane_plugin_<feature>`; configure OSGi exports/bnd in module `build.gradle`.
- Keep public APIs in `freeplane_api`; avoid leaking internals across modules.

## Testing Guidelines
- JUnit 4, AssertJ, Mockito. Name tests `*Test` or behavior-style (e.g., `RuleReferenceShould`).
- Add `-PTestLoggingFull` for verbose failures

## Translations & i18n
- Files: `freeplane/src/editor/resources/translations/Resources_*.properties`, `freeplane/src/viewer/resources/translations/Resources_en.properties`.
- Encoding: ISO-8859-1 with `\uXXXX` escapes. Convert using `native2ascii`.
- Always run: `gradle format_translation` after edits.
- Quick validation:
  - `file Resources_*.properties | grep -v "ASCII text"` (no output expected)
  - `grep -n "u[0-9][0-9][0-9][0-9]" Resources_*.properties`

## Commit & Pull Request Guidelines
- Commits: imperative subject (e.g., "Fix outline scroll stutter"), link issues (`#123`). Verify diffs: `git diff`, `git diff --cached`.
- Commit identifiers (repository policy): task-related commits must include a Ticket ID when one exists. If no Ticket ID exists, use the Task Identifier. Updates not related to any task may omit identifiers. This repository policy informs the constitution's "non-task updates" exception.
- PRs: clear description, rationale, tests/coverage notes, and screenshots/gifs for UI changes. Keep scope focused to one feature/module.

## Agent-Specific Instructions
- Ask for help immediately when blocked or uncertain; don’t guess.
- Apply minimal-change fixes; avoid refactors unless approved.
- Use verification gates before logic changes/refactors; describe planned diffs first.
- Answer user questions fully before coding. Pause only when blocked by missing scope/constraints or rule conflict; when pausing, state the exact blocking rule and exact missing input in one sentence.
- Never modify core logic without explicit approval; prefer parameterization over restructuring.

## Legacy Removal Policy
- Remove obsolete code by default when behavior or structure changes.
- Do not keep compatibility fallbacks unless explicitly requested by the user.
- If retaining legacy code is considered, get explicit user approval before implementation.
- If a legacy path is intentionally retained, document why and when it will be removed.
- Prefer one active execution path over parallel old/new implementations.

## Additional development notes

- Use paths relative to the repository root. Avoid machine-specific paths in
  committed files. Run `gradle :freeplane:compileJava` and compile any other
  changed modules before committing code. Run `gradle :module:test` for the
  affected modules. JUnit 4 tests can also use Hamcrest.
- Propose a test approach for non-trivial behavior before implementation.
  Identify complex logic in UI handlers, propose extracting it into small,
  testable classes and get approval before refactoring. Test the extracted
  logic before wiring it into Swing. Keep changes incremental and focused.
- Use descriptive names instead of comments or Javadoc. Remove unused imports.
  Prefer package-private implementation classes and static nested classes when
  they do not need the enclosing instance. Keep initialization separate from
  business logic. Follow existing controller APIs and verify method signatures.
- Use Freeplane's `LogUtils` for application logging, including `LogUtils.warn()`.
  Standard Java logging settings cover Swing and other Java log records.

### Modules and packaging

- Freeplane uses Swing and Knopflerfish OSGi. Name plugin packages
  `org.freeplane.plugin.<name>`. Declare `Bundle-Activator` and
  `Require-Bundle: org.freeplane.core` and list dependencies in `Bundle-ClassPath`.
  The core bundle exports packages for plugin use.
- Core JARs go in `BIN/core/org.freeplane.core/lib/` and plugin JARs in
  `BIN/plugins/<plugin.id>/lib/`. `freeplane_framework` contains the launcher,
  `freeplane_mac` handles macOS integration and `JOrtho_0.4_freeplane` handles
  spell checking.
- Module resources live under `src/editor/resources`, `src/viewer/resources`
  and `src/external/resources` (templates and XSLT). Packaging includes
  PortableApps, Windows Inno Setup, signed macOS disk images and Debian packages.

### Selection, folding and settings

- `DefaultNodeMouseMotionListener` routes events by region. `NodeSelector`
  and `NodeFolder` handle selection and folding independently. Keep timing
  separate from the behavior of each mouse region.
- Use the relevant `MapView` filter. After `map.select()` it is available via
  `controller.getSelection().getFilter()`. Check the folding method's signature
  to determine whether it takes a filter or resolves one internally.
- Define defaults in `freeplane.properties`. Use
  `ApplicationResourceController.isPropertySetByUser()` to distinguish explicit
  settings during one-time migrations. Preserve the existing migration from
  `selection_method` to granular selection and folding settings.

### Translation checks

- Convert temporary UTF-8 input with `native2ascii` before merging it into
  translation properties. Check existing escapes in the target language.
  Use `OptionPanel.<key>` and `OptionPanel.separator.<name>` for preferences and
  section headings. Match choice keys to their values.
- Run `gradle format_translation` for case-insensitive sorting and
  `gradle check_translation` for validation. Inspect the diff and resolve
  unexpected deletions, malformed escapes, binary content or encoding errors
  before committing.
