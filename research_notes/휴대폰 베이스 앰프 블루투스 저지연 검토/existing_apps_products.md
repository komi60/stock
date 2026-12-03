# Existing apps and products: phone-as-amp for guitar/bass, and live monitoring over Bluetooth (prior-art note, as of 2026-12-03)

Reading notes for the report writer:
- "Vendor claim" = taken from the maker's page/spec; "user report" = forum/review anecdote; "measured (user)" = a hobbyist measurement, not a lab.
- "(snippet)" = the fact came from a search-result summary of that URL; the page itself could not be fetched (403/blocked) or was not opened. Treat as lower confidence than fetched pages.
- Reddit could not be searched or fetched with the tools available in this session (domain blocked), so r/Bass and r/Guitar are NOT covered. Korean shopping sites (Danawa, kr.fender.com) returned 403 and the search tool is US-only, so no KRW prices were obtained.

## 1. Do apps already exist that do "instrument → phone → headphones/speaker"? What do they require, and what do they say about Bluetooth?

### Takeaway
Yes — the category is mature on iOS and exists on Android (Deplike, Tonebridge, Fender Studio, BandLab, small indie apps), but every documented Android path assumes a wired USB audio interface in and a wired headphone/speaker out. No app found documents or markets Bluetooth output as a supported monitoring path; where Bluetooth is mentioned at all it is as a warning.

### Cited Findings

App-by-app (Android status first):

| App | Android? | Price model | Required input hardware | Latency statement | Bass | Bluetooth statement |
|---|---|---|---|---|---|---|
| Deplike ("iRig Guitar Amp & FX" on Play, package com.deplike.andrig) | Yes | Freemium: subscription or lifetime unlock | USB audio interface / guitar link via OTG | Vendor: ~10 ms round trip with USB interface | Bass amps listed (snippet) | None found from vendor; third-party guide says avoid BT |
| Tonebridge (Ultimate Guitar) | Yes | Free (price model not verified here) | Listing says USB interfaces such as iRig UA/HD, UCG102 are NOT supported (snippet) | Vendor: Android latency is hardware-related, "new phone" advised | Not verified | Not mentioned |
| Fender Studio | Yes (Play) | Free; more models with free account | Any compatible interface; Fender Link I/O marketed | Vendor: "latency-free" (Link I/O direct monitor); mixed user reports on Android | Rumble 800 v3 bass amp included | Not found |
| BandLab | Yes | Free (not verified here) | Wired headset/interface recommended | Vendor: wired 5–10 ms typical; Bluetooth 34–300 ms | Not verified | Vendor: use wired, not Bluetooth, for recording |
| AmpliTube (IK) | Android version appears discontinued | iOS: USD 29.99 + IAP | iRig interfaces | 2015 Android solution put DSP in the iRig UA hardware | iOS yes (not verified here) | No official statement found |
| BIAS FX 2 Mobile (Positive Grid) | No (iOS only) | — | — | — | — | — |
| Samsung Soundcamp | Discontinued 2018 | — | — | — | — | — |

