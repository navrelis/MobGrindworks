# gallery: 11 CurseForge screenshots of 2.0.0

Result: `gallery/01..11_*.png` (all under 1.5 MB). 1920x1080, except `01` cropped to 1920x640. No other editing.

How: dev client on MC 1.21.1 Fabric with Nytheria Director 1.2.0 added via JAVA_TOOL_OPTIONS, `virtualMouse: true` in `status`
before the first shot, muted, world = copy of `Shots` in the worktree's ignored `run/` with its datapack rewritten to 2.0 IDs.
World scenes built and screens filled by datapack functions and commands; screens opened with `use_block`, creative tab by virtual clicks.

Checked: each picture looked at (partly as contact sheets); no missing textures, chat, toasts, HUD or cursor.
`fabric.mod.json` and `src/` are unchanged (`git status` clean apart from this folder). Client quit, `game.lock` removed, no task running.

Incident: my first attempt used an own client-only helper and its window took the user's real mouse and focus. The lead stopped it;
helper removed, nothing of it committed. None of its pictures are in `gallery/`.

Visual observations (no real bug found):
- Minor: in the Mob Fan and XP Bottler screens the "Inventory" label sits very close under the Range slot / XP gauge (see 08, 10).
- Mobs on the belts near the Grindwheel already flash red (see 05). Probably its normal reach; not verified.

Framing choices: in 06 the whole area box is in frame, so the collector itself is small.
