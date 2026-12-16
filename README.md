# AngelEnchants

Custom, **stackable** enchantments for Spigot / Paper 1.16+.

| ID | What it does | Applies to |
|----|--------------|-----------|
| `drill` | Breaks a 3x3x3 area | pickaxe, shovel, axe |
| `telepathy` | Drops go straight to the inventory | pickaxe, shovel, axe |
| `autosmelt` | Drops are smelted (ore -> ingot, sand -> glass...) | pickaxe, shovel, axe |
| `woodcutter` | Chops the whole tree | axe |
| `lightner` | Target gets the Glowing effect | sword, axe |
| `stealer` | Steals % of the victim's money (needs Vault) | sword, axe |
| `wisdom` | More XP from mobs | sword, axe |

Any number of enchantments can sit on one item (Drill + Telepathy + AutoSmelt works).
To forbid certain pairs use `conflicts` in `config.yml`.

## Commands
- `/angelenchants give <enchant> <player> [amount]` - give a book
- `/angelenchants list`, `/angelenchants reload`
- Permission: `angelenchants.admin` (aliases: `/ae`, `/topkaEnchants`)

Apply a book by placing the item and the book into an anvil.

## Build
```
mvn clean package
```
Jar: `target/AngelEnchants-1.0.0.jar`. Needs Java 8+ to build, runs on 1.16 - latest.

## License
MIT - see [LICENSE](LICENSE) and [NOTICE](NOTICE).
