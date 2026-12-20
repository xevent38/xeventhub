Desktop build pipeline notes

- Electron uses the latest verified stable release pinned in desktop/package.json.
- Windows, Linux, and macOS are built on their native GitHub-hosted runners.
- macOS uses the standard macos-latest runner and creates a universal Intel/Apple Silicon package.
- Release artifacts are unsigned until platform signing certificates are configured.

Linux is shipped as AppImage; Debian package metadata was not configured with a maintainer email.
