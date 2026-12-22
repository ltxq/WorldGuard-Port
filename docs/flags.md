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
| เหยียบแผ่นกด/ลวดกับดัก และยิงธนูใส่ปุ่ม (รวมขี่สัตว์หรือรถรางทับ) (1.6.4) | BUILD | `interact`, `use` | `TouchTriggerMixin` | ใช่ |
| ยิงเป้าและระฆัง (1.6.4) | BUILD | `interact`, `use` | `ProjectileHitMixin` | ใกล้เคียง |
| กระสุนติดไฟจุด TNT (1.6.4) | BUILD | `interact`, `tnt` | `ProjectileHitMixin` | ใกล้เคียง |
| กระสุนติดไฟจุดกองไฟและเทียน (1.6.4) | BUILD | `block-place`, `lighter` | `ProjectileHitMixin` | ใกล้เคียง |
| ยิงดอก chorus หรือหินย้อยให้แตก (1.6.4) | BUILD | `block-break` | `ProjectileHitMixin` | ใกล้เคียง |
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
| ทิ้งของ | STATE | `item-drop` | `PlayerMixin` | ต่างเล็กน้อย: ถูกห้ามแล้วของกลับเข้ากระเป๋า |
| เก็บของ | STATE | `item-pickup` | `canPickupItem` | ใช่ |
| ระเบิด (ทุกแบบ) | BUILD (ระเบิดที่ไม่มีผู้เล่นนับเป็นสมาชิกของ region ที่มันระเบิด; ข้ามเขตไม่ได้; flag บน `__global__` มีผล) | `tnt`/`creeper-explosion`/`ghast-fireball`/`wither-damage`/`other-explosion` | `ExplosionMixin` | ใช่ |
| piston | BUILD ในนามของ region ที่ piston อยู่ + `pistons` deny หยุดทั้งหมด | — | `PistonBaseBlockMixin` | ใช่ (ข้ามเขตไม่ได้) |
| pvp | STATE (ห้ามเมื่อ `deny` ที่ตัวผู้ตีหรือผู้โดน) | `pvp` | `canDamage` | ตั้งใจคงไว้ |
| ลงจากพาหนะ | BUILD (เฉพาะกด shift ลงจากสัตว์ที่เชื่องแล้ว) | `ride`, `interact` | `EntityMixin` | ส่วนเสริมของม็อด |
| hopper ดูดของ | BUILD ในนามของ region ที่ hopper อยู่ (ข้ามเขตไม่ได้) + `chest-access` deny หยุดทั้งหมด | `chest-access` | `HopperBlockEntityMixin` | ส่วนเสริมของม็อด (Bukkit ไม่มี) |
| ถังน้ำ/ลาวา, เรือ, ใบบัว | BUILD | `block-place`, `block-break`, `vehicle-place` | `ServerPlayerGameModeMixin` | ใช่ |
| ชุดเกราะบน armor stand | BUILD | `interact` | `ArmorStandMixin` | ใช่ |
| เหยียบไร่ | BUILD (ผู้เล่น) | `trample-blocks` | `canTrampleCrops` | ใช่ |

## Flag ที่เพิ่มใน 1.6.0

| flag | กฎ | hook |
|---|---|---|
| `exp-drops` | STATE (ไม่มีผู้เล่น) | `CommonWorldGuardEvents#canSpawnEntity` |
| `firework-damage` | STATE ที่ตัวผู้โดน | `canDamage` |
| `enderdragon-block-damage` | STATE ต่อบล็อก | `EnderDragonMixin` (`checkWalls`) |
| `lava-fire` | STATE ที่จุดที่จะติดไฟ | `LavaFluidMixin` (`randomTick`) |
| `coral-fade` | STATE | `CoralBlocksMixin` (`tick` ของปะการัง 4 แบบ) |
| `frosted-ice-melt` | STATE | `FrostedIceBlockMixin` (`slightlyMelt`) |
| `use-dripleaf` | BUILD (ผู้เล่นที่ยืนบนใบ) | `BigDripleafBlockMixin` (`entityInside`) |
| `enderpearl` | STATE ที่จุดออกและจุดตก | `ThrownEnderpearlMixin` |
| `chorus-fruit-teleport` | STATE ที่จุดออกและจุดปลายทาง | `ChorusFruitItemMixin` |
| `potion-splash` | BUILD ที่จุดที่ขวดแตก (เฉพาะผู้เล่นปา; คนนอกปาไม่ได้จนกว่าจะตั้ง `allow`) | `ThrownPotionMixin` |
| `send-chat` | STATE ที่ผู้ส่ง | Fabric `ServerMessageEvents.ALLOW_CHAT_MESSAGE` |
| `receive-chat` | STATE ที่ผู้รับ (ยกเว้นผู้ส่งเอง) | `PlayerListMixin` |
| `entity-painting-destroy`, `entity-item-frame-destroy` | STATE — มอนสเตอร์ ลูกธนู/กระสุนของมอนสเตอร์ และระเบิดที่ไม่มีผู้เล่น (1.6.2) | `CommonWorldGuardEvents#canDamage` |
| `sculk-growth` | STATE ที่บล็อกที่จะกลายเป็น sculk (1.6.3) | `SculkVeinBlockMixin`, `SculkVeinSpreaderMixin`, `SculkBlockMixin` |
| `fire-spread` | STATE — ทั้งไฟที่เผาบล็อก และไฟที่ลามไปจุดใหม่ (จุดใหม่เพิ่มใน 1.6.3) | `FireBlockMixin` |

หมายเหตุ: ตู้เพลง (jukebox) และชั้นหนังสือแกะสลักมี inventory ใน 1.20.1 จึงใช้กฎ `chest-access`
ระเบิดที่ผู้เล่นเป็นต้นเหตุ: ต้องมีสิทธิ์ build และ flag ของชนิดระเบิด (`tnt`, `creeper-explosion` …) ต้องไม่ใช่ `deny`; `tnt` ตั้ง `allow` เพื่อให้คนนอกระเบิดได้
ยังไม่ครอบคลุม (มีมาก่อนแล้ว): เตียง/anchor ระเบิดไม่รู้ว่าผู้เล่นคนไหนเป็นต้นเหตุ จึงนับเป็นระเบิดที่ไม่มีผู้เล่น (การคลิกเตียงและ anchor ถูกเช็คอยู่แล้ว)
Wither พังบล็อกด้วยร่างกาย (1.6.4): นับเป็นสมาชิกของ region ที่มันอยู่ ตัวที่อยู่นอก region พังเข้ามาไม่ได้; `wither-damage` `deny` ห้ามเสมอ (`WitherBossMixin`)
