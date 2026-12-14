# GanKura
GanKura is a Hypixel Skyblock Mod focused on Area Mini-bosses. 

> **Note:** This mod was created via **AI vibe coding**. The code has not been reviewed by a human. Use at your own risk — I am not responsible for any damages resulting from the use of this mod.

# Features
Open the settings screen with `/gankura`. The sections below follow its order and names.

<details>
<summary>Edit HUD Locations</summary>

  - Move and scale every HUD this mod draws. Also opens directly with `/gankura hud`.
  - Drag HUDs to reposition with automatic snapping to the screen center and other HUD edges (hold `Shift` for free placement).
  - Scroll over a HUD to scale, right-click to reset its scale, or select and press arrow keys (`Shift` for 5px) to nudge.
  - Floating dock with a category filter dropdown, top/bottom dock position toggle, and Reset confirmation dialog.
</details>

<details>
<summary>Combat</summary>

  - Hide Damage Splash
  - Hide Fire Overlay
  - Hide Death Animation
  - Cocoon Catch Title - Shows a title when you cocoon a mob or Slayer Boss.
  - Rare Drop Sound - Sound (Level Up, SkyBlock Rare Drop, RNG Fanfare, Crystal Chime, XP Orb Chime, Challenge Fanfare, Totem, Mute), Test Sound
  - Slayer - Boss Spawn Title, Miniboss Spawn Title
  - Ragnarock - Cast Title, Strength in Chat, Cancel Title, Countdown HUD
  - Arrow Poison Indicator
  - Armor Stack HUD
  - Ferocity HUD
  - Quiver HUD
  - Low Quiver Alert - Enable, Threshold
  - Soulflow HUD
  - Low Soulflow Alert - Enable, Threshold
  - **The End**
    - End Stone Protector
      - Status HUD
      - Tracker HUD - Show Loot, Show Archive, Show DPS
      - Rare Drop Settings - Notification, Tracked Drops
