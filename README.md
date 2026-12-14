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
  
  - **The End**
    - End Stone Protector
      - Status HUD
      - Tracker HUD
        - Loot, DPS
      - Rare Drop Notification
      - World Location Display
      - Stage 4 Alert / Stage 5 Alert
      - Chat Settings
        - Stage 4 Duration, DPS, Loot Quality, Day 30+ Alert
    - Dragon
      - Status HUD
      - Tracker HUD
        - Loot, DPS
      - Rare Drop Notification
      - Spawn Alert Title
      - Chat Settings
        - DPS, Loot Quality
  - **Spider's Den**
    - Broodmother
      - Status HUD
      - Stage 4 Alert / Stage 5 Alert
      - Chat Settings
        - Stage 4 Duration
    - Arachne
      - Status HUD
      - World Location Display
  - **Crimson Isle**
    - Status HUD
    - Loot Tracker HUD
    - Rare Drop Notification
    - World Location Display
    - Magma Boss
      - Stage Status Title
  - Hide Damage Splash
  - Hide Fire Overlay
  - Hide Death Animation
  - Cocoon Catch Title
  - Slayer
    - Boss Spawn Title, Miniboss Spawn Title
  - Ragnarock
    - Cast Title, Strength in Chat, Cancel Title, Countdown HUD
  - Arrow Poison Indicator
  - Armor Stack HUD
  - Ferocity HUD
  - Quiver HUD
  - Low Quiver Alert
  - Soulflow HUD
  - Low Soulflow Alert
</details>

<details>
<summary>Farming</summary>

  - DNA Analyzer Solver
  - **Garden**
    - Visitor
      - Status HUD, Required Items Panel, Highlight Accept Offer, Arrival Title, Queue Full Title
    - Jacob's Contest
      - Highlight Rewards
    - Pest
      - Status HUD, Spawn Title, Max Pests Title, Spawn Soon Title
      - Vacuum
        - Waypoint, Tracer
    - Squeaky Mousemat
      - Lock View
</details>

<details>
<summary>Foraging</summary>

  - Title Settings
    - Tree Felled Title, Mob From Tree Title
  - Torrhus Canyon
    - Tiki Spawn Waypoints, Beeheemoth Spawn Title
  - Critter Safari
    - Captured Critters HUD
    - Floor Drops
    - Honeybug
      - Bee Nest Waypoints
    - Scrappy
      - Fish Highlight
    - Rockmite
      - Mound Highlight
    - Wumpa
      - Spawn Title, Capsule Usage Message, Re-enter Waypoint
    - Doomspiral
      - Capsule Usage Message
    - Macaw
      - Spawn Title
</details>

<details>
<summary>Fishing</summary>

  - HUD Settings
    - Bite Countdown HUD, Bait HUD
  - Chat Settings
    - Shorten Catch Message
  - Low Bait Alert
  - Cast Timer
  - Hotspot
    - Radar Guess
    - Gone Title
    - Circle
    - Found Alert
  - Lava as Water
  - Golden Fish
    - HUD, Highlight, Tracer, Throw Rod Warning
</details>

<details>
<summary>Mining</summary>

  - Commissions
    - Highlight Completed, Gemstone Waypoints
  - Mineshaft
    - Portal Tracer, Cooldown HUD, Cooldown Ready Title
    - Corpse
      - Waypoints, Tracer, Vanguard Title, Profit Message
  - Wishing Compass
    - Solver, Waypoint
  - Hide Block Break Particles
  - Hide Mining Particles
</details>

<details>
<summary>General HUD</summary>

  - Armor HUD
  - Equipment HUD
  - Yaw and Pitch HUD
  - Pet HUD
  - TPS HUD
  - Day HUD
</details>

<details>
<summary>Mob Visuals</summary>
  
  - Adds highlights, tracers, and nameplates to selected mobs.
    - Open the dedicated Mob Visuals screen via `/gankura mobs` or the button in Mob Visuals settings.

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

- Add custom waypoints to each area.
  - **Commands:** `/gankura waypoint`, or `/gkw` for short
    - `/gkw` -> Open the Custom Waypoints screen.
    - `/gkw add` -> Add a waypoint at your current location.
    - `/gkw add <name>` -> Add a named waypoint at your current location.
    - `/gkw list` -> List the waypoints in the current area.
    - `/gkw toggle` -> Show or hide waypoints.

![Custom Waypoints 2](https://cdn.modrinth.com/data/cached_images/c9685eeb75c9bd7a20cb900d570b24ac5010febe.png)
</details>

<details>
<summary>Inventory Buttons</summary>

- Buttons placed around inventory menus that run a command when clicked. Ported from [NotEnoughUpdates](https://github.com/NotEnoughUpdates/NotEnoughUpdates).

![Inventory Buttons](https://cdn.modrinth.com/data/cached_images/b653085fbbbe946318af5927c82b4a4c727da7bd.png)
</details>

<details>
<summary>Viewmodel</summary>

  - Size, X, Y - The size and position of the item in your hand.
</details>

<details>
<summary>Interface</summary>

  - Search Input Screen
  - Inventory
    - Hide Potion Effects, Hide Background Dim, Hide Recipe Book
  - Tab List
    - Hide Ads, Hide Ping Icons, Hide Extra Heads, Compact Columns, Fit Column Width, Shrink To Fit
  - Tooltips
    - Scrollable Tooltips
    - Enchant
      - Replace Roman Numerals, Max Enchant Chroma, Book Enchant Gold
    - Item Price
      - Lowest BIN, Bazaar, Craft Cost
  - Auction/Bazaar
    - Order Helper, Manage Auctions, Undercut Highlight
  - Attribute Menu
    - Replace Roman Numerals, Highlight Progress, Show Tier, Hide Maxed Tier, Shard Cost Panel
  - Bestiary Menu
    - Replace Roman Numerals, Highlight Progress, Show Tier, Hide Maxed Tier
  - Hunting Box
    - Show Owned, Value Panel
  - Heart of the Forest / Mountain
    - Highlight Status, Show Level
  - Enchanted Book
    - Show Name, Show Tier
  - Pets
    - Highlight Active Pet, Show Level
  - NPC Sell Protection
    - Minimum Rarity, Protect Recombobulated, Triple-Click to Sell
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

  - Open Menu Keybind
    - Loadouts, Wardrobe, Equipment
  - Loadouts Keybind
  - Armor Set Keybind
  - Equipment Set Keybind
</details>

<details>
<summary>Misc</summary>

  - Etherwarp Highlight
  - Server Reboot Alert
  - Warp Cooldown Queue
  - Ability Menu Fix
  - Ignore Armor Stand Clicks
</details>

# Credits
- [NotEnoughUpdates](https://github.com/NotEnoughUpdates/NotEnoughUpdates) (LGPL-3.0-or-later) - the Inventory Buttons feature, its button textures, icons and presets.
- [SkyHanni-REPO](https://github.com/hannibal002/SkyHanni-REPO) (MIT, Copyright (c) 2022 hannibal2) - the enchantment level limits used by Max Enchant Chroma and Book Enchant Gold.
