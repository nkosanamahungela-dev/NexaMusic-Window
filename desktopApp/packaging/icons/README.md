# Desktop app icons

Settings → Appearance → App icon offers exactly two NexaMusic choices:
**Music Note** (the default) and **Mint N** (the alternative).
The choice is saved per installation and updates the running window and system
tray without restarting playback.

The music-note artwork is the default in-app and installer icon. The mint N
remains available as the only alternative in the icon selector. Old icon
variants have been removed from the drawable resources and are no longer
selectable.

The Windows workflow regenerates the multi-size `AppIcon.ico` from the
transparent music-note `AppIcon.png` before packaging. It publishes a clearly
named `NexaMusic-Windows-Setup-<version>` EXE artifact and a separate MSI
artifact. Download the Setup EXE artifact for normal Windows installation.

At runtime, `DesktopWindowIcon` renders the selected PNG at 16, 20, 24, 32,
48, 64, 128 and 256 pixels for AWT/X11 windows, Windows `WM_SETICON`,
shortcuts and Linux hicolor icons.
