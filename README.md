# WorldGuard-Port (Fabric 1.20.1)

WorldGuard สำหรับเซิร์ฟเวอร์ **Minecraft 1.20.1 / Fabric** ป้องกันพื้นที่ด้วย region และ flag แบบ WorldGuard บน Bukkit
ทำงานฝั่งเซิร์ฟเวอร์ ผู้เล่นไม่ต้องลงม็อดนี้

WorldGuard for **Minecraft 1.20.1 on Fabric**, downported from the 1.21.1 *WorldGuard (Ported)* mod. Server-side only.

---

## เครดิต / Credits

งานนี้ต่อยอดจากงานของคนอื่นทั้งหมด:

| ส่วน | เจ้าของ | ลิงก์ |
|---|---|---|
| **WorldGuard** (ตัวแกน `worldguard-core`) | EngineHub (sk89q และทีม) | https://github.com/EngineHub/WorldGuard |
| **WorldEdit** (ต้องลงคู่กัน) | EngineHub | https://github.com/EngineHub/WorldEdit |
| **WorldGuard (Ported)** สำหรับ Fabric/NeoForge 1.21.1 ซึ่งเป็น**ฐานโค้ดของรีโปนี้** | **Le_Espii (Espii)** | https://www.curseforge.com/minecraft/mc-mods/worldguard-ported · https://github.com/le-espii/wordguard-ported · https://www.patreon.com/cw/Le_Espii |

โค้ดส่วนใหญ่ในรีโปนี้ (ตัวเชื่อมกับ Minecraft, mixin, คำสั่ง, ระบบภาษา) มาจาก WorldGuard (Ported) ของ Espii
ฐานที่ใช้คือ commit `b3ac217` ("Initial commit") ของ `le-espii/wordguard-ported` เวอร์ชัน `1.21.1-1.5.0`
รีโปนี้เป็นการ **downport** ไป 1.20.1 พร้อมแก้บั๊กและเพิ่มภาษาไทย ถ้าชอบม็อดนี้ ไปสนับสนุนผู้พอร์ตต้นฉบับได้ที่ลิงก์ข้างบน

Most of the code here (Minecraft glue, mixins, commands, language system) is Espii's *WorldGuard (Ported)*, base commit `b3ac217` of `le-espii/wordguard-ported`, version `1.21.1-1.5.0`. This repository downports it to 1.20.1, fixes bugs and adds Thai.

---

## เวอร์ชัน / Versions

| | ต้นฉบับ (Espii) | รีโปนี้ |
|---|---|---|
| เวอร์ชันม็อด | `1.21.1-1.5.0` | **`1.20.1-1.6.0`** |
| Minecraft | 1.21.1 | **1.20.1** |
| Loader | Fabric + NeoForge | **Fabric เท่านั้น** (Loader ≥ 0.15.11, ทดสอบกับ 0.20.1) |
| Fabric API | 0.102.0+1.21.1 | **0.92.2+1.20.1** |
| WorldEdit | 7.3.8 | **7.2.15** (`worldedit-mod-7.2.15.jar`) |
| worldguard-core | 7.0.12 | **7.0.9** (รุ่นที่เข้ากับ WorldEdit 7.2.x) |
| Java | 21 | **17** |

## ติดตั้ง / Install

ใส่ 3 ไฟล์นี้ในโฟลเดอร์ `mods/` ของเซิร์ฟเวอร์:

1. ม็อดนี้ **เลือก 1 ไฟล์**: `WorldGuard-Port-TH.jar` (ข้อความภาษาไทย) หรือ `WorldGuard-Port-ENG.jar` (ภาษาอังกฤษ) จากหน้า Releases
2. `worldedit-mod-7.2.15.jar`
3. Fabric API สำหรับ 1.20.1

ชื่อโลกหลักในคำสั่งคือ `world` เช่น `/rg flag -w world __global__ pvp deny`

---

## สิ่งที่ทำ / Changes from the 1.21.1 port

