[![GitHub All Releases](https://img.shields.io/github/downloads/sitthaweemek21-jpg/BDroid_X/total)](https://github.com/sitthaweemek21-jpg/BDroid_X/releases) [![GitHub Latest Release Downloads](https://img.shields.io/github/downloads/sitthaweemek21-jpg/BDroid_X/latest/total)](https://github.com/sitthaweemek21-jpg/BDroid_X/releases/latest)

[ภาษาไทย](./README.md) | [English](./README.en.md) | [繁體中文](./README.zh-TW.md)

# BrownDust 2 Android Mod Manager

**A tool for managing and installing BrownDust 2 mods on Android, with additional features that make finding, selecting, and managing mods more convenient.**

This project is a community fork built on top of [Ark-Repoleved/BDroid_X](https://github.com/Ark-Repoleved/BDroid_X). It focuses on improving the Character Catalog, handling mods that have no entry in the Catalog, filtering and sorting, multilingual support, and the user interface.

**Original repository:** [Ark-Repoleved/BDroid_X](https://github.com/Ark-Repoleved/BDroid_X)

**This repository:** [sitthaweemek21-jpg/BDroid_X](https://github.com/sitthaweemek21-jpg/BDroid_X)

---

# 🙏 Credits and Acknowledgment of the Original Project

This project is built on top of **[BDroid X](https://github.com/Ark-Repoleved/BDroid_X)**, developed by **Ark-Repoleved**.

Many thanks to the original developer for creating the foundation of the project, along with the ideas and work that made it possible to build on it and add further capabilities.

This project continues to honor the original developer's credits, copyright notices, and license terms as specified.

We also thank the following open-source projects that contributed to development:

- [browndust2-repacker-android](https://codeberg.org/kxdekxde/browndust2-repacker-android)
- [ReDustX](https://github.com/Jelosus2/ReDustX)
- [UnityPy](https://github.com/K0lb3/UnityPy)
- [astc-encoder](https://github.com/ARM-software/astc-encoder)

Please see the `LICENSE` file in the repository for details on copyright and terms of use.

**Thank you to Ark-Repoleved and everyone who contributed to the original project.**

## 🤖 AI-Assisted Development

This project was developed with the help of AI tools:

- **Claude (Anthropic):** development assistance
- **ChatGPT (OpenAI):** development assistance

AI tools are credited as development assistants, while ownership of the project and final decisions remain with the main maintainer.

## ❤️ Support the Original Developer

If you would like to support the original developer, you can do so through Ko-fi.

**[Support the Original Developer](https://ko-fi.com/issekisaji)**

---

# ✨ Added Features

## 🗂️ 1. Character Catalog

An improved Catalog system that organizes mods by character and costume, making it easier to find and select the mods you want.

- Groups mods by character
- Supports two display modes: Grid and List
- Shows preview images for each costume and mod
- Supports selecting mods individually
- Includes a checkbox to select all mods for a character group
- Shows the total number of entries and the number of entries that have mods
- Shows IDLE and CUTSCENE information for each entry

<img width="1800" height="2785" alt="1000229820" src="https://github.com/user-attachments/assets/75f6f4dd-1588-4206-9404-72129f12e97c" />
<img width="1800" height="2783" alt="1000229821" src="https://github.com/user-attachments/assets/483263e6-2ce2-46f5-93bd-77667a1fc625" />

## 🔎 2. Advanced Filtering & Sorting

Adds filtering and sorting so you can find the mods you want more quickly.

**Filter options**

- All — show all entries
- IDLE + CUTSCENE — show entries that have both types
- IDLE only — show only IDLE
- CUTSCENE only — show only CUTSCENE
- Neither — show entries that have neither type
- Only with mods — show only characters that have mods
- Unlisted only — show only mods that are not in the Catalog
- Folder names — show the mods' folder names

**Sorting options**

- Name A-Z — sort by name
- Newest costume (game) — sort by the newest costume in the game
- Newest mod added to folder — sort by the most recently added mod in the folder

<img width="1800" height="2798" alt="1000229816" src="https://github.com/user-attachments/assets/b2b6cdcd-0229-47b3-b1c3-994ad1dafdb1" />

## 🆕 3. Unlisted Mods

Supports mods whose information doesn't match any entry in the Catalog, without having to separate them from the regular list.

- Detects mods that have no matching entry in the Catalog
- Shows them as cards in the regular list, marked with a New / Unlisted status
- Uses the file name or File ID to identify the entry
- Can be filtered to show only Unlisted Mods
- Makes it easier to discover and manage new mods that aren't in the Catalog yet

## ⚠️ 4. Invalid / Split Required

Adds a group for managing mods that have validation problems or need to be split into separate files before use.

- Adds an Invalid / Split Required group to the Catalog page
- Shows problem entries at the bottom of the Catalog
- Lets you select and manage mods within the group
- Displays mod names and statuses so they are easy to spot
- Separates entries that need further review from the regular list

## 🌐 5. Multilingual Support

Adds multilingual support so users can choose their preferred language.

**Supports 11 languages**

| Language | Native name |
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

Language system capabilities:

- Choose a language the first time you open the app
- Supports System Default, which follows the device's language setting
- Change the language later without reinstalling the app
- More languages can be added in the future through Localization files

<img width="1800" height="2799" alt="1000229818" src="https://github.com/user-attachments/assets/d3aff3bf-f223-41c8-9ac3-f346ffedb013" />

## 📊 6. Detailed Scan Progress

Improved status display while checking and scanning mods, so users can tell which step the app is currently working on.

- Shows a status message below the percentage bar
- Shows details for each step of the process
- Warns when a step is taking unusually long
- Makes it easier to tell normal processing apart from a stalled task

Example status messages:

- Reading mod folder...
- Starting resolver...
- Matching mods...

## 📱 7. Improved Viewer UI

Improved the Viewer's user interface to better suit mobile devices.

- Replaced the Sidebar with a Bottom Sheet at the bottom of the screen
- Supports collapsing and expanding the control panel
- Rearranged the Controls to fit the screen size
- Adjusted the position and display area to suit viewing animations
- Made the various options easier to reach

## 🎨 8. Light Theme Improvements

Improved the background and appearance of the Light Theme for greater consistency.

- Changed the main background color to `#E7E9EB`
- Made background colors consistent throughout the app
- Improved the visual harmony of the UI elements

---

# 📥 Download

You can download the latest version of this fork from the GitHub Releases page.

**[Download BDroid X Releases](https://github.com/sitthaweemek21-jpg/BDroid_X/releases)**

The Releases page has downloadable files for each published version.

---

# 📖 User Guide

For the basic guide to installing the app, preparing mod files, using Shizuku, installing mods, and other tools, please see the original project's documentation.

**[Original BDroid X Documentation](https://github.com/Ark-Repoleved/BDroid_X)**

---

# ⭐ Stars Over Time

You can follow this repository's star count history on Star History.

<a href="https://www.star-history.com/?repos=sitthaweemek21-jpg%2FBDroid_X&type=date&legend=bottom-right">
 <picture>
   <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/chart?repos=sitthaweemek21-jpg/BDroid_X&type=date&theme=dark&legend=bottom-right" />
   <source media="(prefers-color-scheme: light)" srcset="https://api.star-history.com/chart?repos=sitthaweemek21-jpg/BDroid_X&type=date&legend=bottom-right" />
   <img alt="Star History Chart" src="https://api.star-history.com/chart?repos=sitthaweemek21-jpg/BDroid_X&type=date&legend=bottom-right" />
 </picture>
</a>

---

## About This Fork

This project is an independently developed community fork. It is not an official product or release from the original developer.

The goal of development is to build on the original capabilities, improve the user experience, and make mod management more convenient for BrownDust 2 players.

Thank you to everyone who has shown interest, tried it out, and supported the development of this BDroid X fork.
