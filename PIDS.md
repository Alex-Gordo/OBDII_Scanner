# Hybrid PID tables — IS 300h and ES 300h

This file records **publicly documented** diagnostic requests used by the app. It is a research cross-check, not a Toyota service manual. Nothing here was copied from Dr. Prius, Hybrid Assistant, Car Scanner, or Torque Pro binaries. Formulas below are the same community/SAE equations those tools publish in PID lists and forum posts.

**None of the manufacturer PIDs have been verified on the owner's cars.** Missing replies show as `no response`.

## Confidence levels

| Level | Meaning |
| --- | --- |
| **SAE** | ISO 15031-5 / SAE J1979 formula. Still confirm the car supports the PID. |
| **High** | Same header, request, and formula appear in at least two independent public sources (Torque PID file, Pelican/OBDb, Techstream data-list reprint, or a second forum PID list). |
| **Medium** | One strong public source, or two sources that agree on the request but not every byte offset. Likely on a sibling Toyota hybrid; unverified on this Lexus. |
| **Low** | Fallback for TNGA / chemistry / CGW. Address or formula may differ by year and market. |

## Sources

1. SAE J1979 / ISO 15031-5 Mode 01 formulas (RPM, speed, coolant, MAF, fuel rate, `015B`, `019A`).
2. PriusChat Torque PID workbook, Gen 3 Prius (`zvw30-custom-pids-for-torque-android-app-12nov12`): `2181`, `2187`, `2198`, `2101`, `2161`/`2162`, `2167`/`2168`, `2170`/`2171`, `2175`, `2195`, `219B`.  
   https://www.priuschat.com/attachments/zvw30-custom-pids-for-torque-android-app-12nov12-xlsx.62564/
3. PriusChat NHP10 / Prius C Torque list (same 7E2 Mode 21 layout).  
   https://attachments.priuschat.com/attachment-files/2019/01/159855_NHP10_Custom_PIDs_for_Torque_Android_App_12Nov12_-_US.txt
4. ClubLexus thread: Torque Prius Gen 3 set used on ES 300h; extra `2181` blocks 15–17.  
   https://www.clublexus.com/forums/hybrid-technology/856039-hybrid-systems-monitoring-with-torque-app.html
5. Lexus Owners Club: 2021 IS 300h owner reports Torque Prius Gen 3 PIDs produce data.  
   https://www.lexusownersclub.co.uk/forum/topic/129732-new-2021-is300h-f-sport-just-about-perfect-a-missing-hud-solution/
6. Pelican / OBDb Lexus ES 300h parameters (2012–2026): `2181` blocks on `7E2`, `2187` temps, `2101` SOC bits 168–175, `2161`/`2162` MG RPM, `2168` MG2 torque, `2170` inverter temp, `221F5B` SOC on `7D2`, `2210A4` generator inverter temp, `2210A1` motor torque. Many rows are marked “tester needed”.  
   https://pelican.clutch.engineering/cars/lexus/es-300h/parameters
7. Pelican / OBDb Lexus IS parameters: SAE `015B`, `019A` on `7E2` for some IS years.  
   https://pelican.clutch.engineering/cars/lexus/is/parameters
8. PriusChat Gen IV Prius Torque thread: Mode 21 often unsupported on `7D2`; ScanGauge-derived Mode 22 `227A76`, `227A53`, `221093`, `221089`, `2210AB`.  
   https://priuschat.com/threads/gen-iv-prius-custom-pids-for-torque-app.163271/
9. ScanGauge X-Gauge list for 2018+ Camry / 2019+ RAV4 / 2020 Corolla Hybrid: `7D2` `227A76` SOC, `227A53` current/voltage, `221093` inverter coolant.  
   https://www.scangauge.com/x-gauge-commands/corolla-hybrid/
10. PriusChat 2025 Corolla hybrid Torque list: `7D2` `2210A0`/`2210A1` MG RPM/torque, `2210A4`/`2210A5` inverter temps, `22103A`/`22103B` MG temps, `2210B2` inverter coolant, `747` `221807` WIN/WOUT.  
    https://attachments.priuschat.com/attachment-files/2025/02/264232_corollaPIDs.txt