### Downport ไป 1.20.1
- รวมเป็นโปรเจกต์ Fabric เดียว ตัด NeoForge ออก (ต้นฉบับแยก `common` / `fabric` / `neoforge`)
- ปรับ dependency ตามตารางข้างบน, Java 17, mixin `compatibilityLevel` เป็น `JAVA_17`
- ตัดส่วนที่มีแค่ใน 1.21: บล็อกทองแดงรุ่นใหม่ (bulb/door/grate/trapdoor), Crafter, flag `wind-charge-burst`, ค่า config `block-windcharge-explosions` และ `disable-soil-moisture-change`
- flag `frosted-ice-form` ใช้ `FrostWalkerEnchantment` ของ 1.20.1 แทน `ReplaceDisk` (`FrostWalkerMixin`)
- ปรับ mixin ของ `Commands.performCommand` ที่ใน 1.20.1 คืนค่า `int`
- ปรับ API อื่นๆ: `MobEffectInstance.getEffect()`, `Team` แทน `PlayerTeam`, `Vector3.at(...)`

### แก้บั๊ก
- **เซิร์ฟ crash ตอนเปิด** (`NoClassDefFoundError: org/flywaydb/...`): ไฟล์ม็อดไม่ได้รวม Flyway ที่ `worldguard-core` ต้องใช้ ตอนนี้รวมแล้ว
- **เซิร์ฟค้างหลัง `/stop`**: thread `WorldGuard Region I/O` ไม่ถูกหยุด (เพิ่ม `ModRegionContainer.shutdown()` แบบเดียวกับ Bukkit) และ timer ของ WorldEdit 7.2.15 (`FutureProgressListener`) ที่ไม่มีใครหยุด (หยุดหลังเซิร์ฟปิดเสร็จ เฉพาะ dedicated server)
- **การกันพื้นที่ใช้ข้อมูลค้าง**: cache การค้นหา region ไม่เคยถูกล้าง ทำให้เพิ่ม/ลบสมาชิก เปลี่ยน flag หรือโหลด region ใหม่แล้วไม่มีผลกับจุดที่เคยเช็ค และกินแรมไปเรื่อยๆ ตอนนี้ล้างทุก 2 tick เหมือน Bukkit
- **เซิร์ฟ crash ตามลำดับโหลดม็อด** ("Currently invalid"): WorldGuard เริ่มก่อน WorldEdit พร้อม ตอนนี้ใช้ event phase ให้ WorldGuard เริ่มหลังและหยุดก่อน WorldEdit เสมอ
- **log รก**: ความผิดพลาดปกติของผู้ใช้ (เช่น "ไม่พบ region") ไม่ถูกบันทึกเป็น ERROR พร้อม stack trace อีกแล้ว

### ภาษา (1.6.0)
- build ออกมา 2 ไฟล์: `WorldGuard-Port-TH.jar` แสดงไทยกับผู้เล่นทุกคน, `WorldGuard-Port-ENG.jar` แสดงอังกฤษกับทุกคน ไม่ขึ้นกับภาษาที่ตั้งในเกม
- เหลือแค่ไทยกับอังกฤษ (ตัดภาษาสเปน/โปรตุเกสของต้นฉบับออก)
- รุ่น TH แปลข้อความที่ใช้บ่อยของ `worldguard-core` (ผลคำสั่ง `/rg` เช่น สร้าง/เพิ่มสมาชิก/region info) ข้อความที่ยังไม่อยู่ในตาราง `lang/core_th_th.json` เป็นอังกฤษตามเดิม และข้อความของ core ที่ขึ้นในคอนโซลยังเป็นอังกฤษ

### Flag (1.6.0)
- การเช็ค flag ทำตาม WorldGuard 7.0.9 บน Bukkit: เปิดหีบ, ใช้ประตู/ปุ่ม, นอนเตียง, ขี่, ตีสัตว์, ทุบภาพ/กรอบ ฯลฯ **คนนอกทำไม่ได้โดยปริยาย** สมาชิกทำได้ ตั้ง flag เป็น `allow` เพื่อเปิดให้คนนอก หรือ `deny` เพื่อห้ามทุกคน
- `block-break allow` / `block-place allow` ให้คนนอกทุบ/วางได้จริงแล้ว
- piston นอกเขตดัน/ดึงบล็อกเข้าออกเขตคนอื่นไม่ได้
- เพิ่ม flag ที่เคยไม่มีผล: `exp-drops`, `firework-damage`, `enderdragon-block-damage`, `lava-fire`, `coral-fade`, `frosted-ice-melt`, `use-dripleaf`, `enderpearl`, `chorus-fruit-teleport`, `potion-splash`, `send-chat`, `receive-chat`
- tab-complete ค่าของ flag ถูกต้องขึ้น (`weather-lock` ใช้ `thunder_storm`, `time-lock` เป็นตัวเลข tick, ใช้กับ `-w <world>` ได้)
- ตารางว่า flag ไหนเช็คที่ไหนด้วยกฎอะไร: [docs/flags.md](docs/flags.md)

