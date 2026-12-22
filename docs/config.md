# config.yml

ไฟล์หลักอยู่ที่ `config/worldguard/config.yml` ใช้กับทุกโลก ถ้าไฟล์ยังไม่มีหรือว่างอยู่ mod จะเขียนทุกตัวเลือกพร้อมค่าเริ่มต้นให้ตอนเปิดเซิร์ฟเวอร์ (1.6.3) ไฟล์ที่มีเนื้อหาแล้วจะไม่ถูกแก้
ตั้งค่าเฉพาะโลกได้ใน `config/worldguard/worlds/<โลก>/config.yml` ใช้ชื่อตัวเลือกเดียวกัน แก้แล้วสั่ง `/wg reload`

รายการบล็อกใช้ id เช่น `[minecraft:stone, minecraft:oak_planks]`

## build-permission-nodes

เมื่อ `enable: true` ผู้เล่นต้องมี permission สำหรับทุกอย่างที่ทำ ทั้งในและนอก region:

| การกระทำ | permission |
|---|---|
| วาง / ทุบ / ใช้บล็อก | `worldguard.build.block.<place\|remove\|interact>.<บล็อก>` |
| วาง / ทำลาย / ใช้ / ตีเอนทิตี | `worldguard.build.entity.<place\|remove\|interact\|damage>.<เอนทิตี>` |
| ใช้ไอเทมที่ไม่ใช่บล็อก | `worldguard.build.item.use.<ไอเทม>` |

- สลับลำดับได้แบบ Bukkit เช่น `worldguard.build.block.stone.place`
- ของ Minecraft ใช้ชื่อเปล่า (`stone`) ของ mod ใส่ชื่อ mod นำหน้า (`create.shaft`)
- OP ผ่านทุกข้อเมื่อ `op-permissions: true`

## ตัวเลือกที่ควรรู้

| ตัวเลือก | ผล |
|---|---|
| `regions.protect-against-liquid-flow` | น้ำและลาวาจากนอก region ไหลเข้าไม่ได้ |
| `regions.nether-portal-protection` | เกมไม่สร้าง portal ปลายทางในที่ที่ผู้เล่นไม่มีสิทธิ์สร้าง (เปิดเป็นค่าเริ่มต้น) |
| `simulation.sponge.enable` | ฟองน้ำแห้งกันน้ำรอบตัวแทนการดูดน้ำ `redstone: true` = สัญญาณ redstone ปิดฟองน้ำ |
| `physics.vine-like-rope-ladders` | บันไดที่มีบันไดอยู่ด้านบนไม่หลุด |
| `physics.allow-portal-anywhere` | บล็อก portal ไม่หายเมื่อกรอบแตก |
| `fire.lava-spread-blocks` | ถ้าไม่ว่าง ลาวาไหลได้เฉพาะเหนือบล็อกในรายการ |
| `dynamics.snow-fall-blocks` | ถ้าไม่ว่าง หิมะเกาะได้เฉพาะบนบล็อกในรายการ |
| `player-damage.teleport-on-void-falling` | ตก void แล้วกลับขึ้นพื้นของแนวนั้น ถ้าไม่มีพื้นจะไปจุดเกิดของโลก |
| `weather.disable-*` | ชนะ `weather.always-*` |

## ตัวเลือกที่ไม่มีผลใน Fabric 1.20.1

- `sniffer-egg.*`: ไข่ sniffer ถูกเหยียบแตกไม่ได้อยู่แล้ว
- `protection.remove-infinite-stacks`: ไอเทมจำนวนติดลบถือว่าว่างอยู่แล้ว
- `event-handling.block-entity-spawns-with-untraceable-cause`: Fabric ไม่มี event แบบนี้
- `regions.high-frequency-flags`: ไม่ต้องเปิด flag กลุ่มนี้ถูกตรวจเสมอ
