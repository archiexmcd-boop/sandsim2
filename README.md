# SandFarmSim

Paper plugin version of the Sand Sim + Farm Sim Skript.

Needs Paper 1.21.4 or newer and Java 21.

## Build

    mvn package

The jar ends up in `target/SandFarmSim.jar`. Drop it in your `plugins` folder.

## Setup

1. Stand in your world and run `/sandsim` or `/farmsim` as an op to convert the area.
2. Hold an item and run `/setsand` and `/joe setitem` to set what players receive.
3. Settings are in `plugins/SandFarmSim/config.yml`.

## Commands

    /sandsim                convert the area to sand (op)
    /sandsim getshovel      get the shovel
    /sandsim setmine        save the sand mine location (op)
    /sandsim tp             teleport to the saved location
    /farmsim                convert the area to farm (op)
    /farmsim gethoe         get the hoe
    /simworld               set this world as the sim world (op)
    /simworld hologram      move the hologram to you (op)
    /setsand, /sand         set and get the sand item
    /freeshovel             free shovel, 30s cooldown
    /joe, /joe setitem      Farmer Joe
    /createwarp, /delwarp, /warps, /<warpname>
    /upgradeitem <player> <stat> <value> [set]   upgrade a held shovel or hoe (op)

## Permissions

    sandfarm.admin   conversion and sim world (op)
    sand.set         /setsand
    farmerjoe.set    /joe setitem
    warps.create     /createwarp and /delwarp
