# Potion timers on stat boosts

A divine potion gives you two things to watch: how long the potion lasts, and the boosts it is holding up. This plugin can show them as one line.

## Combined (the default)

With **Combine potion timers with stat boosts** on, the potion's time left is shown on each stat it boosts:

```
Ranged   +12   3:54
```

The separate potion timer is hidden, since the stat line now says the same thing.

## Separate

Turn the setting off and you get the potion as a timer in its own group, and the stats as plain boosts:

```
Divine ranging   3:54        Ranged   +12
```

Use this if you want potion timers together with your other buffs.

If the Stat boosts group is hidden, the potion keeps its own timer either way, so you never lose sight of it.

![Stat boosts with a potion timer shown on the first stat](images/potion-timers.png)

## Other stat boost settings

All in the plugin's settings:

- **Stat boosts**: which boosted or drained stats to show.
- **Show next drain / restore**: the time until boosted stats next drop by one, and drained stats next recover.

## Alerts on a combined potion

An alert is set on the potion itself (find it by name with the search box). While combined, its flash shows on the stat lines, since that is where the time is.

Next: [Hide what you don't want](hiding-effects.md)