11. comma.ai opendbc / openpilot: hybrid control computer at `0x7E2` (KWP) or `0x7D2` (UDS); HV battery `0x747` / `0x713`. Address map only, not PID formulas.  
    https://github.com/commaai/opendbc
12. Public Techstream data-list reprints for 2020 ES 300h NiMH: 34 modules, **11** sense blocks (~16 V on 1,2,9,10,11 and ~32 V on 3–8), MG1/MG2 RPM and torque, inverter temps.  
    https://www.lexguide.net/data_list_active_test-3828.html
13. PriusChat owner notes on Dr. Prius “voltage diff”: healthy packs often ~0.1 V; brief peaks toward 0.3 V are commonly treated as still acceptable; sustained higher delta is a warning. Guidance only.  
    https://priuschat.com/threads/can-anyone-tell-me-how-the-dr-prius-app-readout-should-be-on-a-healthy-battery.248799/

## Shared SAE Mode 01 (engine ECU `7E0` unless noted)

| Request | Signal | Formula | Confidence |
| --- | --- | --- | --- |
| `0101` | MIL, DTC count, readiness | SAE bitfields | SAE |
| `0104` | Engine load | `A*100/255` % | SAE |
| `0105` | Coolant | `A-40` °C | SAE |
| `010C` | Engine RPM | `(256A+B)/4` | SAE |
| `010D` | Speed | `A` km/h | SAE |
| `010F` | Intake air | `A-40` °C | SAE |
| `0110` | MAF | `(256A+B)/100` g/s | SAE |
| `0111` | Throttle | `A*100/255` % | SAE |
| `012F` | Fuel level | `A*100/255` % | SAE |
| `0121` | Distance with the engine light on | `256A+B` km | SAE |
| `0130` | Warm-ups since codes cleared | `A` | SAE |
| `0131` | Distance since codes cleared | `256A+B` km | SAE |
| `0142` | Control-module voltage | `(256A+B)/1000` V | SAE |
| `0149` | Accelerator pedal position D | `A*100/255` %, rests above zero. Engine sound only. Not verified on the Lexus. | SAE |
| `015E` | Engine fuel rate | `(256A+B)*0.05` L/h | SAE |
| `015B` on `7E2` | Hybrid pack remaining charge | `A*100/255` % (same ratio as community `A*20/51`) | SAE / High |
| `019A` on `7E2` | HEV battery voltage / current | 6 data bytes: A support, C/D `raw/64` V, E/F signed `/10` A | SAE; Pelican marks support on some IS/ES years |

### Extra sensors on the "All sensors" page

