<p align="center">
  <img src="docs/images/hero.jpg" alt="CraftBook: every recipe and your shopping list in one book">
</p>

<p align="center">
  <b>A craftable book that shows every recipe and keeps your shopping list.</b><br>
  Pick what you want to make and how many. The book adds up everything you need and counts what you already carry.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Minecraft-26.4.1-709ee6?style=flat-square&labelColor=171619" alt="Minecraft 26.4.1">
  <img src="https://img.shields.io/badge/Fabric-yes-f3cd80?style=flat-square&labelColor=171619" alt="Fabric: yes">
  <img src="https://img.shields.io/badge/NeoForge-yes-f3cd80?style=flat-square&labelColor=171619" alt="NeoForge: yes">
  <img src="https://img.shields.io/badge/licence-GPL%203.0-969ca6?style=flat-square&labelColor=171619" alt="Licence: GPL 3.0">
</p>

<p align="center">
  <a href="https://www.youtube.com/watch?v=Y-W61MCLMjA">Video</a> |
  <a href="https://discord.gg/2vVK69Byt2">Discord</a> |
  <a href="#quick-start">Quick start</a> |
  <a href="#features">Features</a> |
  <a href="#good-to-know">Good to know</a> |
  <a href="#settings">Settings</a> |
  <a href="#versions">Versions</a> |
  <a href="#modpacks-and-servers">Modpacks and servers</a> |
  <a href="#build-from-source">Build from source</a>
</p>

---

Big builds start with sums: how many logs for 207 pistons, 64 lecterns and 20 hoppers? CraftBook does them for you, inside the game and in Minecraft's own style. It reads the recipes of your other mods too.

## Quick start

1. Craft a CraftBook from a book, a crafting table and an ink sac, in any order.
2. Open it, search for an item, type how many you want and press **Add to list**.
3. Carry the book with you. The list stays on your screen while you collect things, and ticks off what you have. Press **N** to hide or show it.

## Video

<a href="https://www.youtube.com/watch?v=Y-W61MCLMjA"><img src="https://i.ytimg.com/vi/Y-W61MCLMjA/maxresdefault.jpg" alt="Watch CraftBook on YouTube" width="100%"></a>

## Features

### Look up any recipe

Type a name and click an ingredient to see how that is made. **Back** takes you to where you were.

<img src="docs/images/search.gif" alt="Looking up a piston, then the iron ingot in it" width="100%">

### Browse by tab

The tabs of the creative menu are on top of the book, those of your other mods included. Leaf through them when you don't know the name.

<img src="docs/images/tabs.gif" alt="Leafing through the tabs of the book and picking a redstone repeater" width="100%">

### Say how many you want

The right page adds up the parts of everything you saved, counted in stacks: `3 Stacks + 15 (207)`.

<img src="docs/images/amount.gif" alt="207 pistons go on the list and the totals grow" width="100%">

### Break a part down

Click a line to see what it is made of. The small arrows choose another recipe, such as another wood.

<img src="docs/images/parts.gif" alt="Planks broken down into logs of three kinds of wood" width="100%">

### The list on your screen

It is there as long as the book is on you: in a hand, in the inventory, in a bundle or shulker box, in a backpack or in a slot for accessories. What you have gathered gets a tick, and a note in the corner says so. The tick stays when you put the items away.

<img src="docs/images/collect.gif" alt="Items get a tick on the list and a note in the corner as two barrels are emptied" width="100%">

### Put it where you like

Press **Move list**, drag the list to its place and scroll to make it smaller or larger.

<img src="docs/images/move.gif" alt="The list dragged into another corner and made smaller" width="100%">

### More than one list

Press **+** above the right page for another list and give it a name. **Set active** puts that one on your screen.

<img src="docs/images/lists.gif" alt="A second list for a beacon is named and set active" width="100%">

### Share it on a lectern

Everyone can read a book on a lectern. Only the book in your hand can be changed.

<img src="docs/images/lectern.gif" alt="A CraftBook put on a lectern and read there" width="100%">

### All the controls

| | |
| --- | --- |
| Right-click with the book | Opens it. |
| **N** | Shows or hides the list on your screen. You can choose another key in the controls of the game. |
| Click a tab on the left | Shows the things on that tab of the creative menu. |
| Click a tab on the right | Shows that list. **+** makes a new one. |
| **Set active** | Puts this list on your screen. |
| Shift and right-click a tab on the right | Deletes that list. |
| Click an item or an ingredient | Shows its recipe, if it has one. |
| `-` and `+` | One less or one more. With Shift a whole stack. |
| `-` at 1 | Takes the item off the list. |
| Click a line under Total | Breaks it down, or joins it again. |
| Right-click a line under Total | Ticks it off, or takes the tick away. |
| `<` and `>` | Another recipe for the same thing. |
| Mouse wheel | Turns the page under the cursor. |
| **Move list** | Moves the list on your screen and changes its size. |
| Right-click a lectern with the book | Puts it on the lectern. |

