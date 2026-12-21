# Flag ที่ม็อดเช็ค / Flags enforced by this mod

กฎ: **BUILD** = สมาชิกทำได้, คนนอกทำไม่ได้ เว้นแต่ flag ที่ระบุตั้งเป็น `allow` (ตั้ง `deny` = ห้ามทุกคนรวมสมาชิก) เหมือน `RegionQuery#testBuild` ของ WorldGuard 7.0.9
**STATE** = ทำได้ เว้นแต่ flag ตั้งเป็น `deny` OP/ผู้มี `worldguard.region.bypass.<world>` ข้ามทุกการเช็คแบบ BUILD/STATE ของผู้เล่น

เปิด log การตัดสิน: `/wg flagdebug on` (สิทธิ์ `worldguard.flagdebug`) หรือ `-Dworldguard.flagDebug=true`

## การกระทำของผู้เล่น (`ProtectedAction`)

| การกระทำ | กฎ | flag | hook | ตรง Bukkit? |
|---|---|---|---|---|
| ทุบบล็อก | BUILD | `block-break` | `ServerPlayerGameModeMixin#destroyBlock` | ใช่ |
| วางบล็อก/เทของเหลว | BUILD | `block-place` | `ServerPlayerGameModeMixin#useItemOn` | ใช่ |
| เปิดหีบ/บล็อกที่มีเมนูหรือ inventory | BUILD | `interact`, `chest-access` | `useItemOn` | ใช่ |
| เตียง | BUILD | `interact`, `sleep` | `useItemOn` | ใช่ |
| respawn anchor | BUILD | `interact`, `respawn-anchors` | `useItemOn` | ใช่ |
| คลิก TNT | BUILD | `interact`, `tnt` | `useItemOn` | ใช่ |
| ทั่ง | BUILD | `interact`, `use-anvil` | `useItemOn` | ใช่ |
| ประตู/ประตูกล/รั้ว/คันโยก/ปุ่ม/แผ่นกด | BUILD | `interact`, `use` | `useItemOn` | ใช่ |
| บล็อกที่ใช้งานได้อื่น ๆ (repeater, cake, campfire …) และคลิกด้วยของที่ไม่ใช่บล็อก | BUILD | `interact` | `useItemOn` | ใกล้เคียง |
| จุดไฟ | BUILD | `block-place`, `lighter` | `useItemOn` | ใช่ |
| วางเรือ/รถราง | BUILD | `vehicle-place` | `useItemOn` | ใช่ |
| วาง armor stand/กรอบ/ภาพ/end crystal | BUILD | (ไม่มี) | `useItemOn` | ใช่ |
| ทำร้ายสัตว์/golem/ชาวบ้าน/สัตว์น้ำ | BUILD | `damage-animals` | `CommonWorldGuardEvents#canDamage` | ใช่ |
| ทุบเรือ/รถราง | BUILD | `vehicle-destroy` | `canDamage` | ใช่ |
| ทุบภาพ/กรอบไอเท็ม | BUILD | (ไม่มี) | `canDamage` | ใช่ — `entity-painting-destroy`/`entity-item-frame-destroy` มีค่าเริ่มต้น allow และเป็นของสิ่งที่ไม่ใช่ผู้เล่น |
| ตี entity อื่นที่ไม่ใช่มอนสเตอร์ (armor stand ฯลฯ) | BUILD | `interact` | `canDamage` | ใกล้เคียง |
| ตีมอนสเตอร์/ค้างคาว | ไม่ป้องกัน | — | `canDamage` | ใช่ |
| ขี่ม้า/เรือ/รถราง | BUILD | `ride`, `interact` | `onInteractEntity` | ใช่ |
| หมุนของในกรอบ | BUILD | `interact`, `item-frame-rotation` | `onInteractEntity` | ใช่ |
| คลิก entity อื่น | BUILD | `interact` | `onInteractEntity` | ใช่ |
| ทิ้งของ | STATE | `item-drop` | `canDropItem` | ใช่ |
| เก็บของ | STATE | `item-pickup` | `canPickupItem` | ใช่ |
| ระเบิดที่ผู้เล่นเป็นต้นเหตุ | BUILD | `tnt`/`creeper-explosion`/`ghast-fireball`/`wither-damage`/`other-explosion` | `ExplosionMixin` | ใช่ |
| piston | BUILD ในนามของ region ที่ piston อยู่ + `pistons` deny หยุดทั้งหมด | — | `PistonBaseBlockMixin` | ใช่ (ข้ามเขตไม่ได้) |
| pvp | STATE (ห้ามเมื่อ `deny` ที่ตัวผู้ตีหรือผู้โดน) | `pvp` | `canDamage` | ตั้งใจคงไว้ |
| ลงจากพาหนะ | STATE | `ride`, `interact` | `EntityMixin` | ส่วนเสริมของม็อด |
| hopper ดูดของ | STATE | `chest-access` | `HopperBlockEntityMixin` | ส่วนเสริมของม็อด (Bukkit ไม่มี) |
