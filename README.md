# Improved Buffs & Timers

Shows your timers, buffs and stat boosts in clean overlays that you can place anywhere, instead of infoboxes.

It tracks everything the built-in Timers & Buffs plugin does, plus the stat boosts from Boosts Information, and lets you choose how each set is drawn.

## Features

- **Four styles**: text list, bars, icon grid with a cooldown sweep, and a compact style with no background.
- **Groups**: effects are split into Buffs, Combat, Cooldowns and Stat boosts. Each group is its own overlay with its own style, sort order and position. Make your own groups, move effects between them, or pop a single effect out to place it on its own.
- **Layout mode**: shows every group with stand-in effects so you can drag them into place without having anything active.
- **Combined potion timers**: a timed potion's time left can be shown on the stats it boosts ("Ranged +12 3:54") instead of as a separate timer.
- **Per-effect on/off**: untick any effect you never want to see.
- **Expiry warning**: timers change colour, and optionally flash, when they are about to run out.

## Using it

1. Open the side panel with the gold clock icon, or Shift-right-click any of the plugin's overlays and choose **Open panel**.
2. Turn on **Layout mode**, then hold Alt and drag each group where you want it.
3. Pick a style and sort order for each group. Open a group's effect list to move effects or switch them off.

Colours, sizes, the expiry warning and stat boost options are in the plugin's settings.

If the built-in **Timers & Buffs** plugin is also on, you will see everything twice. Turn it off in the plugin list; this plugin cannot do that for you.

## Notes

- Only your own freeze timers are shown, never an opponent's.
- Groups and switched-off effects are saved per RuneLite profile.

## Future improvements

Ideas that are not built yet:

- **Per-group appearance**: let a group override the font, text size, colours and sizes, which are currently the same for every group.
- **Linger on expiry**: keep a timer visible for a few seconds as "Expired" instead of it vanishing.
- **Share and reset layouts**: copy a whole setup as text for someone else to paste in, and a button to reset to the defaults.
- **Background options**: a toggle and opacity for the text list's background, and an option to show the time inside the icon in the icon grid.
- **Per-effect bar colour**: bars are currently coloured by category only.

## Licence

BSD 2-Clause. Timer detection is adapted from RuneLite's Timers & Buffs and Boosts Information plugins; their copyright notices are kept in the files concerned.