## Good to know

- Amounts go up to 99999. A book holds up to 7 lists of up to 100 items each.
- Search works like in the creative menu, tags such as `#planks` included. `@create` shows everything of a mod.
- Every item of the game and of your other mods is in the book. One without a recipe goes on the list as something to gather, and gets its tick when you carry enough of it.
- A tick stays until the list asks for more of that item. Ticks are yours alone: they are kept on your computer and not in the book, so other people who read it do not see them.
- The count is of what you carry: hotbar, inventory, armour and off hand. Chests, backpacks and other bags are not counted.
- A part that is made several at a time, such as planks, is rounded up to whole crafts, once for everything on the list together.
- Crafting, smelting, blasting, smoking, campfire, stonecutting and smithing recipes are shown. Brewing is not, because the game does not pass those recipes on.
- A machine from another mod appears if its mod shares the recipe with the game's own recipe book. Some share only what comes out. What they make goes on the list as something to gather.
- Slots of Curios and Trinkets are looked at, and the bags of mods that let other mods see what is inside. Tested with Sophisticated Backpacks and Traveler's Backpack. A bag inside a bag is looked at too, a third one inside that is not.
- If you carry several books, the one in your off hand counts first, then the one in your main hand, then the rest.
- If a mod is removed, its items stay in the book in grey and come back with the mod.

## Settings

Open CraftBook in the list of mods and press Config. On Fabric that needs Mod Menu.

You can also edit `config/doolemc_craftbook.json` and restart the game. A file the mod cannot read is left alone and the defaults are used. If you then save from the game, the old file is kept as `doolemc_craftbook.json.broken`. Your ticks are in `config/doolemc_craftbook-ticks.json`.

| Option | Default | What it does |
| --- | --- | --- |
| `list` | `true` | The list on your screen while you carry the book. The key **N** changes this too. |
| `ticks` | `true` | Gathered items stay on that list with a tick. With `false` they disappear from it. |
| `toasts` | `true` | A note in the corner when an item is gathered and when the list is complete. |
| `listX`, `listY` | `1.0`, `0.4` | Where it is, from 0 (left, top) to 1 (right, bottom). |
| `listSize` | `100` | Its size in per cent, from 30 to 200. |

## Versions

| Minecraft | Fabric | NeoForge | Java | Branch |
| --- | --- | --- | --- | --- |
| 26.4.1 | Yes | Yes | 25 | `port/26.4.1` |
| 26.3 | Yes | Yes | 25 | `port/26.3` |
| 26.2 | Yes | Yes | 25 | `port/26.2` |
| 26.1.2 | Yes | Yes | 25 | `port/26.1.2` |
| 1.21.1 | Yes | Yes | 21 | `port/1.21.1` |

This branch is for 26.4.1. Every version has the same features. In 1.21.1 the game itself knows less about some recipes: those without a fixed result, such as dyed shulker boxes and suspicious stew, are not in the book, and a machine from another mod only shows what it makes.

Fabric needs loader 0.18.4 or newer and Fabric API.

## Modpacks and servers

You may put the mod in any modpack.

The id of the mod is `doolemc_craftbook` and that of the book `doolemc_craftbook:craftbook`. Up to version 1.1.0 they were `craftbook` and `craftbook:craftbook`: books and settings from then are taken over, but recipes and quests of a pack that name the old id need the new one.

The mod adds an item, so a server that has it needs it on every client as well, in the same version. You can join servers without it; there are no books there.

The recipes come from the server when you join and again after `/reload`, so recipes changed by a data pack are right in the book too.

## Build from source

Needs JDK 25. The mod version is set in `gradle.properties`.

    git clone https://github.com/doolecg/craftbook.git
    cd craftbook
    ./gradlew build

The jars are written to `fabric/build/libs` and `neoforge/build/libs`.

Tests in the game:

    ./gradlew :neoforge:runGameTestServer
    ./gradlew :fabric:runGameTest
    ./gradlew :fabric:runClientGameTest

`./gradlew :neoforge:runClientDrive` plays the main steps in a NeoForge client on its own. It needs a flat world in `neoforge/run/drive/saves/drive`.

## Report a problem

[Open an issue](https://github.com/doolecg/craftbook/issues) with the version of the mod and the loader, what you did, and the game log.

For questions and help, join the [Discord](https://discord.gg/2vVK69Byt2).

## Licence

Copyright © 2026 doolecg. CraftBook is free software under the [GNU General Public License, version 3](LICENSE): you may use, change and share it. If you share it or a changed version, share your source code under the same licence and credit it, as the additional term in [LICENSE](LICENSE) asks:

> CraftBook by doolecg, https://github.com/doolecg/craftbook

Up to version 1.1.0 all rights were reserved.

CraftBook is not an official Minecraft product and is not approved by or associated with Mojang or Microsoft.
