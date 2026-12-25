# AirPlay na telewizor / AirPlay for Android TV

![Ekran oczekiwania](docs/ekran.png)

**PL** – Odbiornik AirPlay na telewizory z Android TV / Google TV, w wyglądzie zbliżonym do macOS. Klonuje ekran Maca, sam otwiera się po połączeniu i wraca do poprzedniej aplikacji po rozłączeniu.

- Android 9 lub nowszy, 32-bitowy ARM (`armeabi-v7a`), czyli większość telewizorów.
- Sprawdzone: klonowanie ekranu z Maca z dźwiękiem na Philipsie 55OLED718 (Android 14). Na Sony KD-55XD7005 (Android 9) odbiornik działa i jest widoczny w sieci, samo klonowanie nie było tam jeszcze próbowane. iPhone niesprawdzony.
- Filmy z zabezpieczeniem DRM (Netflix, Apple TV+) nie przejdą przez AirPlay.

Instalacja: pobierz `AirPlay.apk` z [wydań](../../releases/latest), potem:

```bash
adb install -r AirPlay.apk
adb shell appops set com.mihir.airplay SYSTEM_ALERT_WINDOW allow
```

Drugie polecenie pozwala odbiornikowi otwierać się samemu.

**EN** – AirPlay receiver for Android TV / Google TV with a macOS-like interface. Mirrors a Mac's screen, opens by itself on connection and returns to the previous app afterwards. Android 9+, 32-bit ARM. Tested with Mac mirroring on a Philips 55OLED718; iPhone untested. DRM-protected video does not play over AirPlay.

## Pochodzenie i licencja / Origin and licence

Zmodyfikowana wersja (grudzień 2026) programu [jqssun/android-airplay-server](https://github.com/jqssun/android-airplay-server) 0.0.36, opartego na [UxPlay](https://github.com/FDH2/UxPlay). Licencja **GPL-3.0**, jak w oryginale. Opis oryginału: [README-upstream.md](README-upstream.md).

A modified version (December 2026) of the project above, under **GPL-3.0**.

Zmiany / Changes: nowe ekrany (`ui/Home.kt`, `ui/Mac.kt`), nazwa nadawcy (`service/SenderName.kt`), automatyczne otwieranie i powrót, język polski, pakiet `com.mihir.airplay`, tylko `armeabi-v7a`. Biblioteki w `app/src/main/jniLibs` pochodzą bez zmian z oficjalnego APK 0.0.36; ich źródła to `app/src/main/cpp` i podmoduły gita.

Budowanie / Build: JDK 17, `platforms;android-37.0`, `build-tools;37.0.0`, plik `local.properties` (`sdk.dir`, `storeFile`, `storePassword`, `keyAlias`, `keyPassword`), potem `./gradlew assembleRelease`.

Tapety / Wallpapers (Wikimedia Commons):
- `1.jpg` Crepuscular rays at Sunset near Waterberg Plateau: Alchemist-hp (www.pse-mendelejew.de), FAL. https://commons.wikimedia.org/wiki/File:Crepuscular_rays_at_Sunset_near_Waterberg_Plateau.jpg
- `2.jpg` Granite boulder formations near the Monsanto Castle at sunrise, Aldeia de Monsanto, Portugal (2) julesvernex2-3: Jules Verne Times Two, CC BY-SA 4.0. https://commons.wikimedia.org/wiki/File:Granite_boulder_formations_near_the_Monsanto_Castle_at_sunrise%2C_Aldeia_de_Monsanto%2C_Portugal_%282%29_julesvernex2-3.jpg
- `3.jpg` Hydrangea macrophylla in front of Seongsan Ilchulbong volcano at blue hour in Jeju Island South Korea: Basile Morin, CC BY-SA 4.0. https://commons.wikimedia.org/wiki/File:Hydrangea_macrophylla_in_front_of_Seongsan_Ilchulbong_volcano_at_blue_hour_in_Jeju_Island_South_Korea.jpg
- `4.jpg` Amanecer en el lago Titicaca, Puno, Perú, 2015-08-01, DD 01: Diego Delso, CC BY-SA 4.0. https://commons.wikimedia.org/wiki/File:Amanecer_en_el_lago_Titicaca%2C_Puno%2C_Per%C3%BA%2C_2015-08-01%2C_DD_01.JPG
- `5.jpg` Dwellings and pirogues on the Mekong bank of Don Det Laos at sunrise with pink clouds: Basile Morin, CC BY-SA 4.0. https://commons.wikimedia.org/wiki/File:Dwellings_and_pirogues_on_the_Mekong_bank_of_Don_Det_Laos_at_sunrise_with_pink_clouds.jpg

Czcionka / Font: Inter (SIL OFL 1.1). AirPlay to znak towarowy Apple; projekt nie jest z Apple związany. / AirPlay is a trademark of Apple; this project is not affiliated with Apple.
