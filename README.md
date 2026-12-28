# CraftBook for Voxelyn

A craftable book that shows every recipe and keeps your shopping list. This is the Voxelyn port of
[CraftBook](https://github.com/doolecg/craftbook) 1.1.0, for Minecraft 26.4.1. What it does and how to use it is in the
README there; this file only says what is different.

## Different from the Fabric and NeoForge versions

- **Id:** the mod is `doolemc_craftbook` here and the book is `doolemc_craftbook:craftbook`, so that it never clashes with
  another mod called CraftBook. A world last used with 1.1.0 or older for Fabric or
  NeoForge loses its CraftBooks when it is opened with this version.
- **Servers:** a Voxelyn server and its players need the same version of CraftBook. A player with CraftBook cannot join
  a Voxelyn server without it, because Voxelyn wants the same content mods on both ends. A vanilla server lets them in;
  there are no books there.
- **Bags of other mods:** a book is found in shulker boxes, bundles, and bags that keep their items the same way, such as
  Traveler's Backpack. Voxelyn has no common way yet to ask an item what is inside, so other bags are not looked into.
- **Slots for accessories:** the player slots of Voxelyn are looked at. Trinkets is not supported, because that mod does
  not run on Voxelyn yet.
- **Creative menu:** the book is the last item of Tools & Utilities, not next to the book and quill.

Settings are in the Mods menu, and in `config/doolemc_craftbook.json`.

## Build

Needs JDK 25 and the Voxelyn dev kit. `voxelynKit` in `gradle.properties` says where the kit is.

    ./gradlew build
    ./gradlew runGameTest
    ./gradlew runClient -PclientDir=run/check -PworldCheck=src/check/book.txt

The jar is written to `build/libs`. The last command plays the main steps in a client on its own and puts pictures in
`run/check/screenshots`; `src/check/more.txt` has further steps. The places of the clicks are for a window of 1920x1080
at GUI scale 3, which is set in `options.txt` of that folder.

The classes outside `dev.doolemc.craftbook.voxelyn` are nearly those of the original, to make later versions easy to
bring over.

## Licence

Copyright © 2026 doolecg. CraftBook is free software under the [GNU General Public License, version 3](LICENSE): you may use, change and share it. If you share it or a changed version, share your source code under the same licence and credit it, as the additional term in [LICENSE](LICENSE) asks:

> CraftBook by doolecg, https://github.com/doolecg/craftbook