### Debug flag
- `/wg flagdebug on|off` (สิทธิ์ `worldguard.flagdebug`) หรือเปิดตั้งแต่เริ่มด้วย `-Dworldguard.flagDebug=true`
- ทุกการตัดสินจะ log แบบ `[FlagDebug] Steve USE_CONTAINER @ world 1,64,-2 regions=[home] build=DENY flag=none -> DENY (build-deny)`
- ตอนพัฒนา `-Dworldguard.lang=th_th` เลือกภาษาให้ `runServer` และ `-Dworldguard.logUntranslated=true` log ข้อความ core ที่ยังไม่ได้แปล

### สำหรับนักพัฒนา
- `-Dworldguard.mixinAudit=true` บังคับโหลดทุก mixin ตอนเซิร์ฟเปิด (เปิดไว้ใน `runServer`)
- Carpet อยู่ใน `modLocalRuntime` สำหรับทดสอบด้วยผู้เล่นปลอมเท่านั้น ไม่ได้รวมในไฟล์ม็อด

---

## ทดสอบแล้ว / Tested

- เซิร์ฟ Fabric 1.20.1 จริง (Loader 0.20.1, Java 17) กับม็อด 171 ตัวของเซิร์ฟเวอร์จริง: เปิด, ใช้คำสั่ง `rg`, ปิด และ process จบเอง
- ทดสอบด้วยผู้เล่นปลอม (Carpet) ในพื้นที่ cuboid:
  - นอกพื้นที่: ทุบได้
  - ในพื้นที่ คนนอก: ทุบไม่ได้
  - สมาชิก: ทุบได้
  - ลบสมาชิกแล้ว: ทุบไม่ได้
  - `block-break allow` / `deny`: ได้ผลตามที่ตั้ง
  - OP: ข้ามการป้องกัน (ปิดได้ด้วย `/rg bypass`)

ยังไม่ได้ทดสอบ: ข้อความภาษาไทยกับ client จริง, การวางบล็อก, flag อื่นนอกจาก `block-break` / `pvp`

**1.6.0:** กฎ flag ผ่าน unit test (`.\gradlew.bat test`) และชื่อ method ที่ mixin ใหม่ทุกตัวไปเกาะตรวจกับ Minecraft 1.20.1 แล้ว แต่ **ยังไม่ได้เปิดเซิร์ฟทดสอบ** mixin ใหม่และพฤติกรรมในเกมของรุ่นนี้

## ข้อควรรู้ / Notes

- OP ข้ามการป้องกันได้เสมอ (เหมือน WorldGuard บน Bukkit) ใช้ `/rg bypass` เพื่อทดสอบแบบผู้เล่นทั่วไป
- ตั้ง `block-break deny` ใน region แล้ว **สมาชิกก็ทุบไม่ได้** ถ้าแค่อยากกันคนนอก ให้เพิ่มสมาชิกโดยไม่ต้องตั้ง flag นี้
- ตอนเปิดเซิร์ฟจะมีคำเตือน `Failed to initialize SQLite profile cache` ไม่มีผลกับการป้องกัน (แค่จำชื่อผู้เล่นไว้ในแรม)

## Build

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-17"
.\gradlew.bat build
```

ไฟล์ออกที่ `build/libs/WorldGuard-Port-TH.jar` และ `build/libs/WorldGuard-Port-ENG.jar` (`.\gradlew.bat test` รัน unit test)

ออก release: push tag แล้ว GitHub Actions จะ build และแนบทั้ง 2 ไฟล์ให้

```powershell
git tag v1.20.1-1.6.0
git push origin v1.20.1-1.6.0
```

## License

- รีโปนี้เผยแพร่ภายใต้ **GPL-3.0** (ดู [LICENSE](LICENSE)) ตรงกับที่หน้า CurseForge ของ WorldGuard (Ported) ระบุ
- `worldguard-core` เป็นของ EngineHub ภายใต้ LGPL-3.0 และ WorldEdit เป็นของ EngineHub
- ลิขสิทธิ์ของโค้ดส่วนพอร์ตเป็นของ Le_Espii (Espii) ส่วนที่แก้ในรีโปนี้อยู่ใน commit history
