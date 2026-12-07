[![GitHub All Releases](https://img.shields.io/github/downloads/sitthaweemek21-jpg/BDroid_X/total)](https://github.com/sitthaweemek21-jpg/BDroid_X/releases) [![GitHub Latest Release Downloads](https://img.shields.io/github/downloads/sitthaweemek21-jpg/BDroid_X/latest/total)](https://github.com/sitthaweemek21-jpg/BDroid_X/releases/latest)

[ภาษาไทย](./README.md) | [English](./README.en.md) | [繁體中文](./README.zh-TW.md)

# BrownDust 2 Android Mod Manager

**เครื่องมือจัดการและติดตั้งม็อด BrownDust 2 บน Android พร้อมฟีเจอร์เพิ่มเติม เพื่อให้การค้นหา คัดเลือก และจัดการม็อดสะดวกยิ่งขึ้น**

โปรเจกต์นี้เป็น Community Fork ที่พัฒนาต่อยอดจาก [Ark-Repoleved/BDroid_X](https://github.com/Ark-Repoleved/BDroid_X) โดยมุ่งเน้นการปรับปรุงระบบ Character Catalog การจัดการม็อดที่ไม่มีข้อมูลใน Catalog ระบบคัดกรองและเรียงลำดับ การรองรับหลายภาษา และการปรับปรุงส่วนติดต่อผู้ใช้

**Repository ต้นฉบับ:** [Ark-Repoleved/BDroid_X](https://github.com/Ark-Repoleved/BDroid_X)

**Repository นี้:** [sitthaweemek21-jpg/BDroid_X](https://github.com/sitthaweemek21-jpg/BDroid_X)

---

# ✨ ฟีเจอร์ที่พัฒนาเพิ่มเติม

## 🗂️ 1. Character Catalog

ปรับปรุงระบบ Catalog ให้สามารถจัดการม็อดตามตัวละครและชุดได้อย่างเป็นระเบียบ ช่วยให้ค้นหาและเลือกม็อดที่ต้องการได้ง่ายขึ้น

- จัดกลุ่มม็อดตามตัวละคร (Character)
- รองรับการแสดงผล 2 รูปแบบ ได้แก่ Grid และ List
- แสดงภาพตัวอย่างของชุดและม็อดแต่ละรายการ
- รองรับการเลือกม็อดแยกตามรายการ
- มี Checkbox สำหรับเลือกม็อดทั้งกลุ่มตัวละคร
- แสดงจำนวนรายการทั้งหมดและจำนวนรายการที่มีม็อด
- แสดงข้อมูล IDLE และ CUTSCENE ของแต่ละรายการ

<img width="1800" height="2785" alt="1000229820" src="https://github.com/user-attachments/assets/75f6f4dd-1588-4206-9404-72129f12e97c" />
<img width="1800" height="2783" alt="1000229821" src="https://github.com/user-attachments/assets/483263e6-2ce2-46f5-93bd-77667a1fc625" />




## 🔎 2. Advanced Filtering & Sorting

เพิ่มระบบกรองและเรียงลำดับรายการ เพื่อให้ผู้ใช้ค้นหาม็อดที่ต้องการได้รวดเร็วยิ่งขึ้น

**ตัวเลือกการกรอง (Filter)**

- All — แสดงรายการทั้งหมด
- IDLE + CUTSCENE — แสดงรายการที่มีทั้งสองประเภท
- IDLE only — แสดงเฉพาะ IDLE
- CUTSCENE only — แสดงเฉพาะ CUTSCENE
- Neither — แสดงรายการที่ไม่มีทั้งสองประเภท
- Only with mods — แสดงเฉพาะตัวละครที่มีม็อด
- Unlisted only — แสดงเฉพาะม็อดที่ไม่อยู่ใน Catalog
- Folder names — แสดงชื่อโฟลเดอร์ของม็อด

**ตัวเลือกการเรียงลำดับ (Sorting)**

- Name A-Z — เรียงตามชื่อ
- Newest costume (game) — เรียงตามชุดใหม่ล่าสุดภายในเกม
- Newest mod added to folder — เรียงตามม็อดที่เพิ่มเข้าโฟลเดอร์ล่าสุด

<img width="1800" height="2798" alt="1000229816" src="https://github.com/user-attachments/assets/b2b6cdcd-0229-47b3-b1c3-994ad1dafdb1" />


## 🆕 3. Unlisted Mods

รองรับม็อดที่ไม่มีข้อมูลตรงกับรายการใน Catalog โดยไม่จำเป็นต้องแยกออกจากรายการปกติ

- ตรวจสอบม็อดที่ไม่พบรายการตรงกันใน Catalog
- แสดงเป็นการ์ดในรายการปกติ พร้อมสถานะ New / Unlisted
- ใช้ชื่อไฟล์หรือ File ID เป็นข้อมูลระบุรายการ
- สามารถกรองเพื่อแสดงเฉพาะ Unlisted Mods ได้
- ช่วยให้ค้นพบและจัดการม็อดใหม่ที่ยังไม่มีข้อมูลใน Catalog ได้ง่ายขึ้น

## ⚠️ 4. Invalid / Split Required

เพิ่มกลุ่มสำหรับจัดการม็อดที่มีปัญหาด้านการตรวจสอบหรือจำเป็นต้องแยกไฟล์ก่อนใช้งาน

- เพิ่มกลุ่ม Invalid / Split Required ในหน้า Catalog
- แสดงรายการที่มีปัญหาไว้บริเวณท้าย Catalog
- สามารถเลือกและจัดการม็อดภายในกลุ่มได้
- แสดงชื่อม็อดและสถานะให้สังเกตได้ง่าย
- ช่วยแยกรายการที่ต้องตรวจสอบเพิ่มเติมออกจากรายการปกติ

## 🌐 5. Multilingual Support

เพิ่มระบบรองรับหลายภาษา เพื่อให้ผู้ใช้สามารถเลือกภาษาที่ต้องการได้

**รองรับ 11 ภาษา**

| ภาษา | Language |
|---|---|
| 🇹🇭 ไทย | Thai |
| 🇬🇧 อังกฤษ | English |
| 🇨🇳 จีนตัวย่อ | Simplified Chinese |
| 🇹🇼 จีนตัวเต็ม | Traditional Chinese |
| 🇯🇵 ญี่ปุ่น | Japanese |
| 🇰🇷 เกาหลี | Korean |
| 🇪🇸 สเปน | Spanish |
| 🇫🇷 ฝรั่งเศส | French |
| 🇩🇪 เยอรมัน | German |
| 🇵🇹 โปรตุเกส | Portuguese |
| 🇷🇺 รัสเซีย | Russian |

ความสามารถของระบบภาษา:

- เลือกภาษาได้เมื่อเปิดแอปครั้งแรก
- รองรับ System Default เพื่อใช้ภาษาตามการตั้งค่าของอุปกรณ์
- สามารถเปลี่ยนภาษาได้ภายหลังโดยไม่จำเป็นต้องติดตั้งแอปใหม่
- เพิ่มภาษาเพิ่มเติมในอนาคตได้ผ่านไฟล์ Localization

<img width="1800" height="2799" alt="1000229818" src="https://github.com/user-attachments/assets/d3aff3bf-f223-41c8-9ac3-f346ffedb013" />


## 📊 6. Detailed Scan Progress

ปรับปรุงการแสดงสถานะระหว่างการตรวจสอบและสแกนม็อด เพื่อให้ผู้ใช้ทราบว่าแอปกำลังดำเนินการในขั้นตอนใด

- แสดงข้อความสถานะใต้แถบเปอร์เซ็นต์
- แสดงรายละเอียดของแต่ละขั้นตอนการทำงาน
- แจ้งเตือนเมื่อขั้นตอนใดใช้เวลานานผิดปกติ
- ช่วยให้แยกแยะระหว่างการประมวลผลตามปกติกับการทำงานที่ล่าช้าได้ง่ายขึ้น

ตัวอย่างข้อความสถานะ:

- Reading mod folder...
- Starting resolver...
- Matching mods...

## 📱 7. Improved Viewer UI

ปรับปรุงส่วนติดต่อผู้ใช้ของ Viewer ให้เหมาะสมกับการใช้งานบนอุปกรณ์พกพา

- เปลี่ยน Sidebar เป็น Bottom Sheet บริเวณด้านล่าง
- รองรับการยุบและขยายหน้าต่างควบคุม
- ปรับการจัดเรียง Controls ให้เหมาะสมกับขนาดหน้าจอ
- ปรับตำแหน่งและพื้นที่แสดงผลให้เหมาะกับการดู Animation
- เพิ่มความสะดวกในการเข้าถึงตัวเลือกต่าง ๆ

## 🎨 8. Light Theme Improvements

ปรับปรุงพื้นหลังและการแสดงผลของ Light Theme ให้มีความสม่ำเสมอ

- ปรับสีพื้นหลังหลักเป็น `#E7E9EB`
- ปรับสีพื้นหลังให้สอดคล้องกันภายในแอป
- ปรับความกลมกลืนขององค์ประกอบส่วนติดต่อผู้ใช้

---

# 📸 Screenshots & UI Preview

ตัวอย่างหน้าจอและความสามารถที่เพิ่มเข้ามาใน Fork นี้

## Character Catalog — List View

แสดงรายการม็อดโดยแยกตามตัวละครและชุด พร้อมข้อมูลของแต่ละรายการ รองรับการเลือกม็อดและจัดการเป็นกลุ่ม

![Character Catalog List View](./docs/screenshots/catalog-list.jpg)

## Multilingual Support — Language Selection

หน้าต่างเลือกภาษาที่รองรับทั้งหมด 11 ภาษา พร้อมตัวเลือก System Default

![Language Selection](./docs/screenshots/language-selection.jpg)

## Catalog — Filtering & Sorting

แสดงตัวเลือกการกรองประเภทม็อดและการเรียงลำดับรายการ ช่วยให้ค้นหาและจัดการม็อดได้สะดวกยิ่งขึ้น

![Catalog Filtering and Sorting](./docs/screenshots/catalog-filter.jpg)

## Character Catalog — Grid View

แสดงม็อดในรูปแบบ Grid พร้อมภาพตัวอย่างของแต่ละชุด แยกตามตัวละคร ช่วยให้เลือกดูม็อดจากภาพได้ง่ายขึ้น

![Character Catalog Grid View](./docs/screenshots/catalog-grid.jpg)

---

# 📥 ดาวน์โหลด

สามารถดาวน์โหลดเวอร์ชันล่าสุดของ Fork นี้ได้จากหน้า GitHub Releases

**[ดาวน์โหลด BDroid X Releases](https://github.com/sitthaweemek21-jpg/BDroid_X/releases)**

ภายในหน้า Releases จะมีไฟล์สำหรับดาวน์โหลดตามเวอร์ชันที่เผยแพร่

---

# 📖 คู่มือการใช้งาน

สำหรับคู่มือพื้นฐานเกี่ยวกับการติดตั้งแอป การเตรียมไฟล์ม็อด การใช้งาน Shizuku การติดตั้งม็อด และเครื่องมืออื่น ๆ สามารถดูได้จากเอกสารของโปรเจกต์ต้นฉบับ

**[Original BDroid X Documentation](https://github.com/Ark-Repoleved/BDroid_X)**

---

# 🙏 เครดิตและการให้เกียรติต้นฉบับ

โปรเจกต์นี้พัฒนาต่อยอดจาก **[BDroid X](https://github.com/Ark-Repoleved/BDroid_X)** ซึ่งพัฒนาโดย **Ark-Repoleved**

ขอขอบคุณผู้พัฒนาต้นฉบับสำหรับการสร้างโปรเจกต์พื้นฐาน รวมถึงแนวคิดและผลงานที่ทำให้สามารถนำมาต่อยอดและพัฒนาความสามารถเพิ่มเติมได้

โปรเจกต์นี้ยังคงให้เครดิต ประกาศลิขสิทธิ์ และเงื่อนไข License ของผู้พัฒนาดั้งเดิมตามที่กำหนดไว้

นอกจากนี้ยังขอขอบคุณโปรเจกต์ Open Source อื่น ๆ ที่มีส่วนช่วยในการพัฒนา ได้แก่

- [browndust2-repacker-android](https://codeberg.org/kxdekxde/browndust2-repacker-android)
- [ReDustX](https://github.com/Jelosus2/ReDustX)
- [UnityPy](https://github.com/K0lb3/UnityPy)
- [astc-encoder](https://github.com/ARM-software/astc-encoder)

โปรดตรวจสอบไฟล์ `LICENSE` ภายใน Repository สำหรับรายละเอียดเกี่ยวกับลิขสิทธิ์และเงื่อนไขการใช้งาน

**ขอขอบคุณ Ark-Repoleved และผู้มีส่วนร่วมทุกคนในโปรเจกต์ต้นฉบับ**

---

# ❤️ สนับสนุนผู้พัฒนาดั้งเดิม

หากต้องการสนับสนุนผู้พัฒนาดั้งเดิมของโปรเจกต์ สามารถร่วมสนับสนุนได้ผ่าน Ko-fi

**[Support the Original Developer](https://ko-fi.com/issekisaji)**

---

# ⭐ Stars Over Time

ติดตามประวัติจำนวนดาวของ Repository นี้ได้ที่ Star History

<a href="https://www.star-history.com/?repos=sitthaweemek21-jpg%2FBDroid_X&type=date&legend=bottom-right">
 <picture>
   <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/chart?repos=sitthaweemek21-jpg/BDroid_X&type=date&theme=dark&legend=bottom-right" />
   <source media="(prefers-color-scheme: light)" srcset="https://api.star-history.com/chart?repos=sitthaweemek21-jpg/BDroid_X&type=date&legend=bottom-right" />
   <img alt="Star History Chart" src="https://api.star-history.com/chart?repos=sitthaweemek21-jpg/BDroid_X&type=date&legend=bottom-right" />
 </picture>
</a>

---

## เกี่ยวกับ Fork นี้

โปรเจกต์นี้เป็น Community Fork ที่พัฒนาอย่างอิสระ ไม่ใช่ผลิตภัณฑ์หรือ Release อย่างเป็นทางการจากผู้พัฒนาดั้งเดิม

จุดประสงค์ของการพัฒนาคือการต่อยอดความสามารถเดิม ปรับปรุงประสบการณ์การใช้งาน และเพิ่มความสะดวกในการจัดการม็อดสำหรับผู้ใช้ BrownDust 2

ขอบคุณทุกคนที่สนใจ ทดลองใช้งาน และสนับสนุนการพัฒนา BDroid X Fork นี้
