# Bluetooth "low latency" audio: measured latency, support on Galaxy S25 Edge / Galaxy Buds3 Pro / Mark Levinson No. 5909 / speakers, and what a musician can tolerate

Research date: 2026-12-03. Evidence labels used throughout:
- **[MEASURED]** = independent measurement by a reviewer/lab/academic paper.
- **[CLAIM]** = manufacturer or standards-body marketing/spec figure, not independently verified here.
- **[ANECDOTE]** = single user report or site with no documented method.
- **[SNIPPET]** = number was read from a search-engine summary of the cited page; the page itself could not be fetched in full (RTINGS hides numeric values behind a sign-in when fetched directly; ST wiki returned HTTP 503; Head-Fi returned a verification page). Treat as "probably right, re-check before quoting".

Headline for the report writer: **no Bluetooth path available on this exact device set was found with a measured latency below ~70 ms; the musician-monitoring literature puts "good" for electric bass on in-ears at ~4.5 ms and "fair/usable" at ~25 ms. The only path on these devices that meets that is the Mark Levinson No. 5909's analog cable (≈0.2 ms).**

---

## 1. Measured latency per codec / technology

### Takeaway
Across independent tests, classic Bluetooth A2DP codecs (SBC, AAC, aptX, aptX HD, LDAC) land at roughly 160–370 ms end-to-end on Android phones, and the codec matters much less than the phone + headphone buffering. Only purpose-built low-latency modes (aptX Low Latency, aptX Adaptive low-latency / Snapdragon Sound gaming, vendor "game modes", LE Audio gaming profile with a dedicated transmitter) get into the 30–90 ms range in measurements, and nothing measured gets under ~30 ms.

### Cited Findings

