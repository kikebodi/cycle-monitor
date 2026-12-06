# CycleMonitor manual test plan

Run on a real phone or emulator with a fresh install (Settings → Apps → CycleMonitor → Storage → Clear storage).
Dates are written relative to the day you run the test: **T** is today, **T−10** is ten days ago.
Expected values assume the default rules: 5 days of menstruation, ovulation 14 days before the next period,
fertile window = 5 days before ovulation plus ovulation day, cycles between 15 and 45 days counted as measured.

Mark each case ✅ / ❌ and note the device, Android version and app version.

---

## 1. Patients

| # | Steps | Expected |
|---|---|---|
| 1.1 | Open the app with no data. | "No patients yet" with a grey cycle ring and a **New patient** button. No search field. |
| 1.2 | Tap **New patient**, leave the name empty. | **Add** is disabled. |
| 1.3 | Type `  Ana García  ` (with spaces) and tap **Add**. | The patient screen opens for "Ana García" (spaces trimmed), with an empty ring and "Record the first day of her last period…". |
| 1.4 | Go back. | Ana's card says "No period recorded yet · Tap to record the first day". |
| 1.5 | Add `María José`, `Lucía`, `bea`. | Cards are sorted alphabetically ignoring case and accents: Ana, bea, Lucía, María José. |
| 1.6 | Search `maria`, then `JOSE`, then `xyz`. | `maria` and `JOSE` show María José only. `xyz` shows "No patient matches “xyz”". Clear (×) restores the list. |
| 1.7 | Open Ana → ⋮ → **Rename** → `Ana G.` → Save. | The title changes immediately, and on the dashboard too. |
| 1.8 | Open bea → ⋮ → **Delete patient** → Cancel. | Nothing changes. |
| 1.9 | Repeat, confirm **Delete**. | Returns to the dashboard and bea is gone. |

## 2. Recording periods and cycle length

| # | Steps | Expected |
|---|---|---|
| 2.1 | Open Ana → **Record period start**. | The date picker opens on today. Days after today are greyed out and cannot be picked. |
| 2.2 | Pick **T−3**, Save. | Day **4** of **28**, Menstruation. Subtitle "28 days · Standard estimate". Next period = T+25. Ovulation = T+10. Fertile window T+5 – T+10. History shows one date labelled "Current cycle". |
| 2.3 | Record **T−3** again. | Snackbar "That date is already recorded." Nothing added. |
| 2.4 | Record **T−33** (an older date). | Cycle length 30 days, "Measured". Still day 4. History, newest first: T−3 "Current cycle", T−33 "30 days". |
| 2.5 | Record **T−59**. | Intervals 26 and 30 → **28 days**, "Average of 2 cycles". |
| 2.6 | Record **T−10**. | Rejected: "Too close to another recorded period." (less than 15 days from T−3). |
| 2.7 | Dashboard → Ana's card. | It matches the patient screen: same day, phase, next period, ovulation and fertile window. |

## 3. Correcting and deleting dates

| # | Steps | Expected |
|---|---|---|
| 3.1 | Ana → tap the **T−33** row → pick **T−31** → Save. | Lengths become 28 (T−31→T−3) and 28 (T−59→T−31): "28 days · Average of 2 cycles". |
| 3.2 | Tap **T−31** → pick **T−3** (already used) → Save. | "That date is already recorded." Unchanged. |
| 3.3 | Tap **T−31** → Save without changing it. | Accepted silently, nothing changes. |
| 3.4 | Tap the bin on **T−59**. | Row removed, snackbar "Date removed · Undo". Length now from one interval ("Measured"). |
| 3.5 | Tap **Undo** within a few seconds. | T−59 comes back and the average is restored. |
| 3.6 | Delete all dates one by one. | The ring returns to its empty state. The dashboard card says "No period recorded yet". |

## 4. Projection (no recent record)

