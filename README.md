[![GitHub All Releases](https://img.shields.io/github/downloads/sitthaweemek21-jpg/BDroid_X/total)](https://github.com/sitthaweemek21-jpg/BDroid_X/releases) [![GitHub release (latest by date)](https://img.shields.io/github/downloads/sitthaweemek21-jpg/BDroid_X/latest/total)](https://github.com/sitthaweemek21-jpg/BDroid_X/releases/latest)

[English](./README.md) | [繁體中文](./README.zh-TW.md) | [Upstream Usability Survey](https://github.com/Ark-Repoleved/bd2-android-mod-manager/discussions/5) | [Original Developer's Ko-fi](https://ko-fi.com/issekisaji)

# BrownDust 2 Android Mod Manager

**Manage and install your BrownDust 2 mods directly on your phone. No PC required.**

A community-maintained fork of **[Ark-Repoleved/BDroid_X](https://github.com/Ark-Repoleved/BDroid_X)**, featuring additional functionality, UI improvements, and localization.

**Original Repository:** [Ark-Repoleved/BDroid_X](https://github.com/Ark-Repoleved/BDroid_X)  
**This Fork:** [sitthaweemek21-jpg/BDroid_X](https://github.com/sitthaweemek21-jpg/BDroid_X)

---

## ✨ Key Features

### 🆕 Fork Enhancements

* **🗂️ Character Catalog:** Browse and manage mods organized by character and costume, with Grid/List views, filtering, and sorting by newest.
* **⚠️ Invalid / Split Required:** Displays invalid mods in a dedicated group at the bottom of the Catalog, making them easier to identify and manage.
* **📊 Detailed Scan Progress:** Displays step-by-step status messages below the progress bar and provides feedback when a processing stage takes longer than expected.
* **📱 Improved Viewer UI:** Redesigned viewer controls for a more convenient mobile experience.

### 🚧 Features In Development

* **🆕 Unlisted Mods:** Mods that are not found in the catalog will appear alongside regular mod entries as "New / Unlisted", with a dedicated filter to show only unlisted mods.
* **🌐 Multilingual Support:** Localization targeting 11 languages, including Thai, English, Simplified Chinese, Traditional Chinese, Japanese, Korean, Spanish, French, German, Portuguese, and Russian. Language selection and in-app translation integration are under development.

### 🛠️ Original Core Features

* **📱 PC-Free Operation:** Unpacks, converts textures (ASTC), and repacks mods entirely on your Android device.
* **🧠 Smart Mod Grouping:** Automatically scans your mod folder and groups mods by the game files they modify, helping prevent conflicts.
* **⚡ Batch Processing:** Select and install multiple mods from different groups in a single operation.
* **🔀 Shizuku Integration:** Move repacked files to the game directory with a single tap.
* **👀 Live Animation Preview:** Long-press any mod to preview its Spine animation before installing it.
* **🔧 Built-in Utilities:** Includes tools to merge texture atlases and unpack game bundles.

---

## 🚀 Getting Started

### Requirements

* Android 8 or higher.
* The latest official version of BrownDust 2 installed.
* [Shizuku](https://shizuku.rikka.app/) for one-tap file transfer (recommended, but mods can also be moved manually).

### Installation & Setup

1. **Download the App:** Download the latest `.apk` from [this fork's Releases page](https://github.com/sitthaweemek21-jpg/BDroid_X/releases) and install it.
2. **Select Mod Folder:**
   * Open the app.
   * Tap the **"Select Mod Source Folder"** button.
   * Navigate to the folder where you store your mods and tap **"Use this folder"**.
   > **💡 Recommendation:** For best results, create a dedicated folder (e.g., `.BD2_Mods`) in your phone's internal storage and place all your mod files there.

---

## 🛠️ How to Use

### 1. Prepare Your Mods (Important!)

For the app to recognize your mods, they must follow a specific structure. Each mod needs its own folder, and the filenames inside must **exactly match** the game's original asset names.

> **⚠️ Warning:** All filenames must be **lowercase** (e.g., `char000104.png`, not `Char000104.png`). Additionally, the image filename referenced inside the `.atlas` file must also be **lowercase**. Otherwise, the game might **crash**.

**Example Folder Structure:**

```text
📁 .BD2_Mods/
├── 📁 Lathel_DarkKnight_IDLE/
│   ├── 📄 char000104.skel      (or .json for the skeleton)
│   ├── 📄 char000104.atlas     (the atlas mapping file)
│   └── 🖼️ char000104.png       (the texture image)
│
└── 📁 Another_Mod/
    └── ... (other mod files)
```

### 2. Install Mods

<p align="center">
  <img src="https://raw.githubusercontent.com/Ark-Repoleved/bd2-android-mod-manager/main/guide_video.gif" width="250">
</p>

1. **Select Mods:** In the app, check the boxes for the mods you want to install.
2. **Start Repacking:** Tap the floating **Repack (✓)** button at the bottom right.
3. **Wait for Processing:** The app will automatically download the necessary original game files and repack your selected mods. A dialog will show the live progress.
4. **Move Files to Game Directory:**
   * Once complete, a new **`Shared`** folder containing all your modded game files will be saved to your phone's **`Download`** folder.
   * **With Shizuku (Recommended):** If [Shizuku](https://shizuku.rikka.app/) is running, a **"Move to Game Directory"** button will appear. Tap it to automatically move the files — this works even on Android 16+.
   * **Without Shizuku:** You can manually move the `Shared` folder into the game's cache directory using a third-party file manager, or copy the provided ADB command.
   * The destination path is: `/Android/data/com.neowizgames.game.browndust2/files/UnityCache/`.

---

## 🔧 Other Tools

### Spine Animation Preview

Not sure what a mod looks like in action?

1. Find the mod in the list.
2. **Long-press** on it.
3. A preview screen will open, playing the animation.

### Spine Atlas Merger (Troubleshooting Tool)

**Automated with manual fallback.**

The app automatically detects and merges mismatched textures during repacking, preventing most crashes. However, if a mod still displays incorrectly:

1. On the main screen, find the mod that is causing the crash. Select **only that mod**.
2. Tap the **"Merge Spine"** button.
3. The app will process the files. The originals will be backed up into a new `.old` subfolder.
4. Re-install the newly merged mod. The crash should be resolved.

### Standalone Bundle Unpacker

For users who want to extract original game files:

1. Make sure no mods are selected on the main screen.
2. Tap the floating **unarchive (📤)** icon.
3. Select the `__data` file you want to unpack.
4. The extracted contents will be saved to the **`Download/outputs`** folder.

---

## ❓ FAQ

* **Q: My mods aren't showing up?**
  * **A:** Double-check that you've selected the correct "Mod Source Folder" in the setup. Also, ensure your mods are in unzipped folders and follow the correct [folder structure](#1-prepare-your-mods-important).

* **Q: The game crashes after installing a mod.**
  * **A:** This is usually due to one of the following:
    1. **Texture Count Mismatch:** The mod's `.png` count differs from the original (the app usually fixes this automatically).
    2. **Incorrect Filenames:** All filenames must be **lowercase** (e.g., `char000104.png`). The image reference inside `.atlas` must also be lowercase.

    If the issue persists, try using the **"Merge Spine"** feature manually. If it still fails, the mod itself might be corrupted or incompatible.

* **Q: The installation failed. What should I do?**
  * **A:** Failures are usually caused by:
    1. Poor network connection (failed to download original files).
    2. Incorrect mod filenames.
    3. An unexpected repacking error.

    Check the error message in the dialog for clues.

* **Q: The in-game graphics are broken after installing a mod.**
  * **A:** This usually means the mod is incomplete or not compatible with the Android version. A complete character mod requires three files: `.png`, `.atlas`, and either `.skel` or `.json`.

---

## 🙏 Credits & Attribution

This project is a community-maintained fork of **[BDroid X](https://github.com/Ark-Repoleved/BDroid_X)**, originally developed by **Ark-Repoleved**.

The original project deserves full credit for its foundational code, design, and features. This fork builds upon that work by introducing additional functionality, interface improvements, and localization.

This project also relies on the following incredible open-source projects:

* **[browndust2-repacker-android](https://codeberg.org/kxdekxde/browndust2-repacker-android):** For the core repacking and texture compression techniques.
* **[ReDustX](https://github.com/Jelosus2/ReDustX):** For the `.json`-to-`.skel` conversion logic and CDN download methods.
* **[UnityPy](https://github.com/K0lb3/UnityPy):** For reading and modifying Unity game assets.
* **[astc-encoder](https://github.com/ARM-software/astc-encoder):** For the official ASTC texture encoder.

All original credits, copyright notices, and license terms are retained. Please refer to the original project and the included `LICENSE` file for further details.

**Thank you to Ark-Repoleved and all contributors to the original project.**

---

## ❤️ Support the Original Developer

If you find the original project useful and want to support its original developer, please consider [buying them a coffee on Ko-fi](https://ko-fi.com/issekisaji).

Every contribution is greatly appreciated!

---

## ⭐ Stars Over Time

<a href="https://www.star-history.com/?repos=sitthaweemek21-jpg%2FBDroid_X&type=date&legend=bottom-right">
 <picture>
   <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/chart?repos=sitthaweemek21-jpg/BDroid_X&type=date&theme=dark&legend=bottom-right" />
   <source media="(prefers-color-scheme: light)" srcset="https://api.star-history.com/chart?repos=sitthaweemek21-jpg/BDroid_X&type=date&legend=bottom-right" />
   <img alt="Star History Chart" src="https://api.star-history.com/chart?repos=sitthaweemek21-jpg/BDroid_X&type=date&legend=bottom-right" />
 </picture>
</a>

---

*This is an independent community fork and is not an official release of the original project.*
