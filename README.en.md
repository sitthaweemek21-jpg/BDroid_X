[![GitHub All Releases](https://img.shields.io/github/downloads/sitthaweemek21-jpg/BDroid_X/total)](https://github.com/sitthaweemek21-jpg/BDroid_X/releases) [![GitHub Latest Release Downloads](https://img.shields.io/github/downloads/sitthaweemek21-jpg/BDroid_X/latest/total)](https://github.com/sitthaweemek21-jpg/BDroid_X/releases/latest)

[ภาษาไทย](./README.md) | [English](./README.en.md) | [繁體中文](./README.zh-TW.md)

# BrownDust 2 Android Mod Manager

**Manage and install BrownDust 2 mods directly on your Android device, with additional features designed to make browsing, selecting, and managing mods easier.**

This project is a community-maintained fork of [Ark-Repoleved/BDroid_X](https://github.com/Ark-Repoleved/BDroid_X), focusing on improving the Character Catalog, handling mods that are not listed in the catalog, providing advanced filtering and sorting options, supporting multiple languages, and enhancing the user interface.

**Original Repository:** [Ark-Repoleved/BDroid_X](https://github.com/Ark-Repoleved/BDroid_X)

**This Fork:** [sitthaweemek21-jpg/BDroid_X](https://github.com/sitthaweemek21-jpg/BDroid_X)

---

# ✨ Fork Enhancements

## 🗂️ 1. Character Catalog

An improved catalog system that organizes mods by character and costume, making it easier to browse, find, and manage your mods.

- Organizes mods by character.
- Supports two display modes: Grid and List.
- Displays preview images for individual costumes and mods.
- Allows individual mod selection.
- Supports group selection through character-level checkboxes.
- Displays the total number of items and the number of items with available mods.
- Shows IDLE and CUTSCENE information for individual entries.

<img width="1800" height="2785" alt="1000229820" src="https://github.com/user-attachments/assets/a818ef3f-c630-4560-a7ba-f706d71bae3d" />
<img width="1800" height="2783" alt="1000229821" src="https://github.com/user-attachments/assets/32f014f9-7c1c-43fa-ad22-bc2ccb601df5" />


## 🔎 2. Advanced Filtering & Sorting

Additional filtering and sorting options help users find and manage mods more efficiently.

**Filtering Options**

- All — Display all entries.
- IDLE + CUTSCENE — Show entries that have both types.
- IDLE only — Show entries with IDLE only.
- CUTSCENE only — Show entries with CUTSCENE only.
- Neither — Show entries without either type.
- Only with mods — Display only characters that have available mods.
- Unlisted only — Display only mods that are not listed in the catalog.
- Folder names — Display mod folder names.

**Sorting Options**

- Name A-Z — Sort entries alphabetically.
- Newest costume (game) — Sort by the newest costume released in the game.
- Newest mod added to folder — Sort by the most recently added mod folder.

<img width="1800" height="2798" alt="1000229816" src="https://github.com/user-attachments/assets/2c393df9-d4e1-4501-8c1c-35ae6a9ab0b2" />


## 🆕 3. Unlisted Mods

Support for mods that do not have a matching entry in the Character Catalog, without requiring them to be separated from the regular list.

- Detects mods that do not match any existing catalog entry.
- Displays them as cards in the regular list with a `New / Unlisted` status.
- Uses filenames or File IDs to identify individual entries.
- Provides a dedicated filter to display Unlisted Mods only.
- Makes it easier to discover and manage mods that are not yet included in the catalog.

## ⚠️ 4. Invalid / Split Required

A dedicated group for managing mods that fail validation or require file splitting before they can be used.

- Adds an `Invalid / Split Required` group at the bottom of the Character Catalog.
- Displays problematic entries separately from regular catalog entries.
- Allows users to select and manage entries within the group.
- Displays mod names and their status for easier identification.
- Makes it easier to identify mods that require additional attention.

## 🌐 5. Multilingual Support

A localization system that allows users to choose their preferred language.

**Supports 11 Languages**

| Language | Native Name |
|---|---|
| 🇹🇭 Thai | ไทย |
| 🇬🇧 English | English |
| 🇨🇳 Simplified Chinese | 简体中文 |
| 🇹🇼 Traditional Chinese | 繁體中文 |
| 🇯🇵 Japanese | 日本語 |
| 🇰🇷 Korean | 한국어 |
| 🇪🇸 Spanish | Español |
| 🇫🇷 French | Français |
| 🇩🇪 German | Deutsch |
| 🇵🇹 Portuguese | Português |
| 🇷🇺 Russian | Русский |

Language features:

- Choose a language when launching the app for the first time.
- Supports System Default to follow the device's language settings.
- Change the language later without reinstalling the app.
- Additional languages can be added through localization files.

<img width="1800" height="2799" alt="1000229818" src="https://github.com/user-attachments/assets/c1b40d69-d0a2-4d7f-8c9b-26e592ae9c25" />


## 📊 6. Detailed Scan Progress

Improved progress reporting during mod scanning and processing, helping users understand what the app is currently doing.

- Displays status messages below the progress bar.
- Provides descriptions of individual processing stages.
- Provides feedback when a processing stage takes longer than expected.
- Helps users distinguish normal processing from potentially delayed operations.

Example status messages:

- Reading mod folder...
- Starting resolver...
- Matching mods...

## 📱 7. Improved Viewer UI

Redesigned the Viewer interface to provide a more convenient experience on mobile devices.

- Replaces the traditional Sidebar with a Bottom Sheet at the bottom of the screen.
- Supports collapsing and expanding the control panel.
- Automatically arranges controls to better fit different screen sizes.
- Improves the available viewing area for animations.
- Makes viewer options easier to access.

## 🎨 8. Light Theme Improvements

Improved the background and visual consistency of the Light Theme.

- Sets the main background color to `#E7E9EB`.
- Applies consistent background colors throughout the app.
- Improves the overall visual consistency of UI elements.

---

# 📸 Screenshots & UI Preview

Explore screenshots showcasing the interface and additional features introduced in this fork.

## Character Catalog — List View

Browse mods organized by character and costume in a structured list layout. Individual mods can be selected and managed through character groups.

![Character Catalog List View](./docs/screenshots/catalog-list.jpg)

## Multilingual Support — Language Selection

Choose from 11 supported languages, with an additional System Default option.

![Language Selection](./docs/screenshots/language-selection.jpg)

## Catalog — Filtering & Sorting

Filter mod entries by type and availability, and sort them using different criteria to find the mods you need more easily.

![Catalog Filtering and Sorting](./docs/screenshots/catalog-filter.jpg)

## Character Catalog — Grid View

Browse mods visually using preview cards organized by character, making it easier to identify and select individual costumes.

![Character Catalog Grid View](./docs/screenshots/catalog-grid.jpg)

---

# 📥 Downloads

Download the latest version of this fork from the GitHub Releases page.

**[Download BDroid X Releases](https://github.com/sitthaweemek21-jpg/BDroid_X/releases)**

Available downloads and version information can be found on the Releases page.

---

# 📖 Documentation

For general instructions covering app installation, mod preparation, Shizuku integration, mod installation, and other core utilities, please refer to the original project's documentation.

**[Original BDroid X Documentation](https://github.com/Ark-Repoleved/BDroid_X)**

---

# 🙏 Credits & Attribution

This project is based on **[BDroid X](https://github.com/Ark-Repoleved/BDroid_X)**, originally developed by **Ark-Repoleved**.

Special thanks to the original developer for creating the foundational project, including the concepts and implementation that made further improvements and additional features possible.

All original credits, copyright notices, and license terms are retained in accordance with the original project.

We would also like to acknowledge the following open-source projects that contributed to the development:

- [browndust2-repacker-android](https://codeberg.org/kxdekxde/browndust2-repacker-android)
- [ReDustX](https://github.com/Jelosus2/ReDustX)
- [UnityPy](https://github.com/K0lb3/UnityPy)
- [astc-encoder](https://github.com/ARM-software/astc-encoder)

Please refer to the `LICENSE` file in this repository for additional copyright and licensing information.

**Special thanks to Ark-Repoleved and everyone who contributed to the original project.**

---

# ❤️ Support the Original Developer

If you would like to support the original developer of this project, consider making a contribution through Ko-fi.

**[Support the Original Developer](https://ko-fi.com/issekisaji)**

---

# ⭐ Stars Over Time

Track the star history of this repository using Star History.

<a href="https://www.star-history.com/?repos=sitthaweemek21-jpg%2FBDroid_X&type=date&legend=bottom-right">
 <picture>
   <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/chart?repos=sitthaweemek21-jpg/BDroid_X&type=date&theme=dark&legend=bottom-right" />
   <source media="(prefers-color-scheme: light)" srcset="https://api.star-history.com/chart?repos=sitthaweemek21-jpg/BDroid_X&type=date&legend=bottom-right" />
   <img alt="Star History Chart" src="https://api.star-history.com/chart?repos=sitthaweemek21-jpg/BDroid_X&type=date&legend=bottom-right" />
 </picture>
</a>

---

## About This Fork

This is an independently maintained community fork and is not an official project or release from the original developer.

The goal is to build upon the original project, improve the user experience, and provide additional tools for managing BrownDust 2 mods.

Thank you to everyone who takes an interest in this project, tries it out, and supports its development.
