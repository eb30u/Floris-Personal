# Development archive

The current application lives at the repository root. This directory preserves earlier development material and is outside the Android source sets.

- The first ARM64 prototype was based on [9093de6](https://github.com/florisboard/florisboard/tree/9093de6d931686152ad0570b82fe5cbde10bd8cb). Its nine [changed files](first-stt/changed-files/) are available as plain source. To reconstruct the prototype, check out that upstream commit in a separate clone and run `git apply /path/to/history/first-stt/speech.patch` there.
- [Windows scripts](windows/) record the original two-checkout workflow. Build.cmd, install.ps1, compile.ps1, Scope.kt and Stub.kt refer to the early prototype. Build-Personal.cmd and Test-FlorisBoard.cmd were used for the stable-based version. The device helpers target local emulators on ports 5580 and 5582. They contain machine-specific example paths. Use the root scripts for a fresh checkout. The shared Test.kt reflects the latest network tests and targets the personal version.
- [Original upstream automation](../.github/upstream-workflows/) is stored outside the active workflows directory because publishing and localization were configured for upstream.
- The development changes were collected from working trees. These are source snapshots, not a reconstruction of individual historical commit dates. See [the change log](../CHANGELOG.md) for milestones.