| # | Steps | Expected |
|---|---|---|
| 4.1 | New patient `Proj`, record **T−148** only. | No "late" anywhere. 148 = 5 × 28 + 8, so day **9** of 28, Fertile window. Italic note "Projected from the last recorded period, <date of T−148>". History label "Last recorded". |
| 4.2 | Prediction confidence for 4.1. | **5/100**, "Low · One date recorded · projected 5 cycles ahead". |
| 4.3 | Record **T−3** for Proj. | The 145-day gap is **not** used as a cycle length: still "28 days · Standard estimate", day 4, no projected note. The T−148 history row says "145 days · not counted (cycles missing)". |
| 4.4 | Record **T−31** for Proj. | Now one real 28-day interval: "28 days · Measured". The 117-day gap is still not counted. |

## 5. Indicators

| # | Steps | Expected |
|---|---|---|
| 5.1 | Patient with one date at **T** (day 1). | Libido index **30/100** "Low". Confidence **40/100** "Moderate · One date recorded". |
| 5.2 | Same patient, change the date to **T−12** (day 13 of 28). | Libido **95/100** "High" (peak the day before ovulation). |
| 5.3 | Change it to **T−13** (day 14, ovulation). | Libido **92/100**. Phase "Est. ovulation". |
| 5.4 | Three dates 28 days apart (**T−56, T−28, T**). | Confidence **65/100** "· 2 recorded cycles". |
| 5.5 | Dates **T−61, T−31, T−5** (intervals 30, 26). | "28 days · Average of 2 cycles". Confidence lower than 5.4, with "varies ±2 days". |

## 6. Phases on different cycle lengths

| # | Steps | Expected |
|---|---|---|
| 6.1 | Dates **T−70, T−35** (35-day cycle), so today is day 36 → projected day 1. Then also check the ring. | Ring has 35 segments. Ovulation segment (dark green) at day 21, not day 14. |
| 6.2 | Dates **T−42, T−21** (21-day cycle). | Day 1 of a projected cycle. Ovulation day 7. The fertile window starts on day 2 and overlaps menstruation; on days 2–5 a second "Fertile window" chip appears next to "Menstruation". |

## 7. Dates and time

| # | Steps | Expected |
|---|---|---|
| 7.1 | Change the phone time zone (e.g. Madrid → New York → Tokyo) and reopen the app. | Recorded dates in the history never change. Day of cycle only changes if the local date changed. |
| 7.2 | Set the phone date to 23:58, open a patient, wait past midnight with the app open. | Within a minute after midnight the day of cycle increases by one, without leaving the screen. |
| 7.3 | Leave the app in the background overnight (or change the date manually), then return. | Figures are updated for the new day. |
| 7.4 | Switch the phone language to Spanish. | Dates use Spanish month names and order (e.g. "11 dic"). App text stays in English. |
| 7.5 | Record a period on 29 Feb (leap year emulator date) and 28 Mar. | Interval 28 days. |

## 8. Persistence, privacy and offline

| # | Steps | Expected |
|---|---|---|
| 8.1 | Force-stop the app (Settings → Force stop) and reopen. | All patients and dates are still there. |
| 8.2 | Reboot the phone and reopen. | Same as 8.1. |
| 8.3 | Turn on airplane mode, use every feature. | Everything works. |
| 8.4 | Settings → Apps → CycleMonitor → Permissions. | No permissions listed (no internet access). |
| 8.5 | Try to take a screenshot inside the app. | Blocked ("Can't take screenshot" or a black image). The recent-apps view shows a blank card. |
| 8.6 | Settings → System → Backup. | CycleMonitor is not included. |
| 8.7 | Rotate the phone with a dialog open (date picker, rename) and with the patient screen open. | The dialog and screen stay open; nothing is lost. |
| 8.8 | Developer options → "Don't keep activities" ON, open a patient, go home, come back. | Returns to the same patient. |

## 9. Look and feel

| # | Steps | Expected |
|---|---|---|
| 9.1 | Light and dark mode. | Both readable. Phase colours match: coral, lavender, soft green, strong green, amber. |
| 9.2 | Very long name (60 characters). | The card shows one line with "…". The patient screen wraps it. |
| 9.3 | Large font size (Settings → Display → Font size max). | No text is cut off on cards. Figures may wrap but stay readable. |
| 9.4 | TalkBack on, swipe through a card. | Reads name, day, phase and dates. Buttons have labels (Back, More options, Delete date). |
| 9.5 | 30+ patients. | Smooth scrolling. Search still instant. |
