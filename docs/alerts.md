# Set an alert

Any timer can tell you when it is about to run out, in up to three ways. Alerts are set per effect, so your stamina potion can ding while your antifire only flashes.

## Set one up

1. In the side panel, open the group holding the effect.
2. Click the three dots beside the effect.
3. Under **When about to run out**, tick any of:
   - **Send a notification**: a RuneLite notification, following your RuneLite notification settings.
   - **Play a sound**: pick which one from the **Sound** menu just below. Each sound plays once as you choose it.
   - **Flash its line**: the effect flashes in its own colour. Choose the colour with **Flash colour...**.

A small bell appears beside any effect that has an alert.

![An effect's three-dot menu, with the alert options at the bottom and the list of sounds open](images/alert-menu.png)

## When alerts go off

When the timer drops under the **Warn when under** time in the plugin's settings. Set that to 10 and you get 10 seconds' notice. If it is set to 0, alerts go off in the last second.

## Try it without waiting

1. Turn on **Layout mode**.
2. Click **Test expiry**.

The stand-in effects count down through the warning time and run out, and any alerts you have set go off for real. Effects with an alert are used as stand-ins first, so the one you just set up is the one you see. You need to be logged in to get the notification and sound.

![Test expiry running, with one effect flashing in its alert colour](images/test-expiry.png)

## Too quiet?

Raise **Alert sound volume** in the plugin's settings. It is separate from the game's own sound effect volume, so alerts still play with game sounds turned down.

## Good to know

- A timer that starts already under the warning time, such as a short stun, does not alert.
- A timer that ran out while you were logged out does not alert when you log back in.
- Stat boosts and counters have no alert, because they have no countdown.

Next: [Potion timers on stat boosts](potion-timers.md)
