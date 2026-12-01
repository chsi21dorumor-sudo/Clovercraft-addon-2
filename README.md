# Clover Craft Addon - New Grimoires

Adds three grimoires to **Clover Craft 0.4.0 (NeoForge 1.21.1)**:

| Grimoire | Base | Form 1 | Form 2 |
|---|---|---|---|
| **Patri** (Light Magic, bright light katana) | Light elf | **Dark Elf** (Demon Light Magic) | **Blacklight** (despair) |
| **Solene** (Sun & Moon Magic) | Sun & Moon | **Mana Zone** | **Solaris** (day) / **Lunaris** (night) |
| **Magna Swing** (Fire Magic) | Fire | **Soul Chain Deathmatch** | **Anti-Magic** |

Every character has 5 skills per form (the same 5-slot / rank-unlock layout as the base characters),
full melee combos, dashes, guard, transformations and revert.

## Build with GitHub (no local setup)

1. Create a **private** GitHub repo.
2. Upload the contents of `batch_1` ... `batch_5` (any order, keep folder structure, merge into the repo root; if you already uploaded an older version, overwrite the files).
   `batch_1` already contains `libs/clovercraft-0.4.0-compile-stub.jar` (classes only, 4 MB), so you do NOT need to upload the 68 MB mod jar.
3. Open the **Actions** tab. The workflow `Build addon jar` runs on every push (or press *Run workflow*).
4. When it finishes, open the run and download the artifact **cloveraddon-jar**. Put `cloveraddon-0.1.0.jar` in your `mods` folder next to Clover Craft, GeckoLib and Photon.

If `.github/workflows/build.yml` did not upload (hidden folder), use *Add file > Create new file*, type
`.github/workflows/build.yml` as the name and paste the file's contents.

## In game

* Creative tab **Clover Craft: New Grimoires** has the three grimoires (right-click to bind), or run `/cloveraddon bind patri|solene|magna` (op).
* Skills unlock by rank exactly like the base mod: base skills at ranks 1-6, form 1 at rank 7, form 2 at rank 10.
  Use the base mod's `rank` admin command to jump ahead while testing.
* Solene's form 2 is chosen when you transform: day = Solaris, night = Lunaris.

## Notes

* This addon reuses the rigs, animation clips and sounds of Yami (Patri, with a customized light katana), Noelle (Solene) and Luck (Magna, no shoes, gauntlets only in Soul Chain / Anti-Magic) with new
  textures, new geometry (Solaris halo/lance/shield, Lunaris crescent/glaives), new moves and new spell logic.
  It contains derived Clover Craft assets, so keep the repo private and do not redistribute it.
* Unofficial fan project. Black Clover belongs to Yuki Tabata / Shueisha.
