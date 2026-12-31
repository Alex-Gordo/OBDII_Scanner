# Roadmap

Ideas that the owner has accepted for later. Nothing here is built yet, and each one still gets a short plan with a choice of scope first.

The first five come from a comparison with [obd2-reader](https://github.com/zakwakian/obd2-reader), the last two from a look at speed and reliability, both on 31 December 2026. The order is not a priority.

| Idea | What it adds | What the app does today |
| --- | --- | --- |
| Keep the screen on | The phone does not lock while the dial is open | Only during the parked part of **Test my car** |
| Floating mini window | A few readings on top of another app, such as Waze (Android picture-in-picture) | Split screen works, with the dial in its own half |
| Backup file | Trips, statistics, and settings in one file, to restore after a reinstall or on a new phone | Uninstalling the app deletes them |
| Trouble code history | When each code first appeared, was last seen, and went away, for each car | Only the codes of this moment |
| "Were the codes cleared recently?" | A plain verdict in the used-car check, from distance and warm-ups since the codes were cleared and unfinished self-tests | The used-car report lists the distance and the self-tests, without a verdict |
| Quicker needle on the ES 300h | The needle stops while the hybrid control units are read. One unit per round would cut the longest stop from about 1.6 to 0.8 seconds, calculated for a simulated adapter at 60 ms per command | All three units are read in one go. Hybrid values are newer that way |
| Auto-start that works by itself | The phone notices the adapter when you get in, and the app connects (Android companion device presence) | Auto-start waits for the adapter to connect to the phone, which a Bluetooth LE adapter probably never does by itself. Needs the adapter to confirm |