`0100`, `0120`, up to `01E0` list the readings a car has, 32 per reply. The app then asks only for those. All formulas are SAE, as published in the [OBD-II PID list](https://en.wikipedia.org/wiki/OBD-II_PIDs), and unverified on the owner's cars.

| Request | Signal | Formula |
| --- | --- | --- |
| `0106` to `0109` | Fuel trims, short and long term, banks 1 and 2 | `A*100/128 - 100` % |
| `010B`, `0133` | Intake manifold and outside air pressure | `A` kPa |
| `010E` | Ignition timing advance | `A/2 - 64` ° |
| `0114`, `0115` | Oxygen sensors 1 and 2 | `A/200` V |
| `011F` | Time since engine start | `256A+B` s |
| `0123`, `0159` | Fuel rail pressure | `(256A+B)*10` kPa |
| `0124`, `0134`, `0144` | Air-fuel ratio, measured and asked for | `(256A+B)*2/65536` |
| `012C`, `012E`, `0145`, `0147`, `014A`, `014C`, `015A` | EGR, purge, throttle, and pedal positions | `A*100/255` % |
| `0132` | Fuel vapour pressure | signed `(256A+B)/4` Pa |
| `013C` to `013F` | Catalytic converter temperatures | `(256A+B)/10 - 40` °C |
| `0143` | Absolute engine load | `(256A+B)*100/255` % |
| `0146`, `015C` | Outside air, engine oil | `A-40` °C |
| `0161`, `0162` | Engine torque asked for and delivered | `A-125` % |
| `0163` | Engine reference torque | `256A+B` Nm |
| `01A6` | Odometer | 32-bit value `/10` km |

The page marks a long-term fuel trim from 10 % up or down as worth a check. That is a [general workshop rule](https://www.aa1car.com/library/what_is_fuel_trim.htm), not a Lexus limit. Its other limits are those of the alerts.

Mode 02 freeze frame 0 uses the same formulas: request `02 PID 00`, reply `42 PID 00 data`. PID `02` names the code that caused the frame, and `0000` means there is none. SAE, and unverified on the owner's cars.

Mode 06 self-test results: `0600`, `0620` up to `06A0` list the supported monitors, and `06 MID` reads one. Each result is nine bytes: monitor, test, unit, value, minimum, maximum. Monitors `A2` to `AD` are misfires of cylinders 1 to 12, where test `0B` is the average over ten drives and `0C` the current drive. Units from `80` up are signed. SAE, with the tables cross-checked against [python-OBD](https://github.com/brendan-w/python-OBD). Unverified on the owner's cars. Tests numbered `80` and up are the maker's own, so the app shows their limits but does not name them.

Brake (`7B0`, reply `7B8`) and airbag (`780`, reply `788`) codes are read with Toyota Mode 13, once per check and only while parked. **Low**: the brake address is in [ELM327-emulator](https://github.com/Ircama/ELM327-emulator), the airbag address in [openpilot](https://docs.comma.ai/_modules/selfdrive/car/toyota/values.html), and neither shows that these cars answer Mode 13 there. A reply that does not have exactly the announced number of codes is shown as unclear, with its bytes. A unit that does not answer is asked once more with UDS `19020D` ([format](https://uds-simulation.vercel.app/docs/sid_0x19), [status bits](https://pyudskit.readthedocs.io/en/latest/reference/dtc-status-bits/)): failing, pending, and confirmed codes. This is the standard request of newer cars, also unconfirmed here. The app shows the code without its failure type byte.

Plain-language code meanings were checked against the [2AR-FXE list](https://toyota-club.net/files/techdata/dtc/ems_2arfxe.htm) (a related engine: the IS 300h has the 2AR-FSE), a [Prius brake list](https://prius.ecrostech.com/GenInfo/DTCs/Brake.htm), and public [P0Axx](https://en.avtotachki.com/kody-neispravnostey-gibrida-p0axx/) and [hybrid](https://thehybridgeek.happyfox.com/kb/article/13-hybrid-battery-system-trouble-codes-explained-what-they-mean-and-what-to-do) lists. The `U` codes follow a [network code list](https://www.aa1car.com/trouble-codes/can_codes.htm).

`ATRV` asks the adapter, not the car, for the voltage at the plug.

Mode 03 / 07 / 0A DTCs are SAE. Toyota Mode 13 on `7E2` is community and **Low**.

## Lexus IS 300h (2019, XE30, 2AR-FSE)

Working model: pre-TNGA, hybrid ECU `7E2`→`7EA`, NiMH 32 modules × 7.2 V = 230.4 V. Community OBD “blocks” are usually module pairs (~14.4 V), so **16 blocks** is the working guess. A 2021 IS 300h owner reported Torque’s Prius Gen 3 set produced data; that is supporting evidence, not a lab verification of this 2019 car.

| Header | Request | Signal | Formula | Confidence | Sources |
| --- | --- | --- | --- | --- | --- |
| `7E2` | `2181` | Block voltages | `(256A+B)*79.99/65535` V; all words before the aux word, so a dead block (near 0 V) stays in the list, then aux and pack | High | 2, 5, 6 (ES sibling) |
| `7E2` | `2181` | Aux 12 V | `(256A+B)*79.9/65535 - 40` | High | 2 |
| `7E2` | `2181` | Pack VB | `(256A+B)/10` V | High | 2 |
| `7E2` | `2187` | Intake + TB temps | `raw*255.9/65535 - 50` °C (Pelican `raw*0.0039047837-50`) | High | 2, 6 |
| `7E2` | `2101` | SOC | data byte 21 (bits 168–175) `*20/51` | High | 2, 6 |
| `7E2` | `2198` | Pack current | `(256A+B)/100 - 327.68` A | High | 2 |
| `7E2` | `2198` | Charge / discharge limits | `C/2-64` kW, `D/2-64` kW | High | 2 |
| `7E2` | `2198` | SOC min/max | `H/2`, `G/2` | High | 2 |
| `7E2` | `015B` | SOC | `A*100/255` | High | 2, 7 |
| `7E2` | `019A` | HEV V / I | SAE `019A` | Medium | 7 |
| `7E2` | `2161` | MG1 temp, RPM | `A-40` °C; `(256D+E)-32768` rpm | High | 2, 6 |
| `7E2` | `2162` | MG2 temp, RPM | same layout as `2161` | High | 2, 6 |
| `7E2` | `2167` | MG1 torque | `(256A+B)/8 - 4096` Nm | High | 2 |
| `7E2` | `2168` | MG2 torque | `(256A+B)/8 - 4096` Nm | High | 2, 6 |
| `7E2` | `2170` | MG1 inverter temp | `A-40` °C | High | 2, 6 |
| `7E2` | `2171` | MG2 inverter temp | `A-40` °C | High | 2, 6 |
| `7E2` | `2175` | Inverter coolant | byte D `- 40` °C | Medium | 2 |
| `7E2` | `2195` | Block internal resistance | `byte/1000` Ω | Medium | 2 |
| `7E2` | `219B` | Cooling fan mode | byte B, 0–6 | Medium | 2 |
| `7E2` | `13` | Enhanced DTCs | Mode 13 pairs | Low | community Prius lists |

Power flow on the overview screen uses ICE RPM, MG1/MG2 RPM and torque, and pack V×I when those replies exist.

## Lexus ES 300h (2019+ / 2021, XZ10, A25A-FXS)

Two public pictures overlap and **must be confirmed on the car**:

- **Older XV60 ES (2013–2018):** ClubLexus users ran Prius Gen 3 `2181` on `7E2` and added blocks 15–17. ~17 blocks near 14.4 V.
- **2019+ TNGA XZ10 NiMH:** Techstream reprints list **11** sense blocks, mixed ~16 V and ~32 V. Pelican still lists `2181` on `7E2` for 2012–2026, “tester needed”.
- **US 2021+ Li-ion:** cell voltages are more likely on battery ECU `747` Mode 22 (`182E` community / Pelican cells). Chemistry is market-dependent.
- **Addresses:** opendbc documents hybrid control at `7E2` or `7D2`. Gen IV Prius testers found Mode 21 silent on `7D2` and used Mode 22. Pelican lists both `7E2` Mode 21 and `7D2` Mode 22 for ES 300h.
- **CGW:** 2019+ Toyotas often gateway the OBD port. Requests usually pass; some addresses differ; polling is slower.

The app polls `7E2` Mode 21 first, then `7D2` / `747` Mode 22 fallbacks. A silent PID is `no response`, not a pass.

| Header | Request | Signal | Formula | Confidence | Sources |
| --- | --- | --- | --- | --- | --- |
| `7E2` | `2181` | Block voltages | same `*79.99/65535`; all words before the aux word; zero slots at the end after block 11 are ignored | Medium | 4, 6, 12 |
| `7E2` | `2187` | Pack temps | same as IS | Medium | 6 |
| `7E2` | `2101` | SOC | bits 168–175 `*20/51` | Medium | 6 |
| `7E2` | `2198` | Current / limits | same as IS | Medium | 2, 6 |
| `7E2` | `015B` | SOC | `A*100/255` | Medium | 6, 7 |
| `7E2` | `2161`/`2162` | MG1/MG2 RPM + temp | same as IS | Medium | 6 |
| `7E2` | `2167`/`2168` | MG torque | `(raw)/8 - 4096` Nm | Medium | 6 |
| `7E2` | `2170`/`2171` | Inverter temps | `A-40` | Medium | 6 |
| `7D2` | `221F5B` | SOC | `A*100/255` | Medium | 6 |
| `7D2` | `221F9A` | HV current | Pelican signed 16-bit; treat as community | Low | 6 |
| `7D2` | `2210A0` | MG1 RPM / torque | `INT16(A:B)-32768`; `(INT16(C:D)-32768)/8` | Low | 10 (Corolla sibling) |
| `7D2` | `2210A1` | MG2 RPM / torque | same; Pelican also lists `2210A1` motor torque `raw/8-4096` | Low | 6, 10 |
| `7D2` | `2210A4`/`2210A5` | Inverter temps | `A-40` | Medium | 6, 10 |
| `7D2` | `2210B2` or `221093` | Inverter coolant | `A-40` | Low | 8, 9, 10 |
| `7D2` | `227A76` | SOC | `A*20/51` | Low | 8, 9 |
| `747` | `227A76` | SOC | `A*20/51` | Low | 8 |
| `747` | `227A53` | Pack voltage / current | ScanGauge `C*4` V; current layout varies | Low | 8, 9 |
| `747` | `221819` | Block / stack averages | community `/12800` | Low | Corolla/Prius lists |
| `747` | `22182E` | Li-ion cells | `raw*5/65535` V | Low | 6 cells group |
| `747` | `221814` | Temps | Pelican mixed 16-bit / 8-bit; app uses `raw*255.9/65535-50` | Low | 6 |
| `747` | `22181D` | Pack current | community `(raw-32768)/100` | Low | Corolla lists |

### Extra engine readings (ES 300h, "All sensors" page)

Asked at `700`, answered from `708`, service `22`. The definitions in this table are adapted from the [OBDb signal set for the Lexus ES 300h](https://github.com/OBDb/Lexus-ES-300h) (read on 28 December 2026), licensed under [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/). This table and `Es300hEngineReads.kt` are shared under the same license. Changes: a selection, with other names and rounding.

OBDb has recorded an answer to each of them on a 2019 ES 300h. **Medium** for 2019, **Low** for later years. Unverified on the owner's cars. `A` is the first byte after the request's echo.

| Request | Signal | Formula |
| --- | --- | --- |
| `221074` | Engine oil pressure | `(256A+B)*10/128` kPa |
| `221043` | Electric coolant pump, asked for and actual | `A*25`, `B*25` r/min |
| `222829` | Electric thermostat effort | `A` % |
| `221046` | Radiator fan effort | `A/2` % |
| `221F6D` | High fuel pressure asked for and actual, low fuel pressure | `(256B+C)*10`, `(256D+E)*10`, `(256I+J)*10` kPa |
| `2210A7` | Misfires, cylinders 1 to 4 | `A`, `B`, `C`, `D` |
| `22105C` | Learned knock correction | `(256A+B)/32 - 1024` |
| `22102A` | Learned fuel correction, idle to high load | `A*100/255 - 50` % and so on to `E` |
| `22106C` | Distance since the 12 V battery was disconnected | `256A+B` km, stops at 65535 |

OBDb also records what did not answer on that car: `221F5B`, `2210A1`, and `2210B2` at `7D2`, and `22182E` at `747`, which the app sends as fallbacks. `015B` and `019A` at `7E2` did answer. It has no record of `2181`.

### Test my car

The list in `HybridProbes.kt` holds every hybrid request the app already sends, plus 28 more from the same [OBDb signal set](https://github.com/OBDb/Lexus-ES-300h), [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/), shared under the same license. **Low**: OBDb marks all of the added ones as unconfirmed. The app does not decode them. "Test my car" records the raw bytes next to speed and engine speed, so that a formula can be checked before a value appears in the app. It sends the same questions to both hybrids, with the engine readings of the ES 300h table above, and every standard reading that the car lists.

### Temperature limits

The app calls a hybrid battery urgent from 50 °C and an inverter from 110 °C. Both are community figures, not Toyota limits for these cars:

- [PriusChat](https://priuschat.com/goto/post?id=2209160) quotes a government test of a first-generation Prius pack: normal up to about 50 °C, maximum about 55 °C.
- [PriusChat](https://www.priuschat.com/goto/post?id=682510) quotes the 2004 Prius repair manual, which logs a fault above 111 °C at the inverter.

The inverter temperatures are read on every screen, so the warning does not depend on what is open.

### Block-delta guidance

Dr. Prius-style **voltage diff** is `max(block) - min(block)`. Public owner notes treat ~0.1 V as typical for a healthy Prius-like pair-block pack and ~0.3 V as a watch line under load.

On a 2019+ ES NiMH pack the sense blocks are **not equal width**. A raw max−min of ~16 V is normal. The app therefore computes:

- **pair delta**: max−min among blocks within 25% of the median voltage
- **raw delta**: max−min of every parsed block

Health scoring and the overview “diff” lamp use pair delta when the pack looks mixed.

## What the app does not send

Writes and customizations that appear on some Torque lists (cooling-fan force, reverse-beep disable, DTC clear) are **blocked**. This project stays read-only.