**Classic codecs (SBC / AAC / aptX / aptX HD / LDAC)**
- [MEASURED] SoundGuys, 4 Android phones (Huawei Mate 20 Pro, Galaxy S10, OnePlus 6T, Pixel 3 XL), Google WALT app + Teensy LC + a multi-codec Bluetooth receiver, 100 runs per phone per codec (2,800 data points). Averages across phones: **SBC 308 ms, aptX 316 ms, LDAC 324 ms, AAC 369 ms**. Run-to-run variance: SBC 41.9 ms, aptX 25.7 ms, AAC ~45 ms. Per phone: Pixel 3 XL / OnePlus 6T averaged 244 / 250 ms; Huawei Mate 20 Pro averaged 484 ms; Galaxy S10 showed ~90 ms variation on AAC. Article dated/updated March 2021; aptX HD and aptX LL numbers not reported; aptX Adaptive "Qualcomm claims ~80 ms; untested by the publisher". — [SoundGuys](https://www.soundguys.com/android-bluetooth-latency-22732/)
- [MEASURED][SNIPPET] RTINGS, one headphone (Plantronics BackBeat Pro 2) across connections: **wired 7 ms, SBC 173 ms, aptX 166 ms, aptX Low Latency 34 ms**; RTINGS states regular aptX "does somewhat improve the latency, but not as significantly as aptX-LL", and (at the time of that article) that it had not found a reliable way to measure AAC and LDAC. — [RTINGS latency article](https://www.rtings.com/headphones/learn/latency); [RTINGS codec article](https://www.rtings.com/headphones/learn/sbc-aptx-which-bluetooth-codec-is-the-best)
- [MEASURED][SNIPPET] RTINGS, Mark Levinson No. 5909 (current test bench): **SBC 372 ms, aptX 365 ms, aptX Adaptive (High Quality) 258 ms, USB 37.9 ms, analog ≈0.2 ms**; the aptX Adaptive (Low Latency) value was not retrievable. RTINGS text (fetched directly): "Latency is predictably quite high with SBC and aptX, but is a little lower via LDAC… aptX Adaptive (Low Latency)… yields by far the lowest latency performance." — [RTINGS 5909 vs WH-1000XM6 comparison](https://www.rtings.com/headphones/tools/compare/mark-levinson-n-5909-sony-wh-1000xm6/31804/63313)
- [MEASURED] ComputerBase (German), picture-vs-sound delay method (setup not described in detail), standard mode results for many earbuds cluster at **160–180 ms** (Galaxy Buds3 Pro on Android SBC or iOS AAC; Sennheiser Momentum TW4 standard; Huawei FreeBuds Pro 3 on LDAC or AAC; Nothing Ear 160 ms). — [ComputerBase](https://www.computerbase.de/2024-07/samsung-galaxy-buds-3-pro-test/)
- [ANECDOTE] Community Linux test (browser-based tool, low rigor): SBC 275 ms, LDAC 271 ms, AAC (320k CBR) 351 ms; "low-latency" encoder settings SBC 151 ms, AAC 217 ms. — [GitHub gist](https://gist.github.com/mrintrepide/700f7065aba9974ee23aa6e3fe3688c1)

**aptX Low Latency / aptX Adaptive / aptX Lossless / Snapdragon Sound**
- [MEASURED][SNIPPET] aptX Low Latency: 34 ms on RTINGS' reference headphone (above). SoundGuys describes aptX LL as obsolete. — [RTINGS](https://www.rtings.com/headphones/learn/latency); [SoundGuys](https://www.soundguys.com/android-bluetooth-latency-22732/)
- [CLAIM] aptX Adaptive: Qualcomm lists "low system latency ~80 ms". SoundGuys' explainer gives 50–80 ms (not a measurement). — [aptx.com](https://www.aptx.com/aptx-adaptive); [SoundGuys aptX Adaptive explainer](https://www.soundguys.com/aptx-adaptive-explained-18768)
- [MEASURED] Snapdragon Sound low-latency mode: Sennheiser Momentum True Wireless 4 **30 ms** in low-latency mode vs 160–180 ms standard (ComputerBase table). — [ComputerBase](https://www.computerbase.de/2024-07/samsung-galaxy-buds-3-pro-test/)
- [MEASURED][SNIPPET] aptX Adaptive in "High Quality" mode is not low latency: 258 ms on the No. 5909 (RTINGS, above).
- [ANECDOTE][SNIPPET] Head-Fi user: aptX Adaptive to a Mark Levinson 5909 "always has a latency of ~115 ms" whether or not gaming mode is set on the transmitter. — [Head-Fi aptX Adaptive transmitters thread](https://www.head-fi.org/threads/aptx-adaptive-aptx-lossless-usb-transmitters.961856/page-109)
- [CLAIM] Qualcomm S3 Gen 2 Sound platform (2023): "less than 20 ms" for dongle-based gaming audio, lower still when only game audio is carried. Vendor claim repeated by press. — [GSMArena](https://m.gsmarena.com/qualcomm_expands_s3_gen_2_sound_platform_with_ultralow_20_ms_latency-news-58941.php); [9to5Google](https://9to5google.com/2023/06/22/qualcomm-snapdragon-sound-bluetooth-latency-20ms/)
- aptX Lossless: Qualcomm describes it as part of Snapdragon Sound; no latency number found in any source. — [aptx.com](https://www.aptx.com/aptx-adaptive)

**LHDC / LLAC (LHDC LL)**
- [CLAIM] LHDC LL / LLAC ≈ 30 ms; standard LHDC ≈ 200 ms (German explainer, not a lab measurement; it calls 30 ms "still noticeable"). — [hifi.de](https://hifi.de/ratgeber/lhdc-und-llac-die-bluetooth-codecs-einfach-erklaert-201190)
- [MEASURED] Huawei FreeBuds Pro 3 (an LHDC-family ecosystem product): 80–100 ms in gaming mode, 160–180 ms on LDAC/AAC (ComputerBase table; the codec used in gaming mode is not stated). — [ComputerBase](https://www.computerbase.de/2024-07/samsung-galaxy-buds-3-pro-test/)

**Samsung Scalable Codec / Samsung Seamless Codec (SSC, SSC-UHQ) and Game Mode**
- [MEASURED] Galaxy Buds3 Pro on a Galaxy phone with SSC + Game Mode: **70–90 ms**; Galaxy Buds2 Pro same condition: 60–90 ms; both 160–180 ms on SBC (Android) / AAC (iOS). — [ComputerBase](https://www.computerbase.de/2024-07/samsung-galaxy-buds-3-pro-test/)
- [MEASURED, method undocumented] Nasi Lemak Tech, Galaxy Z Fold6 + Buds3 Pro: ~260 ms (UHQ off, gaming mode off), ~280 ms (gaming mode on), **~480 ms with UHQ (24-bit/96 kHz) on**. Conflicts with ComputerBase on Game Mode; agrees that UHQ adds latency. — [Nasi Lemak Tech](https://nasilemaktech.com/review-samsung-galaxy-buds3-pro/)
- SSC details: SSC HiFi 24-bit/48 kHz, variable bitrate up to 2,304 kbit/s, needs a Samsung phone on One UI 4.0+; SSC-UHQ 24-bit/96 kHz needs One UI 6.1.1+ on listed Galaxy models. — [ComputerBase](https://www.computerbase.de/2024-07/samsung-galaxy-buds-3-pro-test/)

**LE Audio LC3 (unicast), LC3plus, Auracast**
- [MEASURED] RTINGS, Sony WH-1000XM6 (firmware 3.1.5) using LE Audio's gaming profile (GMAP) with a dedicated LE Audio USB transmitter (FlooGoo FMA120, fw 1.1.7.3): **41.05 ms**, which RTINGS says "competes with gaming headsets using a 2.4 GHz wireless connection". This is a dongle, not a phone. — [RTINGS comparison page (XM6 text)](https://www.rtings.com/headphones/tools/compare/mark-levinson-n-5909-sony-wh-1000xm6/31804/63313)
- [MEASURED] ComputerBase, Sony Inzone Buds: **160–180 ms on Android via LE Audio** vs 40–50 ms via their USB-C 2.4 GHz dongle. I.e. LE Audio from a phone was no faster than classic SBC in this test. — [ComputerBase](https://www.computerbase.de/2024-07/samsung-galaxy-buds-3-pro-test/)
- [CLAIM][SNIPPET] Fraunhofer LC3plus product sheet chart: ~28 ms end-to-end for standard LC3 (10 ms frames) over LE Audio; LC3plus with very short frames ~6 ms. Fraunhofer's implementation sheet gives LC3plus total codec delay 12.5 / 7.5 / 5 ms for 10 / 5 / 2.5 ms frames. — [Fraunhofer LC3plus product sheet](https://www.iis.fraunhofer.de/content/dam/iis/en/doc/ame/product-sheets/lc3plus/Fraunhofer%20IIS%20LC3plus%20Product%20Sheet.pdf); [Fraunhofer LC3plus implementation sheet](https://www.iis.fraunhofer.de/content/dam/iis/en/doc/ame/Whitepaper/lc3/LC3plus_Implementation_Productsheet.pdf)
- [MEASURED on dev kit][SNIPPET] STMicroelectronics STM32WBA LE Audio measurements: ~23 ms for a bidirectional call (24 kHz, 10 ms frame), ~18.6 ms for a 7.5 ms-frame example, and **~86–88 ms for a stereo broadcast (Auracast-type public broadcast profile) at 48 kHz**. — [ST wiki LC3 codec page](https://wiki.st.com/stm32mcu/wiki/Connectivity:Bluetooth_LE_Audio_-_STM32WBA_LC3_Codec); [ST wiki LE Audio FAQ](https://wiki.st.com/stm32mcu/wiki/Connectivity%3ABluetooth%20LE%20Audio%20-%20FAQ)
- No reviewer latency number exists for the Galaxy Buds3 Pro in LE Audio mode: RTINGS says the buds support "LE Audio (which we don't currently measure)". — [RTINGS XM5 vs Buds3 Pro comparison (Buds3 Pro text)](https://www.rtings.com/headphones/tools/compare/sony-wf-1000xm5-truly-wireless-samsung-galaxy-buds3-pro-truly-wireless/38974/64306)

**Other "gaming mode" implementations (all ComputerBase, same method)**
- [MEASURED] Nothing Ear / Ear (a): 160 ms standard → 50 ms low-latency mode. Razer Hammerhead TWS Pro: 60–70 ms gaming mode. EarFun Free 2: 70 ms; EarFun Free Pro 2: 90 ms. — [ComputerBase](https://www.computerbase.de/2024-07/samsung-galaxy-buds-3-pro-test/)

### Inferences
- Ranking by *measured* latency (best to worst): analog cable (~0.2–7 ms) < USB audio (~38 ms on the 5909) ≈ best Bluetooth low-latency modes (30–50 ms: aptX LL, Snapdragon Sound gaming, LE Audio GMAP via dongle, Nothing low-lag mode) < vendor game modes on phones (60–100 ms) < classic A2DP (160–370 ms) < hi-res modes such as SSC-UHQ (~480 ms in one test).
- Marketing figures (aptX Adaptive "~80 ms", S3 Gen 2 "<20 ms", LC3 "~28 ms", LLAC "30 ms") are consistently lower than what independent phone-based tests show; the gap is the phone's audio stack and the headset's jitter buffer, not the codec's algorithmic delay.
- In the RTINGS 5909 snippet the USB and aptX rows can only belong to the 5909 (the Sony XM6 in the same comparison has neither USB audio nor aptX), which supports the attribution of 372 / 365 / 258 ms to the 5909.

### Gaps
- No independent latency measurement found for: aptX HD specifically, aptX Lossless, LC3plus in a shipping phone+headset, LHDC/LLAC as a codec in isolation, Samsung SSC without Game Mode on a current phone, or Auracast on consumer phones/earbuds.
- RTINGS numeric values for the Galaxy Buds3 Pro (SBC latency etc.) are locked behind sign-in when fetched; only the qualitative text was retrievable.
- The RTINGS aptX Adaptive (Low Latency) number for the No. 5909 was not retrievable.
- Several low-quality "latency test" sites quote 50–70 ms for Buds3 Pro game mode with no method ([onlineaudiotest.com](https://onlineaudiotest.com/devices/samsung-galaxy-buds-3-pro/), [soundlatencytest.com](https://soundlatencytest.com/blog/samsung-galaxy-buds-latency/)); these were not treated as evidence.

---

## 2. Galaxy Buds3 Pro: codecs, LE Audio, Game Mode, measured latency

### Takeaway
The Buds3 Pro support SBC, AAC, Samsung Seamless Codec (Samsung phones only) and LE Audio/Auracast; the best independently measured figure is 70–90 ms (Galaxy phone, SSC + Game Mode), versus 160–180 ms on SBC/AAC, and one reviewer measured no benefit from Game Mode at all (~260–280 ms). No one has published a measured LE Audio latency for these buds.

### Cited Findings
- Bluetooth 5.4; codecs AAC, SBC, LE Audio; Samsung Seamless Codec is exclusive to the Samsung ecosystem (up to 24-bit). No true multi-device pairing (auto-switch between devices on the same Samsung account only). — [RTINGS (Buds3 Pro text)](https://www.rtings.com/headphones/tools/compare/sony-wf-1000xm5-truly-wireless-samsung-galaxy-buds3-pro-truly-wireless/38974/64306)
- RTINGS verdict: "their latency is elevated, so you may experience A/V sync issues. That said, you can use the Game Mode in the app with compatible devices"; "Over SBC, their latency is high enough to notice a mismatch between your video and audio". — [RTINGS Buds3 Pro review](https://www.rtings.com/headphones/reviews/samsung/galaxy-buds3-pro)
- Game Mode location and limits: "There's also a 'Game mode,' only accessible in the Android mobile app"; it sits under the app's **Labs** section ("the Labs feature, which hosts the 'Gaming mode' in the mobile version of the app"; absent in the Windows app). — [RTINGS (Buds3 Pro text)](https://www.rtings.com/headphones/tools/compare/sony-wf-1000xm5-truly-wireless-samsung-galaxy-buds3-pro-truly-wireless/38974/64306)
- Game Mode is offered in Galaxy Wearable only with Samsung smartphones and reduces delay only when the phone is close to the wearer. — [ComputerBase](https://www.computerbase.de/2024-07/samsung-galaxy-buds-3-pro-test/)
- [MEASURED] 160–180 ms (Android SBC / iOS AAC); **70–90 ms** (Galaxy phone, SSC + Game Mode). — [ComputerBase](https://www.computerbase.de/2024-07/samsung-galaxy-buds-3-pro-test/)
- [MEASURED, method undocumented] ~260 ms (game mode off), ~280 ms (game mode on), ~480 ms (UHQ on), on a Galaxy Z Fold6 at launch firmware; reviewer expected a firmware fix. — [Nasi Lemak Tech](https://nasilemaktech.com/review-samsung-galaxy-buds3-pro/)
- LE Audio: ComputerBase could enable LE Audio with a Pixel 8 Pro but could not confirm LC3 was actually in use; Samsung did not mention LE Audio at launch. RTINGS lists LE Audio and Auracast support but does not measure LE Audio latency and has no equipment to test Auracast. — [ComputerBase](https://www.computerbase.de/2024-07/samsung-galaxy-buds-3-pro-test/); [RTINGS (Buds3 Pro text)](https://www.rtings.com/headphones/tools/compare/sony-wf-1000xm5-truly-wireless-samsung-galaxy-buds3-pro-truly-wireless/38974/64306)
- [ANECDOTE] A Samsung community thread (S25 Ultra + Galaxy Buds 2/3 Pro) reports being unable to stream with LC3: after One UI 8 / Android 16 the phone defaults to SSC instead of LC3 with Galaxy Buds Pro. — [Samsung EU Community](https://eu.community.samsung.com/t5/galaxy-s25-series/unable-to-stream-audio-using-lc3-le-audio-codec-with-samsung/m-p/13298223)
- RTINGS notes some users resolve microphone issues by "disabling LE Audio or Smart Sound", i.e. a user-facing LE Audio toggle exists for these buds. — [RTINGS (Buds3 Pro text)](https://www.rtings.com/headphones/tools/compare/sony-wf-1000xm5-truly-wireless-samsung-galaxy-buds3-pro-truly-wireless/38974/64306)
- Successor context: Galaxy Buds4 Pro (Bluetooth 6.1 vs 5.4 on Buds3 Pro) exist; RTINGS calls them an incremental improvement with few performance differences. — [Samsung support](https://www.samsung.com/uk/support/mobile-devices/what-are-the-differences-between-the-galaxy-buds4-pro-buds4-and-galaxy-buds3-pro-buds3/); [RTINGS Buds3 Pro vs Buds4 Pro](https://www.rtings.com/headphones/tools/compare/samsung-galaxy-buds3-pro-vs-samsung-galaxy-buds4-pro/64306/133228)

### Inferences
- Realistic expectation for S25 Edge + Buds3 Pro: ~70–90 ms at best (Game Mode on, phone near the body, UHQ off), ~160–280 ms otherwise, ~480 ms with 96 kHz UHQ enabled. For instrument monitoring, UHQ should be off and Game Mode on, and even then the delay is 3–20x the musician thresholds in section 7.
- Because Samsung phones appear to prefer SSC over LC3 with Galaxy Buds (user report), "LE Audio" on this pairing may not even be the active transport for media unless explicitly toggled; there is no evidence that toggling it lowers latency.
- The two Game Mode measurements conflict (70–90 ms vs ~280 ms). Possible reasons: launch firmware, different phones, and Game Mode possibly engaging only for apps the phone classifies as games. The last point matters for an amp-sim app and is unverified.

### Gaps
- No measured LE Audio/LC3 latency for the Buds3 Pro on any phone.
- No test of Game Mode specifically on the S25 Edge (One UI 8/8.5), and no confirmation of whether Game Mode applies to non-game audio apps (e.g. an amp simulator or a DAW).
- Samsung's own support pages on Game Mode / audio lag returned HTTP 403 and could not be read ([Samsung US support](https://www.samsung.com/us/support/troubleshooting/TSG10007393/)).

---

## 3. Galaxy S25 / S25 Edge as a Bluetooth transmitter

### Takeaway
The S25 Edge is Bluetooth 5.4 and transmits SBC, AAC, aptX (classic only), LDAC and SSC, with Auracast support; it does **not** transmit aptX Adaptive, aptX Low Latency, aptX Lossless or LHDC, so none of Qualcomm's low-latency modes are available from this phone.

### Cited Findings
- Bluetooth v5.4 on the S25 Edge. — [Samsung Newsroom](https://news.samsung.com/global/meet-the-samsung-galaxy-s25-edge-an-engineering-marvel-of-new-slim-hardware-innovation)
- Notebookcheck's S25 Edge review spec list: "Bluetooth Audio Codecs: SBC, AAC, aptX, LDAC, SSC"; listed as a con ("few Bluetooth codecs"); Auracast listed among pros ("WiFi 7, UWB and Auracast"); audio connection is USB-C only (no 3.5 mm jack). — [Notebookcheck](https://www.notebookcheck.net/A-5-8-millimeter-thin-endurance-marvel-Samsung-Galaxy-S25-Edge-smartphone-review.1042425.0.html)
- What Hi-Fi? (7 Feb 2025) first reported, citing Samsung reps, that the S25 added aptX HD, aptX Adaptive, LHDC and LC3; it then published a correction: Samsung PR said that information was incorrect and "the S25 series supports the same Bluetooth codecs as previous models, including aptX and LDAC". — [What Hi-Fi?](https://www.whathifi.com/smartphones-tablets/smartphones/surprise-samsung-has-blessed-the-galaxy-s25-with-the-missing-audio-feature-ive-wanted-for-years)
- Android Central: no LHDC or aptX LL/Adaptive on the Galaxy S25; Galaxy Buds3 Pro work with the S25 including Auracast (broadcast and receive). — [Android Central S25 audio FAQ](https://www.androidcentral.com/phones/samsung-galaxy/samsung-galaxy-s25-audio-faq)
- [ANECDOTE] S25 Ultra owners report headphones negotiating only standard aptX. — [Samsung US Community](https://us.community.samsung.com/t5/Galaxy-S25/Does-the-S25-Ultra-support-aptX-Adaptive-or-aptX-HD/m-p/3157771)
- Software state: S25 Edge (SM-S937B) is on Android 16; One UI 8.5 stable was rolling out to S25 Edge users from 6 May 2026. One UI 8 redesigned the Auracast settings page. — [Samsung firmware record](https://doc.samsungmobile.com/SM-S937B/035470250918/eng.html); [Android Authority, One UI 8.5](https://www.androidauthority.com/samsung-galaxy-s25-one-ui-8-5-stable-rollout-3661337/); [Android Authority, One UI 8 Auracast](https://www.androidauthority.com/samsung-one-ui-8-auracast-redesign-3558454/)
- User-facing low-latency setting found: only the Buds' "Game mode" in the Galaxy Wearable/Buds app Labs section (see section 2). — [RTINGS (Buds3 Pro text)](https://www.rtings.com/headphones/tools/compare/sony-wf-1000xm5-truly-wireless-samsung-galaxy-buds3-pro-truly-wireless/38974/64306)

### Inferences
- Codec intersection, S25 Edge → Mark Levinson No. 5909 (LDAC, AAC, aptX Adaptive, SBC): LDAC, AAC, SBC, and probably classic aptX as the fallback of the headphone's aptX Adaptive decoder. **aptX Adaptive (Low Latency), the 5909's only low-latency wireless mode, cannot be negotiated from this phone.**
- Codec intersection, S25 Edge → Galaxy Buds3 Pro: SSC (default), AAC, SBC, plus LE Audio LC3 if enabled.
- S25 Edge has LE Audio hardware/software (Auracast is an LE Audio feature and is listed), but which codec it uses in practice with Galaxy Buds appears to default to SSC.

### Gaps
- No Samsung primary document listing the S25 Edge's codec set was retrieved (Samsung product pages list only "Bluetooth v5.4"); the codec list rests on Notebookcheck plus the What Hi-Fi correction.
- Not verified: Android developer-options settings (codec selection, "Disable Bluetooth LE Audio", LE Audio mode) and Game Booster behaviour on One UI 8.5, and whether any of them changes latency.
- Not verified: whether the S25 Edge supports LE Audio unicast to third-party LE Audio headsets (as opposed to Galaxy Buds and Auracast broadcast).

---

## 4. Mark Levinson No. 5909

### Takeaway
The No. 5909 is a poor Bluetooth monitor (≈260–370 ms on every codec the S25 Edge can send) but an excellent wired one: ≈0.2 ms over its USB-C-to-3.5 mm analog cable and ≈38 ms as a USB-C digital audio device.

### Cited Findings
- Bluetooth 5.1; codecs SBC, AAC, LDAC, aptX Adaptive; multi-device pairing supported. — [RTINGS 5909 review](https://www.rtings.com/headphones/reviews/mark-levinson/n-5909); [Sound & Vision](https://www.soundandvision.com/content/mark-levinson-no-5909-wireless-headphones-review)
- [MEASURED][SNIPPET] RTINGS latency: analog ≈0.2 ms; USB 37.9 ms; SBC 372 ms; aptX 365 ms; aptX Adaptive (High Quality) 258 ms; aptX Adaptive (Low Latency) value not retrieved. — [RTINGS comparison](https://www.rtings.com/headphones/tools/compare/mark-levinson-n-5909-sony-wh-1000xm6/31804/63313)
- RTINGS text: "Latency is quite low via the USB-C connection and even lower via the USB-C to analog connection. Unfortunately, when you connect it to a device via USB-C, you'll disable the Bluetooth connection." LDAC latency is "a little lower" than SBC/aptX; aptX Adaptive (Low Latency) "yields by far the lowest latency performance". — [RTINGS comparison (5909 text)](https://www.rtings.com/headphones/tools/compare/mark-levinson-n-5909-sony-wh-1000xm6/31804/63313)
- RTINGS verdict: "aren't suitable for serious wireless gaming as latency is too high when they're used wirelessly… their lower latency performance with aptX Adaptive (Low Latency) means they could be suitable for some mobile games"; "good for wired gaming… support both analog and USB-C connections", but the built-in mic does not work on either wired connection. — [RTINGS 5909 review](https://www.rtings.com/headphones/reviews/mark-levinson/n-5909)
- Cables in the box: 1.24 m USB-C to USB-C, 1.24 m USB-C to analog (3.5 mm), 4 m USB-C to analog. Volume/playback controls are disabled over USB-C. Audio can play over USB-C while charging. — [RTINGS comparison (5909 text)](https://www.rtings.com/headphones/tools/compare/mark-levinson-n-5909-sony-wh-1000xm6/31804/63313)
- The USB-C-to-3.5 mm cables are proprietary audio cables (the headphone has no 3.5 mm socket of its own). — [Sound & Vision](https://www.soundandvision.com/content/mark-levinson-no-5909-wireless-headphones-review)
- USB DAC mode: recognised by a computer as a USB DAC, 24-bit/96 kHz; the analog input route passes through an ADC inside the headphone. — [AV Watch (Japanese)](https://av.watch.impress.co.jp/docs/series/avt/1418529.html)
- Frequency response on USB-C equals Bluetooth (with ANC on); with ANC off it resembles the analog response. — [RTINGS comparison (5909 text)](https://www.rtings.com/headphones/tools/compare/mark-levinson-n-5909-sony-wh-1000xm6/31804/63313)
- [ANECDOTE][SNIPPET] Head-Fi: aptX Adaptive to the 5909 is ~115 ms regardless of the transmitter's gaming-mode setting; another user reports 200+ ms on Windows SBC and "around 60 ms" with a Sennheiser BTD 600 aptX Adaptive dongle. — [Head-Fi transmitters thread](https://www.head-fi.org/threads/aptx-adaptive-aptx-lossless-usb-transmitters.961856/page-109); [Head-Fi 5909 thread](https://www.head-fi.org/threads/mark-levinson-%E2%84%96-5909-headphone.961471/page-29)

### Inferences
- With the S25 Edge the 5909 will connect over LDAC (or AAC/aptX/SBC), i.e. the 260–370 ms class. That is unusable for live instrument monitoring.
- The analog cable is the only sub-10 ms route into the 5909, but the S25 Edge has no 3.5 mm output, so the analog signal must come from a USB-C DAC dongle, an audio interface headphone output, or an amp/modeller headphone jack. (Whether the 5909's 3.5 mm plug works with the phone's USB-C port through a passive adapter was not checked.)
- USB-C digital (≈38 ms) is "low" for video but, by the thresholds in section 7, already beyond "fair" for bass on in-ears (25.5 ms) before adding the phone's own input-to-output latency. Also, plugging the 5909 into the phone's single USB-C port competes with a USB audio interface for the instrument input (hub required).
- Because the analog input is digitised inside the headphone (AV Watch) yet measures ≈0.2 ms (RTINGS), the internal ADC/DSP path is evidently very short; alternatively RTINGS' figure reflects a passive path. Either way the measured figure is what matters.

### Gaps
- Harman's official manual/spec sheet for the No. 5909 was not retrieved; no manufacturer low-latency mode or latency spec was found.
- RTINGS' aptX Adaptive (Low Latency) and LDAC numeric values for the 5909 were not retrievable.
- Not verified whether the analog cable works with the headphone powered off (passive) and whether ANC/DSP stays active on analog.

---

## 5. Bluetooth speakers (LE Audio / aptX Adaptive / Auracast, typical latency)

### Takeaway
Mainstream portable Bluetooth speakers measure roughly 80–250 ms from Android phones (RTINGS), with JBL's Auracast-era models at ~195–250 ms; no evidence was found that Auracast lowers latency, and development-kit data suggests broadcast audio sits around 86–88 ms even in a controlled setup.

### Cited Findings
- RTINGS speaker method: film a phone screen and measure the gap in ms between a visual event and the "tick" from the speaker; RTINGS treats **<150 ms as good** for a speaker and notes that "some apps and devices compensate for Bluetooth latency differently". — [RTINGS speaker Bluetooth test](https://rtings.com/speaker/tests/connectivity/bluetooth)
- [MEASURED][SNIPPET] JBL Charge 6: 204 ms (iOS) / 195 ms (Android). JBL Boombox 4: 254 / 217 ms. JBL Flip 7: 215 / 198 ms. — [RTINGS Boombox 4 vs Charge 6](https://www.rtings.com/speaker/tools/compare/jbl-boombox-4-jbl-charge-6/112476/94880); [RTINGS Flip 7 vs Charge 6](https://www.rtings.com/speaker/tools/compare/jbl-flip-7-jbl-charge-6/93379/94880)
- RTINGS on Charge 6: "fairly high latency via Bluetooth"; "you can always use the wired USB mode to reduce latency further". Auracast on the Charge 6 is described as a way to link speakers; no Auracast latency is reported. — [RTINGS JBL Charge 6 review](https://rtings.com/speaker/reviews/jbl/charge-6)
- [MEASURED][SNIPPET] Sony ULT FIELD 1: 44 ms (iOS) / 117 ms (Android). Sony ULT FIELD 5: 27 ms (iOS) / 79 ms (Android). Bose SoundLink Max: 106 ms (iOS) / 84 ms (Android). — [RTINGS Flip 7 vs ULT FIELD 1](https://www.rtings.com/speaker/tools/compare/jbl-flip-7-sony-ult-field-1/93379/58780); [RTINGS SoundLink Max vs ULT FIELD 5](https://www.rtings.com/speaker/tools/compare/bose-soundlink-max-sony-ult-field-5/60118/97476)
- [MEASURED on dev kit][SNIPPET] LE Audio stereo public broadcast (the Auracast transport) at 48 kHz: ~86–88 ms total on ST's reference implementation, versus ~19–23 ms for its unicast examples. — [ST wiki](https://wiki.st.com/stm32mcu/wiki/Connectivity:Bluetooth_LE_Audio_-_STM32WBA_LC3_Codec)

### Inferences
- Auracast is a one-to-many broadcast: there is no acknowledgement/feedback channel per listener and all receivers must render in sync, so designs use more retransmission slots and a larger presentation delay. The only numbers found (ST: ~86–88 ms broadcast vs ~19–23 ms unicast) point to Auracast being **higher** latency than unicast LE Audio, i.e. it hurts rather than helps for instrument monitoring. It was designed for sharing/party-linking, not low delay.
- RTINGS speaker figures are measured with a video-style test and RTINGS itself warns about compensation; the very low iOS numbers (27–44 ms) may reflect platform delay compensation rather than true audio path delay. For a live instrument there is no video to shift, so real monitoring delay will be at least the uncompensated figure. Treat the Android column (79–217 ms) as the more relevant one for an S25 Edge.
- Speakers add their own DSP/limiter buffering on top of the radio link; a speaker heard from 2 m adds another ~6 ms of acoustic travel (speed of sound; the AES paper below quotes 4.5–6.75 ms for 4–6 ft).
- With an S25 Edge as source, a speaker can only use SBC / AAC / aptX-classic / LDAC (or LE Audio where both sides support it); speaker-side aptX Adaptive or aptX LL support is unusable from this phone.
- A speaker's wired AUX/USB input bypasses Bluetooth entirely and is the practical low-latency route (RTINGS says the same for the Charge 6's USB mode).

### Gaps
- No list was found of current speakers that support LE Audio **unicast** (as opposed to Auracast broadcast linking), nor any measured LE Audio latency for a speaker.
- No measured Auracast latency on any consumer speaker (JBL, Samsung, Sony) was found.
- No data found for Samsung-brand speakers (Sound Tower / Music Frame) latency.
- Wired-input latency of DSP speakers was not researched; some DSP speakers add delay even on AUX.

---

## 6. LE Audio LC3: theoretical vs shipping latency

### Takeaway
The LC3 codec itself costs 12.5 ms (10 ms frames) or 11.5 ms (7.5 ms frames); with transport and presentation delay a well-tuned unicast link can be ~19–30 ms on reference hardware. The best independent measurement of a shipping headset is 41 ms using a dedicated LE Audio gaming dongle, while a phone-to-earbud LE Audio test measured 160–180 ms.

### Cited Findings
- LC3 supports 10 ms and 7.5 ms frame intervals. — [Bluetooth SIG LC3 overview](https://bluetooth.com/blog/a-technical-overview-of-lc3)
- [SNIPPET] LC3 codec (algorithmic) delay: 12.5 ms with 10 ms frames, 11.5 ms with 7.5 ms frames. Total latency = buffering delay + algorithmic delay + transport latency + presentation delay; presentation delay is negotiated by the profiles within a supported range so that multiple receivers (left/right buds) stay in sync. — [ST wiki LE Audio FAQ](https://wiki.st.com/stm32mcu/wiki/Connectivity%3ABluetooth%20LE%20Audio%20-%20FAQ); [ST wiki LC3 codec page](https://wiki.st.com/stm32mcu/wiki/Connectivity:Bluetooth_LE_Audio_-_STM32WBA_LC3_Codec)
- [SNIPPET] Reference-hardware totals (ST): ~18.6 ms (7.5 ms-frame example), ~23 ms (bidirectional call, 24 kHz, 10 ms frames), ~86–88 ms (stereo broadcast, 48 kHz). — [ST wiki](https://wiki.st.com/stm32mcu/wiki/Connectivity:Bluetooth_LE_Audio_-_STM32WBA_LC3_Codec)
- [CLAIM][SNIPPET] Fraunhofer chart: ~28 ms end-to-end for LC3 at 10 ms frames over LE Audio; LC3plus lower (down to single-digit ms with its shortest frames). — [Fraunhofer LC3plus product sheet](https://www.iis.fraunhofer.de/content/dam/iis/en/doc/ame/product-sheets/lc3plus/Fraunhofer%20IIS%20LC3plus%20Product%20Sheet.pdf)
- Example of real negotiated parameters with a Pixel 7 source (developer log, 16 kHz LC3, 10 ms frames): transport latency 10 ms, presentation delay 5 ms, ISO interval 10 ms. — [Nordic DevZone](https://devzone.nordicsemi.com/f/nordic-q-a/129115/nrf5340-le-audio-audio-quality-randomly-good-or-degraded-depending-on-connection-with-google-pixel-7/571036)
- [MEASURED] Shipping product, best case: Sony WH-1000XM6 + FlooGoo FMA120 LE Audio transmitter in GMAP (gaming) mode: 41.05 ms. — [RTINGS](https://www.rtings.com/headphones/tools/compare/mark-levinson-n-5909-sony-wh-1000xm6/31804/63313)
- [MEASURED] Shipping product, phone source: Sony Inzone Buds over LE Audio from Android: 160–180 ms. — [ComputerBase](https://www.computerbase.de/2024-07/samsung-galaxy-buds-3-pro-test/)
- RTINGS on LC3 support in practice: "compatibility varies with devices"; they could not test LC3 with their usual Creative BT-W6 dongle and used a Samsung S25 Ultra for an LC3 call test. — [RTINGS](https://www.rtings.com/headphones/tools/compare/mark-levinson-n-5909-sony-wh-1000xm6/31804/63313)

### Inferences
- Even the theoretical floor for standard LC3 (≈12 ms codec + ≥10 ms transport + presentation delay ⇒ ~25–30 ms) is above the "good" thresholds for every instrument except keyboards in the AES study (section 7) and around the "fair" limit for bass on in-ears. Shipping phone implementations are 1.5–6x worse than that floor.
- The low-latency LE Audio configurations (GMAP/gaming) today need a dedicated transmitter dongle on the source side; with a phone as the source the media path uses large buffers. A dongle would also occupy the S25 Edge's only USB-C port.
- LC3plus could theoretically reach ~5–10 ms codec delay, but no evidence was found that the S25 Edge, Buds3 Pro or No. 5909 implement LC3plus.

### Gaps
- The Bluetooth SIG's own figures on presentation-delay ranges and "20–40 ms" style claims were not retrieved (SIG PDFs not fetched); the 20–40 ms claim in the brief is therefore **unverified** here.
- No measurement of LE Audio unicast latency from any Samsung phone on One UI 8/8.5.
- No independent measurement of LC3plus over Bluetooth in a consumer product.

---

## 7. Human factors: how much monitoring latency can a player tolerate?

### Takeaway
The best primary source (Lester & Boley, AES 2007, 19 musicians) puts the electric-bass thresholds on in-ear monitors at **4.5 ms for "Good" and 25.5 ms for "Fair"**, and electric guitar at 4.5 ms / 14.5 ms; so bass tolerates clearly more *perceptible delay* than guitar (25.5 vs 14.5 ms) but no more *artifact-free* latency. Other literature brackets the same region: ≤10 ms is safe, 20–30 ms is where timing and feel degrade, and by 50 ms almost everyone hears a delay.

### Cited Findings
- Lester & Boley (Purdue/Shure), "The Effects of Latency on Live Sound Monitoring", AES 123rd Convention, Oct 2007, paper 7198. Method: 19 practicing musicians; instruments vocal, saxophone, electric guitar, keyboard (piano patch), electric bass, drums; two monitoring types (floor wedges 4–6 ft from the ear, in-ear monitors); MUSHRA-style ratings; latencies from 0 ms (analog) and 1.4 ms ("0 ms digital") up to 70 ms; with and without metronome at 120 BPM. — [paper PDF](https://cdn.abicart.com/shop/ws42/76342/art85/220769785-35ade3-AES_Latency.pdf); [AES e-library record](https://aes2.org/publications/elibrary-page/?id=14256)
- Table 1 of that paper (latency in ms at the 85% confidence level):

  | Condition | Sax | Vocals | Guitar | Drums | Bass | Keys |
  |---|---|---|---|---|---|---|
  | IEM "Good" | 0 | 1 | 4.5 | 8 | 4.5 | 27 |
  | Wedge "Good" | 1.5 | 10 | 6.5 | 9 | 8 | 22 |
  | IEM "Fair" | 3 | 6.5 | 14.5 | 24.5 | 25.5 | 43 |
  | Wedge "Fair" | 10 | 26 | 16 | 25 | 30 | 40.5 |

  — [paper PDF](https://cdn.abicart.com/shop/ws42/76342/art85/220769785-35ade3-AES_Latency.pdf)
- Rating meaning in that paper: "Good" = some artifacts perceptible but not annoying (the Excellent/Good range covers comb-filter-type artifacts); "Fair" = delay and/or artifacts perceptible, and the musician would use such a product if someone else provided it but would not voluntarily buy it (the Fair-and-below range covers audible delay). — [paper PDF](https://cdn.abicart.com/shop/ws42/76342/art85/220769785-35ade3-AES_Latency.pdf)
- Paper's stated conclusions: acceptable latency "can range from 42 ms to possibly less than 1.4 ms"; sensitivity depends more on instrument than on the individual; more latency is acceptable on wedges than on in-ears (except drums/keys); ignoring the noisy saxophone data, ">6.5 ms for wedges and >1 ms for IEM would likely produce slight artifacts for some instruments" and ">16 ms for wedges and >6.5 ms for IEM would likely produce some audible delay for some instruments". Confidence ranking: keyboard and drums high; electric guitar and electric bass moderate; vocals low; saxophone not confident. — [paper PDF](https://cdn.abicart.com/shop/ws42/76342/art85/220769785-35ade3-AES_Latency.pdf)
- Same paper, single-subject example: one player's wedge thresholds were ~18 ms (Good) / ~28 ms (Fair) on electric bass versus ~30 / ~43 ms on keyboard. Wedge monitors at 4–6 ft already add ~4.5–6.75 ms of acoustic propagation delay. — [paper PDF](https://cdn.abicart.com/shop/ws42/76342/art85/220769785-35ade3-AES_Latency.pdf)
- [SNIPPET] Jack, Mehrabi, Stockman & McPherson (QMUL, 2018), percussive digital instrument: 10 ms latency acceptable with no jitter; **20 ms, or 10 ms ± 3 ms jitter, significantly degraded** the perceived quality of the instrument. — [QMUL repository PDF](https://qmro.qmul.ac.uk/xmlui/bitstream/handle/123456789/44614/Jack%20Action-sound%20Latency%202018%20Accepted.pdf?sequence=1)
- [SNIPPET] Just-noticeable-difference study (University of Regensburg, 2024, n=37, PEST procedure): mean JND for added audio latency was 49 ms from a 0 ms base, 27 ms from a 64 ms base, 77 ms from a 512 ms base (general users, not specifically musicians). — [JND Audio Latency PDF](https://epub.uni-regensburg.de/59003/1/JND_Audio_Latency.pdf)
- [SNIPPET] Ensemble / networked performance: the "ensemble performance threshold" in prior studies falls in the 20–40 ms range; hand-clapping experiments give 25–30 ms; a study with real musicians found synchronisation possible up to ~40 ms. — [Barbosa & Cordeiro 2011](https://repository.uwl.ac.uk/id/eprint/5266/1/Barbosa,%20Cordeiro%20-%202011%20-%20The%20Influence%20of%20Perceptual%20Attack%20Times%20in%20Networked%20Music%20Performance.pdf); [Tsioutas et al.](https://knowledge.lancashire.ac.uk/id/eprint/56398/1/56398%20Tsioutas%20et%20al.%20VOR.pdf)
- [CLAIM/industry guideline][SNIPPET] Shure: for stage monitors 5–10 ms is generally acceptable; in-ear monitor systems typically need 5 ms or less. — [Shure](https://www.shure.com/en-GB/insights/shure-whiteboard-digital-wireless-latency-explained)

### Inferences
- Practical bands for self-monitoring on headphones, synthesised from the above: **≤5 ms** = indistinguishable from an amp at arm's length (IEM "Good" for guitar/bass); **5–15 ms** = fine for most players (guitar "Fair" limit 14.5 ms; equivalent to standing 2–5 m from an amp); **15–25 ms** = audible softness/lag, still playable for bass (IEM "Fair" 25.5 ms) but past the limit for guitar; **~30–50 ms** = clearly perceptible delay, timing degrades (QMUL 20 ms result, ensemble thresholds 20–40 ms); **>50 ms** = disruptive slap-back for essentially everyone (general-user JND ~49 ms).
- Does bass tolerate more than guitar? Yes for perceived *delay* (25.5 vs 14.5 ms on IEM; 30 vs 16 ms on wedges), no for the strictest *artifact* threshold (4.5 ms each on IEM). The paper offers no mechanism for bass specifically; slower low-frequency attack is a plausible reason but is my inference, and the paper rates its bass/guitar numbers only "moderate confidence".
- The "Good" thresholds in the AES study are partly driven by comb filtering between direct sound (acoustic/bone-conducted) and the monitor feed. A solid-body electric bass on closed headphones has almost no direct sound, so the "Fair" (audible delay) threshold is the more relevant ceiling for this use case: ~25 ms for bass, ~15 ms for guitar. This is an inference, not a claim in the paper.
- Against those ceilings, every Bluetooth option on the user's devices fails by a wide margin: 70–90 ms (Buds3 Pro, best case), 160–370 ms (everything else). The 5909's USB-C digital path (≈38 ms) also exceeds the bass ceiling by itself. Only analog wired monitoring is inside it.
- Tempo arithmetic for context: at 120 BPM a sixteenth note lasts 125 ms, so 80 ms of delay is about two-thirds of a sixteenth note; at that point the monitored sound is closer to the next subdivision than to the pluck.
- Consistency (jitter) matters as well as the mean (QMUL: 10 ± 3 ms was as bad as 20 ms); Bluetooth links showed 25–90 ms run-to-run variation in the SoundGuys tests, which is a second strike against them.

### Gaps
- No study was found that tests bass guitar on **headphones with amp simulation** specifically, or that measures tolerance for practising alone versus playing with a backing track.
- The NMP and JND figures were taken from search summaries of the PDFs, not read in full; attribution of the 20–40 ms and 40 ms figures to the two linked papers should be double-checked before formal citation.
- No literature was retrieved on whether players adapt to a constant 50–100 ms delay with practice (organists and some keyboard players are known to cope with large delays; not sourced here).

---

## 8. Non-Bluetooth wireless alternatives (comparison only)

### Takeaway
Purpose-built 2.4 GHz instrument systems claim 2–12 ms, an order of magnitude below any Bluetooth mode, whereas 2.4 GHz *gaming* earbuds/headsets with USB-C dongles measure about 40–60 ms, i.e. no better than the best Bluetooth low-latency modes and still too slow for strict instrument monitoring.

### Cited Findings
- [CLAIM] Boss WL-series wireless (the technology used by the Waza-Air system; the Waza-Air ships with the same WL-T transmitter as the WL-20L): 2.3 ms latency. Boss's own Waza-Air page lists a 2.4 GHz digital link without a latency figure. — [B&H WL-20L listing](https://www.bhphotovideo.com/c/product/1418744-REG/boss_wl_20l_wireless_system.html); [zZounds blog](https://blog.zzounds.com/?p=38894); [Boss Waza-Air support page](https://www.boss.info/global/products/waza-air/support/)
- [CLAIM] Positive Grid Spark NEO (wireless guitar/bass headphones with built-in amp modelling, proprietary 2.4 GHz transmitter): 3.8 ms latency, 5 m line-of-sight range. Reviewers report no discernible latency (subjective). — [Positive Grid](https://www.positivegrid.com/pages/spark-neo); [Guitar.com review](https://guitar.com/reviews/amplifier/hands-on-positive-grid-spark-neo-review/); [SlashGear review](https://www.slashgear.com/1793975/positive-grid-spark-neo-review-must-have-guitarists-unexpectedly-good-sound/)
- [CLAIM, forum-quoted spec] Budget 2.4 GHz guitar wireless: Xvive U2 5 ms, Lekato MS-1 12 ms. — [BassBuzz forum](https://forum.bassbuzz.com/t/spark-neo-wireless-guitar-bass-headphones/70701)
- [MEASURED] 2.4 GHz gaming earbuds via USB-C dongle: Sony Inzone Buds 40–50 ms; Epos GTW 270 Hybrid 60 ms. — [ComputerBase](https://www.computerbase.de/2024-07/samsung-galaxy-buds-3-pro-test/)
- [MEASURED] RTINGS equates 41 ms (LE Audio GMAP) with what 2.4 GHz gaming headsets such as the SteelSeries Arctis Nova Pro Omni achieve. — [RTINGS](https://www.rtings.com/headphones/tools/compare/mark-levinson-n-5909-sony-wh-1000xm6/31804/63313)
- Wired baselines for reference: analog headphone connection 0.2–7 ms in RTINGS tests (0.2 ms No. 5909; 0.4–1.04 ms Sony WH-1000XM6; 7 ms older test of a Plantronics headset). — [RTINGS comparison](https://www.rtings.com/headphones/tools/compare/mark-levinson-n-5909-sony-wh-1000xm6/31804/63313); [RTINGS latency article](https://www.rtings.com/headphones/learn/latency)

### Inferences
- "2.4 GHz" is not automatically low latency: gaming dongles (40–60 ms measured) are tuned for robustness and voice chat, while instrument systems (2–12 ms claimed) use uncompressed or very lightly coded audio with tiny buffers. Only the instrument-class systems fit inside the 5–25 ms musician budget.
- Products that put the amp modelling **inside the headphones** (Waza-Air, Spark NEO) avoid the phone audio path entirely; the phone is only a remote control over Bluetooth. That architecture is why they can quote 2–4 ms end to end, and it is the realistic "wireless" answer to the user's goal.
- If the phone must do the amp simulation, the Bluetooth figures above are added on top of the phone's own input-to-output (round-trip) latency through its USB audio path, which was outside this note's scope.
- The manufacturer figures for instrument wireless are all claims; none was independently measured in the sources found, though subjective reviews are consistent with them.

### Gaps
- No independent measurement of Boss Waza-Air, Boss Katana:Go, or Spark NEO latency was found; no latency spec at all was found for the Katana:Go.
- No RTINGS numeric latency for specific 2.4 GHz gaming earbuds was retrieved (values locked); the 40–60 ms range rests on ComputerBase plus RTINGS' qualitative comparison.
- Android (S25 Edge) round-trip audio latency with a USB interface and an amp-sim app was not researched here.
