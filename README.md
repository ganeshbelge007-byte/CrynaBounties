# CrynaBounty 1.0.0

A configurable Paper bounty plugin with MiniMessage, GUI menus, Vault economy, SQLite persistence and optional PlaceholderAPI integration.

## Requirements
- Paper server 1.21.5 or newer (newer server releases should be checked on a test server before production use).
- Java 21 runtime or newer. The GitHub workflow uses JDK 25 but compiles Java 21-compatible bytecode so the resulting JAR can run on Java 21 servers.
- Vault + an economy provider are required for player-created bounties and payouts.
- PlaceholderAPI is optional.
- LuckPerms is optional; it manages the permission nodes declared by this plugin.

## Build
Run `mvn clean package`. Output: `target/CrynaBounty-1.0.0.jar`.

## Install
1. Install Vault and an economy plugin (for example, an economy provider already used by your server).
2. Optionally install PlaceholderAPI and LuckPerms.
3. Put the JAR in `plugins/`.
4. Restart the server, edit `plugins/CrynaBounty/config.yml`, then run `/bounty reload`.

## Commands
- `/bounty` or `/bounty menu`
- `/bounty add <player> <amount>` - opens a confirmation menu; withdraws money after confirmation.
- `/bounty top`
- `/bounty history`
- `/bounty search <name>`
- `/bounty sort` - opens the bounty board (amount descending).
- `/bounty set <player> <amount>` - admin sets/replaces a bounty without charging an account.
- `/bounty remove <player>`
- `/bounty admin`
- `/bounty reload`
- `/bounty help`

## Permissions
- `crynabounty.use`
- `crynabounty.place`
- `crynabounty.admin`
- `crynabounty.reload` (the current reload command is also protected by `crynabounty.admin`)

LuckPerms examples:
- `/lp group default permission set crynabounty.use true`
- `/lp group default permission set crynabounty.place true`
- `/lp group admin permission set crynabounty.admin true`

## PlaceholderAPI
- `%crynabounty_amount%` - bounty on the requesting player
- `%crynabounty_target%` - requesting player's name when they have a bounty
- `%crynabounty_count%` - number of active bounties
- `%crynabounty_top_name%` - top bounty target
- `%crynabounty_top_amount%` - top bounty amount

## Notes
- All player-facing text is MiniMessage formatted in `config.yml`.
- The SQLite database is stored in `plugins/CrynaBounty/bounties.db`.
- Bounties are paid to the killer when a player with an active bounty is killed by another player.
- This initial source release targets the stable Bukkit/Paper API baseline 1.21.5. It is not honestly possible to guarantee every future 26.x server without testing against those server APIs. The plugin avoids newer-only API calls and uses Java 21 bytecode for backward runtime compatibility.
- Folia support is not declared in this initial build.