![Rare Drop Notification](https://cdn.modrinth.com/data/cached_images/083fb73c0c606473ca634b7548aca070825fc15f.png)
      - World Location Display - Show Text, Show Beacon Beam, Show Tracer (color-coded for Stages 1–3, Stage 4, and Stage 5)
![End Stone Protector World Location Display](https://cdn.modrinth.com/data/cached_images/f0cd9155cc45df09483a68779fc5cbeaa1ef9054.png)
      - Stage 4 Alert / Stage 5 Alert - Show Title, Play Sound
![End Stone Protector Stage Announce](https://cdn.modrinth.com/data/cached_images/a7793cf8866fd46f7ff8347aba825bc6922b3bbc.png)
      - Chat Settings - Stage 4 Duration Message, DPS Message, Loot Quality Message, Day 30+ Alert Message
    - Dragon
      - Status HUD
      - Tracker HUD - Show Loot, Show DPS, By Dragon Type
      - Rare Drop Settings - Notification, Tracked Drops
      - Spawn Alert Title - Enable, Alert Dragons
      - Chat Settings - DPS Message, Loot Quality Message
  - **Spider's Den**
    - Broodmother
      - Status HUD
      - Stage 4 Alert / Stage 5 Alert - Show Title, Play Sound
      - Chat Settings - Stage 4 Duration Message
    - Arachne
      - Status HUD
      - World Location Display - Show Text
  - **Crimson Isle**
    - Status HUD
    - Rare Drop Settings - Loot Tracker HUD, Notification, Tracked Drops
    - World Location Display - Show Text
    - Magma Boss - Stage Status Title
</details>

<details>
<summary>Farming</summary>

  - DNA Analyzer - Solver, Middle Click, Block Close Button, Hide Tooltips
  - **Garden**
    - Visitor - Status HUD, Required Items Panel, Highlight Accept Offer, Arrival Title, Queue Full Title
    - Jacob's Contest - Highlight Rewards
    - Pest - Status HUD, Spawn Title, Max Pests Title, Spawn Soon Title
      - Vacuum - Waypoint, Tracer, Hide Particles
    - Squeaky Mousemat - Lock View, Release on Teleport, Release Key
</details>

<details>
<summary>Foraging</summary>

  - Title Settings - Tree Felled Title, Mob From Tree Title
  - Torrhus Canyon - Tiki Spawn Waypoints, Beeheemoth Spawn Title
  - Critter Safari
    - Captured Critters HUD
    - Floor Drops
    - Honeybug - Bee Nest Waypoints, Hide When Captured
    - Scrappy - Fish Highlight, Hide When Captured
    - Rockmite - Mound Highlight, Hide When Captured
    - Wumpa - Spawn Title, Capsule Usage Message, Re-enter Waypoint
    - Doomspiral - Capsule Usage Message
    - Macaw - Spawn Title
</details>

<details>
<summary>Fishing</summary>

  - HUD Settings - Bite Countdown HUD, Bait HUD
  - Chat Settings - Shorten Catch Message
  - Low Bait Alert - Enable, Threshold
  - Cast Timer - Enable, Start on Liquid Touch
  - Hotspot
    - Radar Guess - Reads the Hotspot Radar trail and marks where the hotspot should be, with an optional tracer.
    - Gone Title
    - Circle - Draws the hotspot edge as a circle, coloured by its perk, with an option to hide particles.
    - Found Alert - Title, sound, temporary waypoint and tracer when a hotspot with the perks
      you picked shows up, plus a button to share its coordinates.
  - Lava as Water - Draws lava with the water texture and clears the orange view inside it,
    on Crimson Isle or everywhere.
  - Golden Fish - Highlight, Tracer, Throw Rod Warning, spawn window timer, Goldfin Shard level
</details>

<details>
<summary>Mining</summary>

  - Commissions - Highlight Completed, Gemstone Waypoints
  - Mineshaft - Portal Tracer, Cooldown HUD, Cooldown Ready Title
    - Corpse - Waypoints, Tracer, Vanguard Title, Profit Message
  - Wishing Compass - Solver, Waypoint
  - Hide Block Break Particles
  - Hide Mining Particles
</details>

<details>
<summary>General HUD</summary>

  - Armor HUD - Enable, Orientation (Horizontal / Vertical)
  - Equipment HUD - Enable, Orientation (Horizontal / Vertical)
  - Yaw and Pitch HUD - Enable, Yaw / Pitch Decimal Precision
  - Pet HUD
  - TPS HUD
  - Day HUD
</details>

<details>
<summary>Mob Visuals</summary>

  - Open the dedicated Mob Visuals screen via `/gankura mobs` or the button in Mob Visuals settings.
  - **Global Controls** - Master switches for Highlight, Tracer (`Nearest` / `All`), and Nameplate (`Scale`, `HP`, `Capsule`).
  - **Per-Mob Settings** - Toggle Highlight, Tracer, and Nameplate individually per mob, batch-toggle per category, or search across all categories.
  - **Category Options**
    - **Slayer** - `Only In Quest`, `Active Type Only`, `Own Boss Only`, and individual toggles for each Slayer type (`Revenant`, `Tarantula`, `Sven`, `Voidgloom`, `Inferno`, `Riftstalker`).
    - **Sea Creatures** - Catch Title and Sound toggles.
    - **Critter Safari** - `Hide Captured` toggle with per-critter keep-shown overrides.
![Mob Visuals 1](https://cdn.modrinth.com/data/cached_images/cedfcc59352699485521d31dd54cea2fdc8c0bf5.png)
![Mob Visuals 2](https://cdn.modrinth.com/data/cached_images/492e5e063322ab0882b7efb41fc43e0836a90fdc.png)

### Supported Mobs
  - **The End**
    - End Stone Protector
    - Dragon
    - Zealot
    - Zealot Bruiser
    - Special Zealot
  - **Spider's Den**
    - Broodmother
    - Arachne
    - Arachne's Brood
  - **Crimson Isle**
    - Bladesoul
    - Barbarian Duke X
    - Mage Outlaw
    - Magma Boss
    - Magma Glare
    - Matcho
    - Ashfang
    - Ashfang Follower
    - Ashfang Acolyte
    - Ashfang Underling
  - **Crystal Hollows**
    - Boss Corleone
  - **Glacite Mineshaft**
    - Littlefoot
  - **Garden**
    - All Pests
  - **Foraging**
    - All Moonglade Marsh Mobs (Excluding Sea Creatures)
    - All Torrhus Canyon Mobs (Excluding Sea Creatures)
    - All Critter Safari Mobs
  - **Fishing**
    - All Rare Sea Creatures
    - All Lotus Atoll Critters
  - **Slayer**
    - Slayer Boss
    - Slayer Miniboss
</details>

<details>
<summary>Custom Waypoints</summary>

- **Commands:** `/gankura waypoint`, or `/gkw` for short
  - `/gkw` -> Open the Custom Waypoints screen.
  - `/gkw add` -> Add a waypoint at your current location.
  - `/gkw add <name>` -> Add a named waypoint at your current location.
  - `/gkw list` -> List the waypoints in the current area.
  - `/gkw toggle` -> Show or hide waypoints.
- **Areas:** Select an area from the left sidebar, or click `Current Area` to jump back to where you are.
- **Groups:** Click the group dropdown to switch groups (right-click a group in the list to toggle its visibility), or use `+`, rename, and delete to manage groups.
- **Add Waypoint:** `+ At My Position` adds a waypoint at your current block; `+ Empty` adds one at `(0, 0, 0)`.
- **Waypoint Rows:**
  - **Name & X / Y / Z** -> Display name and block coordinates.
  - **Color** -> Pick box color and fill opacity.
  - **Style** -> `Both` (Outline + Fill), `Outline`, or `Fill`.
  - **Toggle / Move / Delete** -> Show or hide individual waypoints, move them to another group, or remove them.
![Custom Waypoints 1](https://cdn.modrinth.com/data/cached_images/8b39be6a666a8a36f4844bc7f39bdd618cea4f0f.png)
![Custom Waypoints 2](https://cdn.modrinth.com/data/cached_images/c9685eeb75c9bd7a20cb900d570b24ac5010febe.png)
</details>

<details>
<summary>Inventory Buttons</summary>

Buttons placed around inventory menus that run a command when clicked. Ported from [NotEnoughUpdates](https://github.com/NotEnoughUpdates/NotEnoughUpdates).

- **Button Editor** (`/gankura buttons`, or the button in the settings screen)
  - Click a slot around the inventory to edit it, click it again to close the panel.
  - **Command** -> The command the button runs. A slot with no command stays hidden in game.
  - **Background** -> One of five frame styles.
  - **Icon Type** -> Item, head or built-in icon.
  - **Icon Selector** -> Type to filter, then click an icon.
  - **Presets** -> The list on the right. Click a name to load it, right click to delete it. `Empty` is built in and restores the default layout.
  - **Save Preset** -> Saves the current buttons to the preset list under the name typed above the button (up to 12).
- **Options**
  - Hide in Dungeon Menus -> Keeps the buttons out of dungeon puzzle menus.
  - Click Type -> Run the command on press or on release.
  - Tooltip Delay -> How long the cursor rests on a button before its command is shown.
![Inventory Buttons](https://cdn.modrinth.com/data/cached_images/b653085fbbbe946318af5927c82b4a4c727da7bd.png)
</details>

<details>
<summary>Viewmodel</summary>

  - Size, X, Y - The size and position of the item in your hand.
</details>

<details>
<summary>Interface</summary>

  - Highlight Opacity
  - Search Input Screen - Replaces Hypixel search signs (Auction House, Bazaar, etc.) with a text box that submits with `Enter`.
  - Inventory - Hide Potion Effects, Hide Background Dim, Hide Recipe Book
  - Tab List - Hide Ads, Hide Ping Icons, Hide Extra Heads, Compact Columns, Fit Column Width, Shrink To Fit
  - Tooltips - Scrollable Tooltips, Invert Tooltip Scroll, Tooltip From Top
    - Enchant - Replace Roman Numerals, Max Enchant Chroma, Book Enchant Gold, Skip Ultimate Enchants
    - Item Price - Lowest BIN, Bazaar, Craft Cost, Stack Price, Short Numbers
  - Auction/Bazaar - Order Helper, Manage Auctions, Undercut Highlight
  - Attribute Menu - Replace Roman Numerals, Highlight Progress, Show Tier, Hide Maxed Tier, Shard Cost Panel
  - Bestiary Menu - Replace Roman Numerals, Highlight Progress, Show Tier, Hide Maxed Tier
  - Hunting Box - Show Owned, Value Panel
  - Heart of the Forest / Mountain - Highlight Status, Show Level
  - Enchanted Book - Show Name, Show Tier
  - Pets - Highlight Active Pet, Show Level, Hide Maxed Level
  - NPC Sell Protection - Minimum Rarity, Protect Recombobulated, Triple-Click to Sell
  - Keep Cursor Position
</details>

<details>
<summary>Chat Filter</summary>

  - Hide Profile Name
  - Hide Profile ID
  - Hide Stash Reminder
  - Hide Blank Lines
</details>

<details>
<summary>Keybinds</summary>

  - Open Menu Keybind - Loadouts, Wardrobe, Equipment
  - Loadouts Keybind - Slot 1 to 12
  - Armor Set Keybind - Slot 1 to 9
  - Equipment Set Keybind - Slot 1 to 9
</details>

<details>
<summary>Misc</summary>

  - Etherwarp - Highlight Target, Only While Sneaking, Show Reason
  - Server Reboot Alert
  - Warp Cooldown Queue - Enable, Cancel Key
  - Ability Menu Fix
  - Ignore Armor Stand Clicks
</details>

# Credits
- [NotEnoughUpdates](https://github.com/NotEnoughUpdates/NotEnoughUpdates) (LGPL-3.0-or-later) - the Inventory Buttons feature, its button textures, icons and presets.
- [SkyHanni-REPO](https://github.com/hannibal002/SkyHanni-REPO) (MIT, Copyright (c) 2022 hannibal2) - the enchantment level limits used by Max Enchant Chroma and Book Enchant Gold.
