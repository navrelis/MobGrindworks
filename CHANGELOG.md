# Changelog

## 1.0.0

First release of Mob Grindworks for Fabric 1.21.1: compact, automatic mob farms.

Worlds made with Mob Grindworks 2.0.x load unchanged. The fan option in the server config has a new name, `fanBlowsThroughOpenBlocks`; set it again if you had turned it on.

### Machines

- **Mob Grindwheel**: grinds mobs that touch it while powered by redstone; loot drops as if a player struck the final blow. Target switch: Everything, Spare Pets (default) or Monsters Only. Six upgrades: Sharpness, Looting, Fire Aspect, Smite, Bane of Arthropods and Beheading (mob heads). Zombies it hurts do not call reinforcements.
- **Mob Fan**: blows mobs and players the way it faces when powered, with range, width and height upgrades and a "Show Area" view.
- **Entity Conveyor Belt** and **Elevator Belt**: carry mobs and items sideways or upwards; sneak to stay off them. Mobs can spawn on the conveyor belt.
- **Iron Spikes**: contact damage; their victims still drop XP.
- **Vacuum Collector**: pulls in items and XP orbs (7x7x7, larger with range upgrades), with a nine-entry item filter, a movable area and per-side item or fluid output. Keeps its stored XP when broken; a redstone signal pauses it.

### Liquid XP

- **XP Fluid**, 20 mB per experience point, with a bucket. Standing in it slowly trades hunger for XP (not on Peaceful).
- **Small Tank** (32 buckets), **Large Tank** (1,024 buckets) and **XP Drain Tank** (drains the XP of players standing on its lid). Tanks keep their contents when broken; crafting a tank alone empties it.
- **XP Tap**: placed against a tank, it lets stored XP out as orbs.
- **XP Bottler**: fills glass bottles from tanks beside it, 200 mB per Bottle o' Enchanting; a redstone signal stops it.
- Comparators read the tanks and the Vacuum Collector. Tanks and machines use the Fabric Transfer API.

### Compatibility

- JEI, EMI and REI (optional) show the Grindwheel's head drops.
- Server config `config/obscuras_mob_grinder-server.json`: `grindwheelMaxUpgrades` (default 10, 1 to 64) and `fanBlowsThroughOpenBlocks` (default off), synced to clients.