- Deplike's own blog says Android's audio path adds delay, that a USB audio interface brings round-trip latency to about 10 ms, and that guitarists generally need under 20 ms (vendor claim) — [Deplike blog](https://blog.deplike.com/what-causes-latency)
- Deplike's Google Play listing is titled "iRig Guitar Amp & FX", developer Deplike (page fetched; only title/developer were retrievable) — [Google Play](https://play.google.com/store/apps/details?id=com.deplike.andrig&hl=en)
- Deplike needs "a guitar link or an audio interface", ships its own USB driver to reduce Android latency, and says analog interfaces may not work well with Android (snippet; exact page among these not confirmed) — [KVR product page](https://www.kvraudio.com/product/deplike-guitar-fx-for-android-and-ios-by-deplike/details); [AlternativeTo](https://alternativeto.net/software/andrig/about)
- Deplike pricing in 2021 (sponsored article): USD 7.99/month, USD 36/year, or a one-time unlock; a stock amp, a delay and a loop pedal are free — [Android Police (sponsored)](https://www.androidpolice.com/2021/03/21/guitarists-you-can-now-fit-your-favorite-amps-and-effects-in-your-pocket-with-deplike-for-android-and-ios-sponsored/)
- Deplike current iOS in-app prices shown: monthly USD 2.49, lifetime options at USD 44.99 and USD 199.99 (iOS, may differ on Android) — [App Store](https://apps.apple.com/us/app/-/id1230500440)
- A third-party Android how-to for Deplike gives the chain guitar → USB sound card → USB OTG → phone → wired output, lists DTOL 5.1, Behringer UCG102, iRig HD / HD 2 / Pro as working interfaces, and warns against Bluetooth speakers because the latency "will be terrible" — [Appuals](https://appuals.com/how-to-use-android-as-guitar-amplifier/)
- Tonebridge's Play listing text warns that "due to Android latency issues, some devices may not fully support guitar connection" and says it does not support USB devices like Behringer UCG102, Guitar Link, iRig UA, HD, HD 2 or iRig Pro (snippet from a Play-listing mirror) — [android-stats mirror](https://android-stats.com/d/com.ultimateguitar.tonebridge)
- Ultimate Guitar's help article on Tonebridge Android latency says "the primary cause of latency is often hardware-related", "Most Android phones may not have the necessary hardware for optimal sound performance", and "investing in a new phone is often the best solution"; it gives no numbers and does not mention headphones or Bluetooth (page fetched) — [UG Help](https://help.ultimate-guitar.com/en/articles/6740541-how-to-reduce-the-latency-in-tonebridge-android-app)
- A second UG help article says adding Samsung Professional Audio (SAPA) support "will reduce the latency on Samsung phones and tablets" (snippet; no evidence it shipped) — [UG Help](https://help.ultimate-guitar.com/en/articles/6740542-plans-to-reduce-latency-on-tonebridge-get-the-latest-information-here)
- A May 2026 Play review of Tonebridge reports latency on a Galaxy S20 Ultra with a Joyo interface and that the same setup does not work on a Z Fold 5 (user report, snippet) — [android-stats mirror](https://android-stats.com/d/com.ultimateguitar.tonebridge)
- Fender Studio is on Google Play as "Fender Studio: Jam & Record" — [Google Play](https://play.google.com/store/apps/details?id=com.fender.studio)
- Fender Studio is free and includes a Rumble 800 v3 bass amp, a '65 Twin Reverb and five effects; six more amps/effects unlock with a free Fender Connect account — [KVR news](https://www.kvraudio.com/news/fender-announces-free-fender-studio-app-63865); [Fender newsroom](https://www.fender.com/newsroom/270248-introducing-fender-studio-record-jam-and-create-with-the-authentic-sound-of-fender-amps-and-effects/)
- MusicRadar tested Fender Studio + Link I/O on a Samsung Galaxy phone: it works after installing the Fender Universal driver, and latency was low enough to monitor through the app's models (independent review) — [MusicRadar](https://www.musicradar.com/music-tech/audio-interfaces/fender-link-i-o-and-fender-studio-review)
- A forum user says that on Android the internal amp sim of Fender Studio "will be quite a bit delayed" unless you use a low-latency interface, and that results vary by phone/tablet (user report) — [JustinGuitar community](https://community.justinguitar.com/t/fender-studio-fender-link-i-o/399374)
- BandLab's help centre says Bluetooth latency ranges from 34 ms up to 300 ms depending on devices, that wired headphones typically give around 5–10 ms, and recommends a wired setup for recording (vendor documentation, snippet; page returned 403 on fetch) — [BandLab Help: Bluetooth](https://help.bandlab.com/hc/en-us/articles/360025805834-Fixing-Bluetooth-Distortion-and-Latency); [BandLab Help: Fixing latency](https://help.bandlab.com/hc/en-us/articles/115002959414-Fixing-Latency)
- BandLab also says different wired headphones can change latency by up to about 30 ms on specific Android devices, and that a latency-test result in the 0–30 ms range is manageable for headphone monitoring (snippet) — [BandLab Help: Fixing latency](https://help.bandlab.com/hc/en-us/articles/115002959414-Fixing-Latency)
- Yousician's bass set-up article says wireless technology can be too slow when used with musical instruments (vendor documentation, snippet; fetch returned 403) — [Yousician support](https://support.yousician.com/hc/en-us/articles/207613719-Choosing-your-set-up-for-Yousician-bass)
- Ableton's help page for its Note app says Bluetooth codecs add 34–200 ms compared with wired headphones (snippet) — [Ableton Help](https://help.ableton.com/hc/articles/6130134332188)
- AmpliTube first came to Android in November 2014 only for Samsung devices with Samsung Professional Audio, sold in Samsung Apps at USD 19.99 — [MusicRadar](https://musicradar.com/news/guitars/ik-multimedia-amplitube-released-for-samsung-android-devices-610029)
- IK then released AmpliTube UA for all Android devices, paired with the iRig UA interface (Android 4.2+, USB host/OTG) and marketed as "zero latency" — [MusicRadar](https://www.musicradar.com/news/guitars/amplitube-ua-app-for-all-android-devices-released-620041); [MusicRadar NAMM 2015](https://musicradar.com/news/tech/namm-2015-ik-multimedia-announces-universal-zero-latency-audio-for-android-613067); [Android Police review](https://www.androidpolice.com/2015/06/04/ik-multimedia-irig-ua-review-finally-real-guitar-amp-emulation-on-android-with-no-latency/)
- An app tracker reports AmpliTube UA was removed from Google Play on 4 January 2024 (snippet; fetch returned 403) — [AppBrain](https://www.appbrain.com/app/amplitube-ua/com.ikmultimediaus.android.amplitubeua)
- AmpliTube's current App Store listing is USD 29.99 with in-app purchases and is iPhone-only on that listing — [App Store](https://apps.apple.com/app/id373524000)
- BIAS FX 2 Mobile launched for iOS; MusicRadar's review lists "No Android version yet" as a con, and no Android listing surfaced — [MusicRadar](https://musicradar.com/reviews/positive-grid-bias-fx-2-mobile); [App Store](https://apps.apple.com/us/app/id1475438828)
- Samsung Soundcamp's in-app notice said the service would stop on 28 December 2018 — [APKMirror](https://www.apkmirror.com/?p=530269); [SamMobile](https://www.sammobile.com/?p=91877)
- A Samsung Community user says paid apps stopped working after the Professional Audio SDK was removed from the Note 10 (user claim, not official) — [Samsung Community](https://r1.community.samsung.com/t5/Galaxy-Note/Bring-back-Soundcamp/td-p/1179153)
- A free iPhone app, "Amplifier/Effects" (developer Lukas Fülling), does exactly the minimal concept: it amplifies "any connected audio input (for example USB-C guitar pedals, USB-C to 6" cables, bluetooth headphones, etc.)" to outputs "including built-in speakers, external USB audio interfaces, AirPlay, and Bluetooth", names bass explicitly, and carries the note "wireless inputs and outputs will introduce latency"; it has too few ratings to show a score (page fetched) — [App Store](https://apps.apple.com/us/app/id6752813371)
- A free Android app "Guitar Amps Cabs Multi-Effects" (package com.kprapps.guitarampmodeler) shows 100,000+ downloads (snippet) — [AppBrain](https://www.appbrain.com/app/guitar-amps-cabs-multi-effects/com.kprapps.guitarampmodeler)
- A Google Play effects app ("Delay Effects") states in its own listing that it will have a delay of between 1/4 second and 1 second depending on the device (snippet) — [Google Play](https://play.google.com/store/apps/details?id=com.delayeffects)
- An open-source Android amp project, Guiitamp, is built on Google's Oboe library "to reach the lowest latency possible" and says you need an adapter such as an iRig 2 or an OTG audio card — [GitHub](https://github.com/RaffaeleNachos/Guiitamp)
- Google ships an open-source Oboe sample effects processor (FXLab) whose DuplexEngine syncs input and output streams; it starts muted to avoid feedback when no headphones are used — [Oboe FXLab dev guide](https://android.googlesource.com/platform/external/oboe/+/HEAD/apps/fxlab/docs/Dev-Guide.md)
- Android's own guidance: the compatibility definition asks for 20 ms or lower round-trip latency on the wired path, while "musicians generally require 10 ms" — [Android developers: audio latency](https://developer.android.com/ndk/guides/audio/audio-latency)
- A Steinberg forum thread titled "Amprack and cubasis" reports that live monitoring through amp simulations may not perform as expected on every Android device/interface combination (user report, snippet) — [Steinberg forum](https://forums.steinberg.net/t/amprack-and-cubasis/1039918)

### Inferences
- The Android amp-sim category is thin and unstable compared with iOS: the big names are absent (BIAS FX 2), withdrawn (AmpliTube UA, Soundcamp) or openly apologetic about latency (Tonebridge). Deplike and Fender Studio are the two serious maintained options found.
- Every documented Android path adds a purchase beyond "one cable": a USB audio interface or "guitar link". None of the apps positions itself as "cable + the earphones you already own".
- No vendor documents Bluetooth output as supported for monitoring. The pattern in vendor help pages (BandLab, Yousician, Ableton) is to tell users to go wired.
- The closest thing to the proposed concept is the free iPhone "Amplifier/Effects" app, which allows Bluetooth output but disclaims latency. No Android equivalent with meaningful adoption was found.

### Gaps
- Not found / not verified in this session: ToneStack, JamUp, Nembrini, NUX apps, Fender Tone, the Spark app and Moises. From background knowledge (unverified here): ToneStack, JamUp and Nembrini are iOS-only; Fender Tone, the Spark app and NUX MightyAmp are controllers for their own hardware rather than standalone amps; Moises is a stem-separation/practice app, not a live amp. The writer should treat these as unconfirmed.
- No "Guitar Rig" mobile app surfaced; not confirmed either way.
- Deplike's and Tonebridge's current Android install counts, ratings and Android prices could not be read (Play page content truncated; AppBrain/chrome-stats returned 403).
- Fender Link I/O price not captured.
- An Android app called "Amp Rack"/"Amprack" appears to exist (forum thread title) but its Play listing, licence and hardware needs were not confirmed.
- No stated Android latency figure in milliseconds was found for Tonebridge, Fender Studio or BandLab amp monitoring specifically.

## 2. Simple "mic to speaker / megaphone / live mic to Bluetooth speaker" apps

### Takeaway
They exist in large numbers (especially on iOS) and are the nearest software analogue to "phone as amp over Bluetooth", but the evidence available is that delay is their main complaint and none publishes a measured latency. No evidence was found of any of them being used successfully with a guitar or bass input.

### Cited Findings
- Android: "Bluetooth Loudspeaker Pro" (package com.wimlog.bluetoothloudspeakerpro) has a 1.5 rating from 9 reviews; a recent reviewer wrote "Delay is not acceptable" after tapping the phone mic and hearing the taps come back late (user report, snippet) — [AppBrain](https://www.appbrain.com/app/bluetooth-loudspeaker-pro/com.wimlog.bluetoothloudspeakerpro)
- Other Android apps in the same category named on that page: "Microphone to Speaker" (Ronasoft, 4.2 rating) and "Live Bluetooth Microphone App" (Sky Skraper, 3.9); no delay reviews were retrievable for them (snippet) — [AppBrain](https://www.appbrain.com/app/bluetooth-loudspeaker-pro/com.wimlog.bluetoothloudspeakerpro)
- A hearing-app directory summarises user reports on mic-to-speaker apps as mixed, with "echo, feedback or delay", and notes these reports do not establish measured latency — [HearingTracker](https://www.hearingtracker.com/apps/mic-to-speaker)
- The App Store has many near-identical listings ("Bluetooth Mic - Mic to Speaker", "LiveMic: Bluetooth Speaker Mic", "Phone Mic to Bluetooth Speaker", etc.); several advertise "ultra-low latency" while at least one says a Bluetooth speaker may add delay depending on the device (vendor marketing, snippet) — [App Store example](https://apps.apple.com/us/app/id6757958419); [App Store example](https://apps.apple.com/app/id6754826510); [App Store example](https://apps.apple.com/us/app/id6751750474)
- SoundGuys estimated Android wireless audio at roughly 100 ms of system latency plus a further 100 ms or more for the Bluetooth transfer (snippet) — [SoundGuys](https://soundguys.com/android-bluetooth-latency-22732)
- Android Authority's testing found Android Bluetooth latency "highly unpredictable" by handset maker (snippet) — [Android Authority](https://androidauthority.com/smartphone-bluetooth-latency-973198/)
- One headphone test measured Galaxy Buds 2 at 170 ms with Game Mode off and 160 ms with it on (independent measurement of an older model, gaming context, snippet) — [HeadphonesAddict](https://headphonesaddict.com/?p=17027)

### Inferences
- These apps prove the plumbing (mic/USB input → app → Bluetooth A2DP sink) is trivial to build and already commoditised; they do not prove playable latency. The one concrete Android review found says the opposite.
- With general Bluetooth output latency reported in the 100–300 ms range on Android, a megaphone-style app is far outside the 10–20 ms that the amp-sim vendors themselves cite as the playable threshold.

### Gaps
- No user report was found of a guitar/bass plugged into one of these apps. Not searched on Reddit (blocked).
- No measured latency for any mic-to-speaker app on a Samsung Galaxy.

## 3. Hardware that solves the same user problem (quiet practice, minimal gear) and how it handles Bluetooth

### Takeaway
A crowded USD 40–140 headphone-amp category already gives beginners "plug into the instrument, plug in wired headphones". In every such product verified here, Bluetooth is inbound only (backing tracks, app control); the products that deliver wireless instrument monitoring do it with proprietary 2.4 GHz links, not Bluetooth, and cost USD ~200–450.

### Cited Findings

| Product | Price found | Instrument monitoring path | Bluetooth role |
|---|---|---|---|
| Vox amPlug 3 Bass (AP3-BA) | USD 55.99–59.99; GBP 37.99–47; EUR 45; AUD 79 | Wired headphones | None found |
| Aguilar amPlug 3 Tone Hammer | not captured | Wired headphones | None found |
| Valeton Rushead Max Bass | EUR 36.99 | Wired headphones | not verified |
| Fender Mustang Micro | USD 99.99 | Wired headphones | Audio streaming in |
| Fender Mustang Micro Plus | USD 129.99–139.99 (one report USD 149) | Wired headphones | Audio streaming in only |
| Boss Katana:Go | USD 119.99 launch; 129.99–139.99 later | Wired headphones | A2DP audio in |
| NUX Mighty Plug Pro (MP-3) | USD 99–109; GBP 75–99.99; JPY 13,800 | Wired headphones | Audio in + app control |
| NUX Mighty Plug (original) | USD 79 | Wired headphones | Audio in |
| Positive Grid Spark NEO | not captured | Proprietary 2.4 GHz, 3.8 ms claimed | Separate BT 5.0 for music |
| Boss Waza-Air Bass | USD 449.99 | Proprietary 2.4 GHz, "ultra-low latency" | Audio in |
| Fender MIX headphones | USD 299.99 | USB-C dongle, sub-20 ms rating; wired input reported | LC3/LHDC, no low-latency BT mode |

- Vox amPlug 3 Bass US prices: USD 55.99 at Musician's Friend; USD 59.99 at Adorama (against a USD 84.99 regular price) and Best Buy — [Musician's Friend](https://musiciansfriend.com/amplifiers-effects/vox-amplug-3-bass-headphone-amp/m08605000000000); [Adorama](https://www.adorama.com/voap3ba.html); [Best Buy](https://www.bestbuy.com/product/vox-amplug-3-bass-compact-bass-headphone-amplifier/CG996CLJQ5)
- Vox amPlug 3 Bass elsewhere: GBP 37.99 lowest on PriceRunner, GBP 39.99 Andertons, GBP 47 guitarguitar; EUR 45 Thomann; AUD 79 Better Music — [PriceRunner](https://www.pricerunner.com/pl/738-3393841570/Instrument-Amplifiers/Vox-amPlug-3-Bass-Compare-Prices); [Andertons](https://www.andertons.co.uk/vox-amplug-3-bass/); [guitarguitar](https://guitarguitar.co.uk/product/240117418211008--vox-amplug-3-bass); [Thomann](https://www.thomann.de/be/vox_amplug_3_bass_reviews.htm); [Better Music](https://www.bettermusic.com.au/products/vox-amplug3-bass)
- A separate "amPlug 3 Modern Bass" variant is listed at USD 49.99 — [Musician's Friend](https://musiciansfriend.com/amplifiers-effects/vox-amplug-3-modern-bass-headphone-amp/m08607000000000)
- Aguilar amPlug 3 Tone Hammer (bass): two AAA batteries, compression, chorus and rhythm loops — [Chuck Levin's](https://chucklevins.com/products/aguilar-amplug-3-tone-hammer-bass-guitar-headphone-amplifier-preorder)
- Valeton Rushead Max Bass headphone amp listed at EUR 36.99 — [aio.lv](https://aio.lv/en/product--valeton-valrh101--12635385.md)
- Fender Mustang Micro Plus: USD 129.99 on fender.com (shown sold out), USD 139.99 at Sweetwater and Best Buy; a launch report gave USD 149 (sources conflict) — [Fender](https://fender.com/products/mustang-micro-plus); [Sweetwater](https://www.sweetwater.com/store/detail/MustMicroP); [Guitar Player](https://www.guitarplayer.com/news/fender-mustang-micro-plus)
- Mustang Micro Plus features: 25 amp models, 25 effects, 100 preset slots, tuner and display, Bluetooth audio streaming, USB recording, 1/8" stereo headphone output — [Fender Japan](https://jp.fender.com/en/products/mustang-micro-plus.oembed); [Fender newsroom](https://www.fender.com/newsroom/270315-fender-introduces-the-mustang-micro-plus-expanding-innovative-pocket-sized-amp-range/)
- Fender describes the Bluetooth as audio streaming with audio/video sync for playing along; Sweetwater's listing states the unit is "not compatible with Bluetooth headphones" — [Fender](https://fender.com/products/mustang-micro-plus); [Sweetwater](https://www.sweetwater.com/store/detail/MustMicroP); contradicted on one Equipboard page that says it can be used with wireless headphones, while another Equipboard page says it cannot transmit to Bluetooth speakers or headphones — [Equipboard](https://equipboard.com/items/fender-mustang-micro-plus-headphone-guitar-amp)
- Original Mustang Micro listed at USD 99.99 — [Fender intl](https://intl.fender.com/products/mustang-micro.oembed)
- Boss Katana:Go: USD 119.99 in Boss's launch announcement, USD 129.99 in Sound On Sound's review, USD 139.99 at Sweetwater — [Boss press release](https://www.boss.info/us/whats_new/press_releases/2024/BOSS-Announces-KATANA-GO-Personal-Headphone-Guitar/); [Sound On Sound](https://www.soundonsound.com/reviews/boss-katana-go); [Sweetwater](https://www.sweetwater.com/store/detail/KataGo2)
- Katana:Go has a bass mode (30 memories; Vintage, Modern and Flat types from the Katana Bass amps), selected by holding the Bluetooth button at power-up; Bluetooth is A2DP audio streaming for play-along, with "Stage Feel" applied to instrument and streamed audio — [Sound On Sound](https://www.soundonsound.com/reviews/boss-katana-go)
- NUX Mighty Plug Pro (MP-3): USD 109 street at launch and at Musician's Friend, USD 99 on sale; GBP 75–99.99; JPY 13,800 at Soundhouse Japan — [Premier Guitar](https://www.premierguitar.com/nu-x-launches-the-mighty-plug-pro); [Musician's Friend](https://www.musiciansfriend.com/amplifiers-effects/nux-mighty-plug-pro-guitar-bass-modeling-headphone-amp-with-bluetooth); [PriceRunner](https://www.pricerunner.com/pl/738-3206539900/Instrument-Amplifiers/Nux-Mighty-Plug-Pro-Compare-Prices); [Soundhouse](https://www.soundhouse.co.jp/en/products/detail/item/312361/)
- Mighty Plug Pro is sold for guitar and bass, doubles as a USB interface, uses Bluetooth for backing-track streaming and for control from the MightyAmp app; an Equipboard FAQ says it does not support Bluetooth headphones — [zZounds](https://www.zzounds.com/item--NUXMP3); [No Treble](https://www.notreble.com/buzz/2022/09/20/nu-x-introduces-the-mighty-plug-pro/); [Equipboard](https://equipboard.com/items/nux-mighty-plug-pro-guitar-bass-modeling-headphone-amp-with-bluetooth-black)
- Original NUX Mighty Plug listed at USD 79 — [Sweetwater](https://www.sweetwater.com/store/detail/MightyPlug)
- Positive Grid Spark NEO: headphones with a proprietary 2.4 GHz guitar transmitter, spec-sheet latency 3.8 ms, about 5 m line-of-sight range, and a separate Bluetooth 5.0 channel for music (vendor spec repeated by retailers/reviewers; no independent measurement found) — [MusicRadar](https://musicradar.com/guitars/guitar-amps/the-ultimate-wireless-guitar-rig-built-into-premium-headphones-positive-grid-cuts-the-cable-with-spark-neo); [zZounds](https://www.zzounds.com/item--POSSPARKNEO); [Premier Guitar](https://www.premierguitar.com/news/positive-grid-spark-neo?rebelltitem=2)
- A wired "Spark NEO Core" variant is also listed — [zZounds](https://www.zzounds.com/pagearea--61/item--POSSPARKNEOCORE)
- Spark GO accepts Bluetooth audio from any phone app (retailer customer review) — [Sweetwater reviews](https://www.sweetwater.com/store/detail/PGSparkGo--positive-grid-spark-go-ultra-portable-smart-guitar-amp-and-bluetooth-speaker/reviews)
- Boss Waza-Air Bass: USD 449.99 at Guitar Center; five amp types and 30+ bass effects; wireless is a proprietary BOSS 2.4 GHz digital system described only as "ultra-low latency" — [Guitar Center](https://www.guitarcenter.com/BOSS/Waza-Air-Wireless-Headphone-Bass-Amp-Black-1500000360755.gc); [Boss AU](https://www.boss.info/AU/products/waza-air_bass/); [Boss CZ](https://www.boss.info/CZ/products/waza-air_bass)
- A retailer blog says the Waza-Air systems use the Boss WL-series wireless technology with 2.3 ms latency (secondhand, about the WL series; fetch returned 403) — [zZounds blog](https://blog.zzounds.com/?p=38894)
- Cheap 2.4 GHz instrument wireless (transmitter + receiver, not headphones): Lekato WS-100 USD 85.99 with 6.7 ms claimed; Lekato WS-60 USD 42.99; Behringer Airplay ULG10 USD 62.90 with 5 ms listed; Harley Benton AirBorne under 5 ms (all vendor/listing claims) — [Newegg](https://www.newegg.com/p/1VH-01XN-019C3); [eBay](https://ebay.com/itm/274794616770); [Adorama](https://www.adorama.com/l/Musical-Instruments/Microphones/Wireless-Microphones/Behringer~Wireless-Instrument-Microphone-System); [Thomann](https://www.thomann.de/ie/harley_benton_airborne_instrument.htm)
- A Lekato "MS-1 Wireless Earphone Monitor" 2.4 GHz set is listed at USD 39.99 with a ≤12 ms delay spec (listing claim) — [eBay](https://www.ebay.com/itm/LEKATO-Wireless-Earphone-Monitor-2-4G-Guitar-Transmitter-Receiver-System-Set-/195720948678)

### Inferences
- For a beginner bassist the incumbent answer to "minimal gear, quiet practice" is a USD ~50–60 Vox amPlug 3 Bass plus any wired headphones: no phone, no app, no latency. A phone app has to beat that on price (free/cheap, cable only) or on features (lessons, backing tracks, tones), not on convenience.
- The industry has converged on "Bluetooth in, wire out" for anything under ~USD 150. Two major vendors (Boss, Positive Grid) built their own 2.4 GHz radios rather than use Bluetooth for the instrument path, which is strong circumstantial evidence that standard Bluetooth was judged unusable for monitoring.
- A USD ~40–90 2.4 GHz transmitter/receiver pair with 5–12 ms claimed latency is the cheap hardware route to "wireless monitoring", and still ends in a wired headphone at the receiver.

### Gaps
- KRW prices for amPlug 3 Bass, Mustang Micro (Plus), NUX Mighty Plug (Pro), Katana:Go and Waza-Air Bass were not found. Searched (Korean and English): "복스 앰플러그3 베이스 가격 AP3-BA", "VOX amPlug3 Bass 앰플러그 베이스 헤드폰 앰프 판매가", "스쿨뮤직 VOX amPlug3 Bass 가격", "머스탱 마이크로 플러스 가격", "NUX 마이티 플러그 프로 MP-3 가격", "Mighty Plug Pro 원 NUX 국내 정식 수입 가격", "WAZA-AIR BASS / KATANA:GO 가격 원 코스모스악기", plus retailer-name queries (뮤직포스, 프리버드, 버즈비, 기타네트). Danawa search pages and kr.fender.com returned 403. Korean availability is therefore unconfirmed, not absent.
- Whether the amPlug 3 Bass has any Bluetooth was not stated in the sources read; from background knowledge it has none (AUX in only) — unverified here.
- Spark NEO, Spark GO and Aguilar amPlug prices not captured. Xvive and Blackstar products were not researched beyond one user mention of the Xvive U2.
- Two Boss press releases for Katana:Go (2024 and 2025) and a Sweetwater SKU "KataGo2" suggest a newer revision; not verified.
- The 2.3 ms figure for Waza-Air could not be confirmed on a Boss page.

## 4. Does anything claim or achieve low-latency live instrument monitoring over Bluetooth (aptX LL, LE Audio) versus proprietary 2.4 GHz?

### Takeaway
No shipping consumer product was found that claims playable instrument monitoring over standard Bluetooth. The best Bluetooth figures found are ~40–45 ms for the aptX Low Latency link alone and 14–17 ms for a not-yet-shipping professional LE Audio framework, while proprietary 2.4 GHz products claim 2–7 ms.

### Cited Findings
- aptX Low Latency is about 40 ms according to the aptX website, with SBC slower still (retailer blog citing Qualcomm; fetch returned 403) — [zZounds blog](https://blog.zzounds.com/?p=38894)
- aptX Low Latency must be supported on both the source and the headphones (snippet) — [SoundGuys](https://soundguys.com/android-bluetooth-latency-22732)
- Measured (user), November 2020, iPad → iRig HD → aptX transmitter → aptX headset: the aptX hop "adds 45 msec", a 2.4 GHz TX/RX pair adds about 6 ms, the iPad about 20 ms, for roughly 70 ms total; the tester's wife played for over an hour, said "there's a little delay" and adapted — [Loopy Pro forum](https://forum.loopypro.com/discussion/comment/876328/)
- The same tester concluded "Bluetooth from the iPad/Iphone is useless for audio" (i.e. the device's native Bluetooth, as opposed to an external aptX transmitter) and expected 2.4 GHz devices to do better — [Loopy Pro forum](https://forum.loopypro.com/discussion/comment/876328/)
- Another user in that thread reported "very low latency" using a 2.4 GHz gaming headset (SteelSeries Arctis 7) with an Xvive U2 guitar wireless; another reported "nearly no latency" with a Donner wireless guitar system (user reports) — [Loopy Pro forum](https://forum.loopypro.com/discussion/comment/876328/)
- Yamaha claims under 4 ms for its YH-WL500 headphones, which use a proprietary transmitter (vendor claim via retailer blog) — [zZounds blog](https://blog.zzounds.com/?p=38894)
- Positive Grid Spark NEO: 3.8 ms over proprietary 2.4 GHz (vendor spec) — [zZounds](https://www.zzounds.com/item--POSSPARKNEO)
- Fender MIX headphones (launched 2026, USD 299.99): the bundled USB-C transmitter offers lossless (LHDC-V), low-latency (LC3) and Auracast modes, with a sub-20 ms rating for the low-latency mode; a reviewer notes the headphones lack a low-latency Bluetooth mode without the dongle — [9to5Google](https://9to5google.com/2026/01/07/fenders-launches-modular-headphones-and-gorgeous-speakers/); [Notebookcheck](https://www.notebookcheck.net/Fender-Mix-over-ear-wireless-headphones-hands-on-Smooth-sound-with-controlled-bass.1265580.0.html); [Gadget Review](https://www.gadgetreview.com/fender-audios-first-consumer-speakers-and-headphones-are-now-on-sale-in-the-u-s)
- Coverage of the Fender Audio launch says a combined XLR/6.35 mm input lets you plug in a guitar; sources are unclear whether that input is on the MIX headphones, the ELIE speakers or both, and it is a wired input either way — [What Hi-Fi](https://www.whathifi.com/headphones/wireless-headphones/legendary-guitar-maker-fender-releases-its-first-consumer-headphones-and-speakers)
- Cloud2GND's Aurawave Pro (LE Audio/Auracast transceiver framework for pro audio) reports best-case 14 ms mono at 192 kbps and 17 ms stereo at 128 kbps per channel; detailed roadmap promised for Q1 2027 — [audioXpress](https://audioxpress.com/news/cloud2gnd-introduces-aurawave-pro-bluetooth-auracast-transceiver-framework-for-professional-audio-applications)
- A headset on Newegg pairs a 2.4 GHz dongle "for latency-critical instrument monitoring" with Bluetooth 5.3 "for casual listening" — i.e. the listing itself steers instruments away from Bluetooth — [Newegg](https://www.newegg.com/p/0TF-06XR-00EF4)
- An aptX Low Latency transmitter/receiver (TIE Studio TBT-1) is sold at Thomann; a reviewer uses it to link a phone to an amp for practice; no latency figure given — [Thomann](https://www.thomann.de/be/tie_studio_tbt_1.htm?type=manufacturer)

### Inferences
- Adding the pieces from the one hobbyist measurement: even with a dedicated aptX transmitter (not the phone's own Bluetooth), the wireless hop alone (~45 ms) exceeds the 10–20 ms playable budget before the phone's own processing is counted. With a phone's native A2DP output the published ranges (34–300 ms) are worse and unpredictable.
- "Low-latency LC3 under 20 ms" currently arrives via vendor dongles (Fender's USB-C transmitter), not via a phone's built-in Bluetooth stack talking to arbitrary earbuds. That is a hardware accessory, which defeats "cable + the earphones you own".
- The answer to "does anything already work with only a cable plus Bluetooth output at playable latency?" is: nothing found. One person tolerated ~70 ms for an hour; forum consensus calls Bluetooth monitoring unusable.

### Gaps
- No independent lab measurement of any guitar-specific wireless headphone product was found.
- No measurement of LE Audio (LC3) end-to-end latency from a Samsung Galaxy phone to Galaxy Buds in a live-monitoring app was found; Galaxy "Gaming mode" effect on a live instrument signal is unknown.
- aptX Adaptive low-latency mode and Snapdragon Sound figures were not researched.

## 5. What do users who tried "bass/guitar → phone or amp → Bluetooth headphones/speaker" report?

### Takeaway
Across the bass and iOS-music forums reached, the consistent report is that Bluetooth is fine for the backing track and bad for hearing your own instrument; people settle on wired headphones from an amp/interface/headphone amp, or buy Boss Waza-Air. A minority say a small delay is tolerable for casual practice.

### Cited Findings
- BassBuzz forum, January 2024: a beginner with a Rumble 25, a tablet and a phone without an aux port asked how to hear bass and lesson videos through Bluetooth headphones. Replies: "Bluetooth may not be a good solution for you" (Al1885); Bluetooth timing in a video test was "crap and really offputting" (iDuncan); Bluetooth "is basically unusable" for live playing (Huth_S0lo); wireless headphone latency "slight but still noticeable" (DeadPixels) — [BassBuzz forum](https://forum.bassbuzz.com/t/practice-setup-how-can-i-run-everything-through-my-bt-headphones/51015)
- Same thread, workarounds people settled on: Bluetooth dongle into the amp's aux input with wired headphones out (cheapest); USB-C to 3.5 mm adapter; "Just get an audio interface, it's all you need"; Boss Pocket GT; NUX Mighty Plug Pro; and Boss Waza-Air Bass, called "the best Bluetooth headphones I've tried" by one user and confirmed as working by another — [BassBuzz forum](https://forum.bassbuzz.com/t/practice-setup-how-can-i-run-everything-through-my-bt-headphones/51015)
- That thread does not mention aptX LL transmitters or generic 2.4 GHz options — [BassBuzz forum](https://forum.bassbuzz.com/t/practice-setup-how-can-i-run-everything-through-my-bt-headphones/51015)
- TalkBass/Basschat posters (snippets; Basschat returned 403 on fetch): "Bluetooth to stream the song you want to play along with to the headphone amp is fine. Bluetooth to hear your bass playing has way too much latency to be a decent experience"; "Bluetooth has too much latency for real-time audio transmission. There will be a noticeable delay between you plucking a string and hearing the note" — [TalkBass](https://www.talkbass.com/threads/headphone-amp%E2%80%BD.1636516/); [Basschat](https://www.basschat.co.uk/topic/484976-help-pls-want-to-be-able-to-play-bass-through-b-tooth-h-phones)
- Dissent: one TalkBass user reports "no issues with latency or the sound / tone" for practice with a Darkglass Element over Bluetooth (user report, snippet) — [TalkBass](https://www.talkbass.com/threads/aguilar-amplug-3.1667081/)
- Loopy Pro forum (iOS, November 2020): one household played for over an hour at a measured ~70 ms total with an aptX transmitter and "adapted quickly"; the thread's tinkerers then moved toward 2.4 GHz links — [Loopy Pro forum](https://forum.loopypro.com/discussion/comment/876328/)
- A BassBuzz thread on Spark NEO includes a user arguing 3.8 ms is plausible with proprietary (non-Bluetooth) protocols — [BassBuzz forum](https://forum.bassbuzz.com/t/spark-neo-wireless-guitar-bass-headphones/70701)
- An App Store reviewer of AmpliTube asked whether an iRig can be paired with Bluetooth headphones; the listing does not answer (snippet) — [App Store](https://apps.apple.com/pt/app/amplitube/id373524000?l=en)
- Steinberg forum: a user reports latency when using Bluetooth headphones with Cubasis on a Galaxy Tab S7 (thread title; content not read) — [Steinberg forum](https://forums.steinberg.net/t/latency-when-using-bluetooth-headphones-on-galaxy-tab-s7/717698)

### Inferences
- Demand is real and recurring: beginners who own Bluetooth earphones and a phone without a headphone jack repeatedly ask for exactly this setup, and are told to buy something wired or a Waza-Air.
- Tolerance varies: bass at slow tempos and casual noodling tolerate more delay than tight playing against a click or video; a few users accept ~70 ms. An app could not honestly promise "playable" to everyone over Bluetooth, but "tolerable for some casual practice, with a clear warning" matches the evidence.
- Users' mental model treats Waza-Air as "Bluetooth headphones that work", which shows the market understands the benefit and not the radio technology.

### Gaps
- Reddit (r/Bass, r/Guitar, r/androiddev) could not be accessed at all; The Gear Page and Android forums were not reached. User evidence here is from BassBuzz, TalkBass/Basschat snippets, Loopy Pro, JustinGuitar and Steinberg forums only.
- No user report found of an Android phone + USB-C guitar cable + Bluetooth earbuds with a perceived or measured latency figure. Searched: "guitar into phone Bluetooth headphones latency reddit amp sim app", "talkbass bass into phone bluetooth headphones latency practice app", "Samsung Galaxy USB-C guitar cable amp app Bluetooth earbuds delay ms measured Galaxy Buds live monitoring", "bass guitar phone app bluetooth headphones latency unplayable" (reddit-only; blocked).

## 6. Demand signals, monetisation and Google Play requirements for a new solo developer; where is the gap?

### Takeaway
No reliable market-size figure exists in public sources; the visible signals are a 1M+ install band for the leading Android amp app but very low third-party revenue estimates, with freemium gear unlocks (subscription or lifetime) as the standard model. A new personal Play account must pass a 12-tester, 14-day closed test and declare microphone foreground-service use; the genuine open space is a free/cheap, beginner- and bass-oriented Android app that works with one cable and is honest about Bluetooth, but the core Bluetooth-latency obstacle is unsolved by anyone.

### Cited Findings
- Google Play's listing for the Deplike developer's "iRig Guitar Amp & FX" shows a 1,000,000+ install band (snippet; source page among app trackers not pinned down) — [Google Play](https://play.google.com/store/apps/details?id=com.deplike.andrig&hl=en)
- A third-party paywall library estimates Deplike's iOS app at under USD 1K monthly revenue and under 1K monthly downloads; another tracker shows 10.8K installs and under USD 10K monthly revenue, 100% from in-app purchase (third-party estimates, they disagree, low reliability) — [Adapty](https://adapty.io/paywall-library/guitar-amps-effects-pedals/); [AppGoblin](https://appgoblin.info/apps/1230500440)
- AppGoblin estimates Hotone's VStomp Amp (iOS) at roughly 22 monthly active users (third-party estimate) — [AppGoblin](https://appgoblin.info/apps/1465222770)
- Monetisation patterns seen: Deplike subscription or lifetime unlock with a few free items; AmpliTube paid app (USD 29.99) plus in-app gear; Fender Studio free with account-gated extras that funnel to Fender hardware — [Android Police (sponsored)](https://www.androidpolice.com/2021/03/21/guitarists-you-can-now-fit-your-favorite-amps-and-effects-in-your-pocket-with-deplike-for-android-and-ios-sponsored/); [App Store](https://apps.apple.com/app/id373524000); [KVR news](https://www.kvraudio.com/news/fender-announces-free-fender-studio-app-63865)
- Google Play closed-testing rule (official page, fetched): personal developer accounts created after 13 November 2023 must run a closed test with "a minimum of 12 testers who have been opted in continuously for at least 14 days" before applying for production access; if a tester leaves and rejoins, "the 14 days must be consecutive" — [Play Console Help](https://support.google.com/googleplay/android-developer/answer/14151465?hl=en)
- The production-access application asks about the closed test (recruiting difficulty, tester engagement, feedback and how it was collected), the app (target audience, value proposition, expected first-year installs) and production readiness (changes made from testing); review "usually takes seven days or less, but can occasionally take longer", and Google may require more testing for fewer than 12 testers or insufficient engagement — [Play Console Help](https://support.google.com/googleplay/android-developer/answer/14151465?hl=en)
- Third-party write-ups say organisation accounts are exempt and that a personal account cannot simply be converted; developers also report rejections for "insufficient engagement" after 14 days (secondary sources) — [DEV Community](https://dev.to/tizoc_araujo_3cd9fb67191f/google-play-personal-account-vs-organization-account-does-the-12-tester-rule-apply-to-you-242n); [DEV Community](https://dev.to/tizoc_araujo_3cd9fb67191f/google-play-closed-testing-rejected-for-insufficient-engagement-what-that-actually-means-in-2026-ion)
- Foreground services (official page, fetched): apps targeting Android 14 (API 34)+ must declare each foreground service type on the Play Console App content page, with a description, the user impact if the task is deferred or interrupted, a video link showing the user triggering the feature, and a use case from a preset list or a custom one — [Play Console Help](https://support.google.com/googleplay/android-developer/answer/13392821?hl=en)
- The microphone type's listed use case is "Background Audio Access": "Capture audio input, for example, voice commands for virtual assistant without saving, voice recording"; the video must "Show the user initiate the microphone actively recording audio or receiving voice commands"; the service must be user-perceptible — [Play Console Help](https://support.google.com/googleplay/android-developer/answer/13392821?hl=en)
- Each declared type also needs its matching manifest permission (for microphone, FOREGROUND_SERVICE_MICROPHONE), and microphone access must wait until RECORD_AUDIO is granted at runtime — [Android developers](https://developer.android.com/develop/background-work/services/fgs/declare); [CleverTap vendor guide](https://developer.clevertap.com/docs/foreground_service_microphone-permission)
- A Play policy preview for 2026 still lists the microphone foreground-service type and removes geofencing as an approved use case effective 26 August 2026 (snippet) — [Play Console Help](https://support.google.com/googleplay/android-developer/answer/16965181?hl=en)

### Inferences
- Where the gap is NOT: "an app that turns a phone into an amp" (exists), "a megaphone app that sends input to a Bluetooth speaker" (exists, poorly reviewed), "wireless silent practice" (exists as USD 200–450 hardware).
- Where a gap plausibly IS, for Android specifically:
  1. A beginner-first, bass-first app. Existing Android apps are guitar-tone catalogues monetised by gear packs; only Fender Studio surfaced with a named bass amp, and none was found positioned at beginner bassists.
  2. A minimal-hardware promise: a single USB-C instrument cable or cheap adapter instead of a "USB audio interface", with a device/cable compatibility check built in. Tonebridge explicitly disclaims USB interfaces and Deplike assumes an interface.
  3. Honest latency handling: measuring the user's actual round trip on their phone and earphones, steering them to wired USB-C/3.5 mm output when Bluetooth is too slow, and treating Bluetooth as a "casual/low-tempo" mode with a clear warning. No app found does this.
  4. Stability on Galaxy devices, given Samsung's own pro-audio stack (SAPA/Soundcamp) is gone and reviews show device-specific breakage.
- The "Bluetooth at playable latency" part is not a gap waiting for an app; it is a platform limit that Boss, Positive Grid, Yamaha and Fender each solved with their own radio or dongle. An app-only product cannot honestly claim it unless the adjacent latency research shows a specific Galaxy + LE Audio path that measures well.
- Commercial expectation should be modest: third-party estimates put even the category leader's mobile revenue in the low thousands of USD per month, and a USD ~55 amPlug is a strong substitute. This fits a hobby/portfolio or free-with-optional-unlock app better than a subscription business.
- For Play publishing, a real-time monitoring app that should keep sounding with the screen off will need the microphone foreground-service declaration and a demo video; "live instrument monitoring" is not one of the example use cases quoted, so a custom use case description is likely needed. Budget at least two weeks for the 12-tester closed test plus about a week of review.

### Gaps
- No market-size, download-trend or revenue data from a paid intelligence source (Sensor Tower, Appfigures, Apptopia were gated). Tonebridge's install count was not retrievable.
- No data on how many Android users search for "bass amp" / "guitar amp" apps, and no Korea-specific demand data.
- Whether Play reviewers accept a "live instrument monitoring" custom use case for the microphone foreground-service type was not found in any source; whether a foreground service is needed at all depends on the app design (not needed if audio only runs while the activity is visible).
- The Play Console pages were read on 2026-12-03; no later 2026 change to the 12-tester rule was found, but only the official help page and secondary blogs were checked.
- Search log for "nothing found" claims in this note: AmpliTube Android Bluetooth statement; Deplike Bluetooth FAQ; Tonebridge Android latency/hardware; BIAS FX 2 Mobile Android; Samsung Soundcamp status; Fender Studio Android latency; BandLab Android monitoring; "Amp Rack" Oboe Android; mic-to-Bluetooth-speaker Android apps; aptX LL / LE Audio / Auracast instrument-monitoring products; budget 2.4 GHz headphone systems; Spark GO/NEO Bluetooth FAQ; Galaxy Buds live-monitoring measurements; amp-sim app market/downloads; Google Play closed testing and foreground-service policy; Korean price queries listed in section 3.
