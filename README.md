<p align="center">
  <img src="docs/images/hero.jpg" alt="CraftBook: every recipe and your shopping list in one book">
</p>

<p align="center">
  <b>A craftable book that shows every recipe and keeps your shopping list.</b><br>
  Pick what you want to make and how many. The book adds up everything you need and counts what you already carry.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Minecraft-1.21.1-709ee6?style=flat-square&labelColor=171619" alt="Minecraft 1.21.1">
  <img src="https://img.shields.io/badge/Fabric-yes-f3cd80?style=flat-square&labelColor=171619" alt="Fabric: yes">
  <img src="https://img.shields.io/badge/NeoForge-yes-f3cd80?style=flat-square&labelColor=171619" alt="NeoForge: yes">
  <img src="https://img.shields.io/badge/licence-all%20rights%20reserved-969ca6?style=flat-square&labelColor=171619" alt="Licence: all rights reserved">
</p>

<p align="center">
  <a href="https://www.youtube.com/watch?v=Y-W61MCLMjA">Video</a> |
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
3. Put the book in your off hand. What is still missing stays on your screen while you collect it.

## Video

<a href="https://www.youtube.com/watch?v=Y-W61MCLMjA"><img src="https://i.ytimg.com/vi/Y-W61MCLMjA/maxresdefault.jpg" alt="Watch CraftBook on YouTube" width="100%"></a>

## Features

### Look up any recipe

Type a name on the left page. Click an ingredient to see how that is made, and **Back** to return.

<img src="docs/images/search.gif" alt="Looking up a piston, then the iron ingot in it" width="100%">

### Say how many you want

The right page adds up the parts of everything you saved, counted in stacks: `3 Stacks + 15 (207)`.

<img src="docs/images/amount.gif" alt="207 pistons go on the list and the totals grow" width="100%">

### Break a part down

Click a line to see what it is made of. The small arrows choose another recipe, such as another wood.

<img src="docs/images/parts.gif" alt="Planks broken down into logs of three kinds of wood" width="100%">

### The list on your screen

Hold the book in your off hand. The list shows what is still missing and gets shorter as you pick things up.

<img src="docs/images/collect.gif" alt="The list gets shorter as two barrels are emptied" width="100%">

### Put it where you like

Press **Move list**, drag the list to its place and scroll to make it smaller or larger.

<img src="docs/images/move.gif" alt="The list dragged into another corner and made smaller" width="100%">

### Share it on a lectern

Everyone can read a book on a lectern. Only the book in your hand can be changed.

<img src="docs/images/lectern.gif" alt="A CraftBook put on a lectern and read there" width="100%">

### All the controls

| | |
| --- | --- |
| Right-click with the book | Opens it. |
| Click an item or an ingredient | Shows its recipe. |
| `-` and `+` | One less or one more. With Shift a whole stack. |
| `-` at 1 | Takes the item off the list. |
| Click a line under Total | Breaks it down, or joins it again. |
| `<` and `>` | Another recipe for the same thing. |
| Mouse wheel | Turns the page under the cursor. |
| **Move list** | Moves the list on your screen and changes its size. |
| Right-click a lectern with the book | Puts it on the lectern. |

## Good to know

- Amounts go up to 99999, and a book holds up to 100 items.
- A line with a tick is done. It then shows everything you carry, which can be more than you need.
- The count is of what you carry: hotbar, inventory, armour and off hand. Chests are not counted.
- A part that is made several at a time, such as planks, is rounded up to whole crafts, once for everything on the list together.
- Crafting, smelting, blasting, smoking, campfire, stonecutting and smithing recipes are shown. Brewing is not, because the game does not pass those recipes on.
- A machine from another mod appears with what it makes. What goes in is not known, so it can be looked at, but not added to the list.
- Recipes without a fixed result, such as dyed shulker boxes and suspicious stew, are not shown.
- If a mod is removed, its items stay in the book in grey and come back with the mod.

## Settings

Open CraftBook in the list of mods and press Config. On Fabric that needs Mod Menu.

You can also edit `config/craftbook.json` and restart the game. A file the mod cannot read is left alone and the defaults are used. If you then save from the game, the old file is kept as `craftbook.json.broken`.

| Option | Default | What it does |
| --- | --- | --- |
| `list` | `true` | The list on your screen while the book is in your off hand. |
| `listX`, `listY` | `1.0`, `0.4` | Where it is, from 0 (left, top) to 1 (right, bottom). |
| `listSize` | `100` | Its size in per cent, from 30 to 200. |

## Versions

| Minecraft | Fabric | NeoForge | Java | Branch |
| --- | --- | --- | --- | --- |
| 26.4.1 | Yes | Yes | 25 | `main` |
| 26.3 | Yes | Yes | 25 | `port/26.3` |
| 26.2 | Yes | Yes | 25 | `port/26.2` |
| 26.1.2 | Yes | Yes | 25 | `port/26.1.2` |
| 1.21.1 | Yes | Yes | 21 | `port/1.21.1` |

This branch is for 1.21.1. Every version has the same features. In 1.21.1 the game itself knows less about some recipes: those without a fixed result, such as dyed shulker boxes and suspicious stew, are not in the book, and a machine from another mod only shows what it makes.

Fabric needs loader 0.18.4 or newer and Fabric API.

## Modpacks and servers

You may put the unmodified mod in any modpack.

The mod adds an item, so a server that has it needs it on every client as well. You can join servers without it; there are no books there.

The recipes come from the server when you join and again after `/reload`, so recipes changed by a data pack are right in the book too.

## Build from source

Needs JDK 21. The mod version is set in `gradle.properties`.

    git clone -b port/1.21.1 https://github.com/doolecg/craftbook.git
    cd craftbook
    ./gradlew build

The jars are written to `fabric/build/libs` and `neoforge/build/libs`.

Tests in the game:

    ./gradlew :neoforge:runGameTestServer
    ./gradlew :fabric:runGameTest

`./gradlew :neoforge:runClientDrive` and `./gradlew :fabric:runClientDrive` use the book in a client on their own. They need a flat world in `run/drive/saves/drive` of that loader.

## Report a problem

[Open an issue](https://github.com/doolecg/craftbook/issues) with the version of the mod and the loader, what you did, and the game log.

## Licence

Copyright © 2026 doolecg. All rights reserved. You can read the code here, but it is not open source: apart from [use in modpacks](#modpacks-and-servers), nothing may be copied, changed or shared again without written permission. The full text is in [LICENSE](LICENSE).

CraftBook is not an official Minecraft product and is not approved by or associated with Mojang or Microsoft.
