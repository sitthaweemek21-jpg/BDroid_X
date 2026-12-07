[![GitHub All Releases](https://img.shields.io/github/downloads/sitthaweemek21-jpg/BDroid_X/total)](https://github.com/sitthaweemek21-jpg/BDroid_X/releases) [![GitHub Latest Release](https://img.shields.io/github/v/release/sitthaweemek21-jpg/BDroid_X)](https://github.com/sitthaweemek21-jpg/BDroid_X/releases/latest)

[ภาษาไทย](./README.md) | [English](./README.en.md) | [繁體中文](./README.zh-TW.md)

# BrownDust 2 Android Mod Manager

**เครื่องมือจัดการและติดตั้งม็อด BrownDust 2 บน Android พร้อมฟีเจอร์เพิ่มเติมและการปรับปรุงประสบการณ์ใช้งาน**

โปรเจกต์นี้เป็น Community Fork ที่พัฒนาต่อยอดจาก [Ark-Repoleved/BDroid_X](https://github.com/Ark-Repoleved/BDroid_X) โดยมุ่งเน้นการปรับปรุงหน้าจัดการม็อด (Catalog) ระบบตรวจสอบม็อด การแสดงสถานะการทำงาน และการรองรับหลายภาษา

**Repository ต้นฉบับ:** [Ark-Repoleved/BDroid_X](https://github.com/Ark-Repoleved/BDroid_X)

**Repository นี้:** [sitthaweemek21-jpg/BDroid_X](https://github.com/sitthaweemek21-jpg/BDroid_X)

---

## ✨ สิ่งที่พัฒนาเพิ่มเติมใน Fork นี้

### 🗂️ 1. Character Catalog

ปรับปรุงระบบ Catalog เพื่อให้การจัดการม็อดเป็นระเบียบและค้นหาได้สะดวกยิ่งขึ้น

- จัดกลุ่มม็อดตามตัวละครและชุด (Character / Costume)
- รองรับการแสดงผลแบบ Grid และ List
- มีระบบ Filter สำหรับกรองรายการม็อด
- รองรับการเรียงลำดับตามรายการใหม่ล่าสุด

### 🆕 2. Unlisted Mods

รองรับม็อดที่ไม่มีข้อมูลอยู่ใน Catalog

- แสดงม็อดที่ไม่พบรายการตรงกันใน Catalog เป็นการ์ดในรายการปกติ
- ใช้ชื่อสถานะ `New / Unlisted` เพื่อให้สังเกตได้ง่าย
- สามารถกรองเพื่อแสดงเฉพาะ Unlisted Mods ได้
- ไม่จำเป็นต้องแยกม็อดเหล่านี้ออกจากรายการปกติ

### ⚠️ 3. Invalid / Split Required

เพิ่มการจัดการม็อดที่ไม่สามารถใช้งานได้ตามปกติหรือจำเป็นต้องแยกไฟล์ก่อน

- เพิ่มกลุ่ม `Invalid / Split Required` ในหน้า Catalog
- แสดงรายการที่มีปัญหาไว้บริเวณท้าย Catalog
- สามารถเลือกและจัดการรายการในกลุ่มนี้ได้
- ช่วยให้ผู้ใช้แยกแยะม็อดที่ต้องตรวจสอบเพิ่มเติมได้ง่ายขึ้น

### 🌐 4. รองรับหลายภาษา

เพิ่มระบบ Localization เพื่อรองรับผู้ใช้จากหลายประเทศ

รองรับทั้งหมด 11 ภาษา:

- 🇹🇭 ภาษาไทย
- 🇬🇧 English
- 🇨🇳 简体中文
- 🇹🇼 繁體中文
- 🇯🇵 日本語
- 🇰🇷 한국어
- 🇪🇸 Español
- 🇫🇷 Français
- 🇩🇪 Deutsch
- 🇵🇹 Português
- 🇷🇺 Русский

มีตัวเลือกภาษาเมื่อเปิดแอปครั้งแรก และรองรับการเปลี่ยนภาษาภายหลัง

### 📊 5. Detailed Scan Progress

ปรับปรุงการแสดงสถานะระหว่างการตรวจสอบและสแกนม็อด

- แสดงข้อความอธิบายขั้นตอนการทำงานใต้แถบเปอร์เซ็นต์
- แจ้งสถานะของกระบวนการ เช่น Reading Mod Folder, Starting Resolver และ Matching Mods
- แจ้งเตือนเมื่อขั้นตอนใดใช้เวลานานผิดปกติ
- ช่วยให้ผู้ใช้ทราบว่าแอปกำลังทำงานอยู่ในขั้นตอนใด

### 📱 6. Mobile Viewer Improvements

ปรับปรุงหน้าต่าง Viewer ให้เหมาะกับการใช้งานบนมือถือ

- ย้าย Sidebar มาเป็น Bottom Sheet บริเวณด้านล่าง
- รองรับการลากเพื่อปรับขนาดหน้าต่าง
- เพิ่มปุ่มควบคุมการแสดงผลและการซูม
- ปรับตำแหน่งและพื้นที่แสดงผลให้เหมาะกับหน้าจอมือถือ

---

## 📥 ดาวน์โหลด

สามารถดาวน์โหลดเวอร์ชันล่าสุดได้จากหน้า GitHub Releases ของโปรเจกต์นี้

**[ดาวน์โหลด BDroid X Releases](https://github.com/sitthaweemek21-jpg/BDroid_X/releases)**

---

## 📖 คู่มือการใช้งาน

สำหรับวิธีการติดตั้ง การเตรียมไฟล์ม็อด การใช้งาน Shizuku และเครื่องมือพื้นฐานอื่น ๆ สามารถดูได้จากคู่มือของโปรเจกต์ต้นฉบับ:

**[Original BDroid X Documentation](https://github.com/Ark-Repoleved/BDroid_X)**

---

## 🙏 เครดิตและการให้เกียรติต้นฉบับ

โปรเจกต์นี้พัฒนาต่อยอดจาก **[BDroid X by Ark-Repoleved](https://github.com/Ark-Repoleved/BDroid_X)**

ขอขอบคุณผู้พัฒนาต้นฉบับสำหรับการสร้างโปรเจกต์พื้นฐาน ซึ่งทำให้สามารถนำมาต่อยอดและเพิ่มความสามารถใหม่ ๆ ได้

โปรเจกต์นี้ยังคงให้เครดิต ลิขสิทธิ์ และเงื่อนไข License ของผู้พัฒนาดั้งเดิมตามที่กำหนดไว้

โปรดตรวจสอบไฟล์ `LICENSE` ภายใน Repository สำหรับรายละเอียดเพิ่มเติม

---

## ⭐ เกี่ยวกับโปรเจกต์นี้

นี่เป็น Community Fork ที่พัฒนาอย่างอิสระ ไม่ใช่โปรเจกต์อย่างเป็นทางการจากผู้พัฒนาดั้งเดิม

เป้าหมายคือการปรับปรุงประสบการณ์ใช้งาน เพิ่มความสะดวกในการจัดการม็อด และขยายการรองรับผู้ใช้หลายภาษา

ขอบคุณทุกคนที่สนับสนุนและมีส่วนร่วมกับโปรเจกต์นี้
