# Meteor Dodge — Szablon gry na Androida + GitHub Actions

Minimalny szablon natywnej gry 2D na Androida (Kotlin + Canvas) gotowy do automatycznej kompilacji pliku `.apk` w chmurze przez GitHub Actions — bez instalowania Android Studio.

## Jak skompilować plik APK?

1. Utwórz nowe repozytorium na GitHubie (może być prywatne lub publiczne).
2. Wgraj wszystkie pliki z tego archiwum (wraz z ukrytym folderem `.github/workflows/build-apk.yml`) do głównego katalogu repozytorium.
3. Wejdź w zakładkę **Actions** na GitHubie — workflow **Build Android APK** uruchomi się automatycznie po wgraniu plików na gałąź `main` lub `master` (możesz go też uruchomić ręcznie przyciskiem **Run workflow**).
4. Po ok. 1–2 minutach kliknij zakończony build i w sekcji **Artifacts** pobierz paczkę `MeteorDodge-APK` (w środku znajdziesz gotowy `app-debug.apk`).
5. Prześlij plik `.apk` na telefon z Androidem i zainstaluj (wymaga zgody na instalację z nieznanych źródeł).
