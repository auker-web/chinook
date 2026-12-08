# yapchik (vendored)

Softkey engine used by Chinook for the Menu / Back softkey bar.

- Upstream: https://github.com/theOnionsAreWatching/yapchik
- Version: 1.0.2 (tag `1.0.2`, commit 6f298419ca472a96cc41a09877b0337b154aba65)
- Copyright (C) 2026 theOnionsAreWatching
- License: GNU Lesser General Public License v3.0 or later. See LICENSE and NOTICE in this folder.

The Kotlin sources in `src/` are unchanged from upstream. `build.gradle` is adapted for
Chinook's build (compileSdk 30, no publishing block). You can replace this folder with any
other version of yapchik and rebuild Chinook against it.
