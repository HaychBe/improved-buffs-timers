# Improved Buffs & Timers

Shows your timers, buffs and stat boosts in clean overlays that you can place anywhere, instead of infoboxes.

It tracks everything the built-in Timers & Buffs plugin does, plus the stat boosts from Boosts Information, and lets you choose how each set is drawn.

## Features

- **Four styles**: text list, bars, icon grid with a cooldown sweep, and a compact style with no background.
- **Groups**: effects are split into Buffs, Combat, Cooldowns and Stat boosts. Each group is its own overlay with its own style, sort order, position and growth direction. Make your own groups, move effects between them, or pop a single effect out to place it on its own.
- **Layout mode**: shows every group with stand-in effects so you can drag them into place without having anything active. You choose how many stand-ins to show, and **Test expiry** counts them down so you can see warnings and alerts without waiting for a real timer.
- **Combined potion timers**: a timed potion's time left can be shown on the stats it boosts ("Ranged +12 3:54") instead of as a separate timer.
- **Per-effect on/off**: untick any effect you never want to see.
- **Expiry warning**: timers change colour, and optionally flash, when they are about to run out.
- **Expired timers stay briefly**: optionally keep a timer on show as "Expired" for a few seconds after it runs out, so you notice it has gone.
- **Bar colours**: give any effect its own bar colour.
- **One effect in several groups**: show an effect in other groups as well as its own, so a small group can repeat a few timers from your main lists.
- **A look per group**: any group can have its own font, text size, colours and sizes, instead of the ones every group shares.
- **Share and reset**: copy your whole setup, or a single group, as a line of text for someone else to paste in. Choose which parts to share or use: groups, positions, alerts and colours. Reset any part to its defaults, with an undo.
- **Saved setups**: keep several whole setups under names, such as one for bossing and one for skilling, and switch between them from the top of the side panel.
- **Alerts per effect**: have any timer send a RuneLite notification, play a sound of your choice, or flash its line in a colour you pick when it is about to run out.
- **Growth direction**: each group can grow down, up, left or right, so it stays put against whichever edge of the screen you place it.

## Using it

1. Open the side panel with the potion icon, or Shift-right-click any of the plugin's overlays and choose **Open panel**.
2. Turn on **Layout mode**, then hold Alt and drag each group where you want it.
3. Pick a style, sort order and growth direction for each group. Open a group's effect list to switch effects off.
4. Click the three dots beside an effect to move it to another group, pop it out on its own, or set its alerts.
5. Still in layout mode, click **Test expiry** to see how your warnings and alerts look and sound.

Colours, sizes, font, the text list's background, the expiry warning, alert sound volume and stat boost options are in the plugin's settings. Alerts go off when a timer drops under the **Warn when under** time.

If the built-in **Timers & Buffs** plugin is also on, you will see everything twice. Turn it off in the plugin list; this plugin cannot do that for you.

## Guides

Short step-by-step guides:

- [First setup](docs/first-setup.md)
- [Change how a group looks](docs/group-appearance.md)
- [Make your own group](docs/custom-groups.md)
- [Set an alert](docs/alerts.md)
- [Potion timers on stat boosts](docs/potion-timers.md)
- [Hide what you don't want](docs/hiding-effects.md)
- [Share, paste and reset a setup](docs/sharing.md)

## Notes

- Only your own freeze timers are shown, never an opponent's.
- Groups, switched-off effects and alerts are saved per RuneLite profile.
- Notifications follow your RuneLite notification settings. Alert sounds are the game's own sound effects, played at the plugin's volume setting, and only while you are logged in.

## Future improvements

Ideas that are not built yet:

- **Place-specific groups**: a group that only shows in places you choose, such as a "Vorkath" group with Vengeance and antifire that appears when you enter the fight. Places would come from a built-in list of common bosses and activities, or be added by standing there and clicking a button, which remembers that whole area of the map rather than one tile. The group disappears when you leave or teleport away, and your everyday groups can be hidden while it is showing.

## Versions

This is version 1.0.0. See the [changelog](CHANGELOG.md) for what each version changed.

## Licence

BSD 2-Clause. Timer detection is adapted from RuneLite's Timers & Buffs and Boosts Information plugins; their copyright notices are kept in the files concerned.
