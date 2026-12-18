# 倒悬森林探索战利品

以下按搜完一整座建筑计算。包括全部 29 种结构，以及横向树洞和暮青树桩两个地物。统计随机箱桶，地下墓园单列考古和主棺宝库。交易、牧养人货桶、可开采方块、生物掉落和试炼结算另计。

## 优先去哪里

| 想找什么 | 推荐路线 | 整座建筑的机会 |
| --- | --- | --- |
| 巨型星灯蛾培养手册 | 废弃树屋、苔耳树冠聚落、林冠集市、巨型鸟巢、星灯祭坛 | 五处依次为 65%、55%、55%、60%、70%，各有专属的一卷 |
| 悬珀升级锻造模板 | 巨型鸟巢、星灯祭坛、沉没神殿、星银古殿、苔灯矿井 | 鸟巢 50%，祭坛、神殿、古殿各 40%。矿井两只深层箱各 20%，至少一张 36%，两张 4% |
| 悬珀碎晶 | 星银古殿、沉没神殿 | 古殿主藏室必有 2～3 枚，另有 32% 再得 1～2 枚。神殿两处合计 72.8% 至少一枚 |
| 星银装备 | 星银古殿、沉没神殿、腐木伐木场 | 古殿 50% 抽一件剑或护甲，五件等权。神殿 30% 抽头盔或靴子。伐木场 18% 出斧 |
| 附魔星灯果 | 暮青战塔、古树庭院、巨型虫巢 | 战塔顶层通关必得一颗，庭院 50%，虫巢 40%，各至多一颗 |
| 攀爬与探测工具 | 巨型虫巢、流浪商队、废弃升降机 | 虫巢 22% 出钩索或探测器。商队 18% 出钩索、手套或探测器。升降机 16% 出钩索或手套 |
| 寄生弓、摘星剪 | 悬灯驿站 | 藏物间保留原来的两件必得附魔工具 |

## 怎么读表

- 下表的概率指至少获得一件，数量是抽中时整座建筑可能给出的总数。多箱、多次抽取和等概率布局已合并。小数保留至多两位，逐项取整可能产生尾差。
- 同一奖励池中一次只抽一项，不能把每种物品的概率当成互相独立。不同池可以同时命中。以原始数据包和默认幸运值为准，不包含寻找建筑本身的难度。
- 废弃探险营地和翻倒的运输车各有 2 种布局带桶、1 种无桶。残破石拱门仅树根缠绕的一种布局带桶。星根天井的支桥若接到树冠聚落，聚落另计。
- 新增容器和新绑定在新生成的建筑中出现。已产生实际物品的箱桶不会重抽。旧建筑尚未生成内容的容器仍按保存的表名结算。
- 牧场补给放在制作台边的独立木桶。矿井只看三只有名称的箱子。古树庭院的藏桶在老树背面，星根天井的补给在井底。

## 分建筑明细

### 聚落与通道

<details>
<summary>星根天井 · starroot_skylight</summary>

[`skylight_foot`](../src/main/resources/data/caveexpansion/loot_table/chests/skylight_foot.json)

| 物品 | 至少一次 | 获得时的总数 |
| --- | ---: | ---: |
| 星灯果 | 100% | 2～4 |
| 垂钓蛛丝 | 20% | 1 |
| 攀蜥趾垫 | 20% | 1 |
| 攀蜥手套 | 4% | 1 |
| 火把 | 100% | 4～8 |

</details>

<details>
<summary>苔灯村 · mosslight_village</summary>

[`mosslight_stores`](../src/main/resources/data/caveexpansion/loot_table/chests/mosslight_stores.json) ×3

| 物品 | 至少一次 | 获得时的总数 |
| --- | ---: | ---: |
| 星灯果 | 100% | 6～15 |
| 灯火菌褶 | 71.85% | 1～12 |
| 粗星银 | 46% | 1～12 |
| 琥珀菌煲 | 35.84% | 1～3 |
| 琥珀菌菇 | 35.84% | 1～3 |
| 荧光鳞粉 | 35.84% | 1～3 |
| 鹿角苔 | 35.84% | 1～3 |
| 附魔星灯果 | 14.26% | 1～3 |
| 面包 | 93.25% | 1～12 |
| 棕色蘑菇 | 85.9% | 1～12 |
| 煤炭 | 85.9% | 1～12 |
| 紫水晶碎片 | 71.85% | 1～12 |

</details>

<details>
<summary>苔耳树冠聚落 · canopy_hamlet</summary>

[`canopy_cache`](../src/main/resources/data/caveexpansion/loot_tables/chests/canopy_cache.json)、[`waystation_supplies`](../src/main/resources/data/caveexpansion/loot_tables/chests/waystation_supplies.json)

| 物品 | 至少一次 | 获得时的总数 |
| --- | ---: | ---: |
| 巨型星灯蛾培养手册 Ⅱ《少了一枚砝码》 | 55% | 1 |
| 星灯果 | 100% | 4～8 |
| 星银锭 | 100% | 1～2 |
| 垂钓蛛丝 | 84.36% | 1～8 |
| 月光铃兰 | 45.59% | 1～5 |
| 灯火菌褶 | 45.59% | 1～5 |
| 攀蜥趾垫 | 42.22% | 1～2 |
| 回响耳膜 | 33.33% | 1 |
| 琥珀菌煲 | 13.33% | 1 |
| 鹿角苔 | 13.33% | 1 |
| 攀蜥手套 | 8% | 1 |
| 蛛丝钩索 | 8% | 1 |
| 面包 | 72.98% | 1～5 |
| 发光浆果 | 61.15% | 1～5 |
| 紫水晶碎片 | 59.29% | 1～4 |
| 金胡萝卜 | 47.95% | 1～4 |
| 灯笼 | 45.59% | 1～5 |
| 幻翼膜 | 34.46% | 1～4 |
| 拴绳 | 25.52% | 1～5 |
| 金苹果 | 18.57% | 1～4 |

</details>

<details>
<summary>林冠集市 · canopy_market</summary>

[`market_provisions`](../src/main/resources/data/caveexpansion/loot_tables/chests/market_provisions.json)

| 物品 | 至少一次 | 获得时的总数 |
| --- | ---: | ---: |
| 巨型星灯蛾培养手册 Ⅲ《歇脚的十秒》 | 55% | 1 |
| 星灯果 | 47.95% | 1～4 |
| 粗星银 | 26.83% | 1～4 |
| 琥珀菌煲 | 25% | 1 |
| 琥珀菌菇 | 25% | 1 |
| 荧光鳞粉 | 25% | 1 |
| 鹿角苔 | 25% | 1 |
| 附魔星灯果 | 12% | 1 |
| 绿宝石 | 100% | 1～3 |
| 脚手架 | 47.95% | 1～4 |
| 面包 | 47.95% | 1～4 |
| 灯笼 | 38.05% | 1～4 |
| 金胡萝卜 | 26.83% | 1～4 |
| 拴绳 | 14.19% | 1～4 |

</details>

<details>
<summary>悬灯驿站 · lantern_waystation</summary>

[`waystation_cache`](../src/main/resources/data/caveexpansion/loot_table/chests/waystation_cache.json)、[`waystation_supplies`](../src/main/resources/data/caveexpansion/loot_table/chests/waystation_supplies.json)

| 物品 | 至少一次 | 获得时的总数 |
| --- | ---: | ---: |
| 寄生弓 | 100% | 1 |
| 摘星剪（附魔剪刀） | 100% | 1 |
| 星灯果 | 100% | 4～8 |
| 星银锭 | 100% | 1～2 |
| 垂钓蛛丝 | 62.5% | 1～5 |
| 荧藻岩 | 47.95% | 1～4 |
| 月光铃兰 | 45.59% | 1～5 |
| 灯火菌褶 | 45.59% | 1～5 |
| 附魔星灯果 | 20% | 1 |
| 攀蜥趾垫 | 13.33% | 1 |
| 琥珀菌煲 | 13.33% | 1 |
| 鹿角苔 | 13.33% | 1 |
| 面包 | 72.98% | 1～5 |
| 紫水晶碎片 | 64.23% | 1～4 |
| 铁锭 | 64.23% | 1～4 |
| 发光浆果 | 61.15% | 1～5 |
| 命名牌 | 50% | 1 |
| 金胡萝卜 | 47.95% | 1～4 |
| 灯笼 | 45.59% | 1～5 |
| 金苹果 | 33.33% | 1 |
| 拴绳 | 25.52% | 1～5 |
| 钻石 | 16.67% | 1 |

</details>

<details>
<summary>苔耳试炼场 · mosskin_ring</summary>

[`ring_supplies`](../src/main/resources/data/caveexpansion/loot_table/chests/ring_supplies.json)

| 物品 | 至少一次 | 获得时的总数 |
| --- | ---: | ---: |
| 星灯果 | 100% | 2～4 |
| 琥珀菌煲 | 100% | 1 |
| 回响耳膜 | 15% | 1 |
| 附魔星灯果 | 6% | 1 |
| 箭 | 15% | 4～8 |
| 面包 | 15% | 1～2 |

</details>

<details>
<summary>苔灯矿井 · mosslight_mine</summary>

[`mine_vein`](../src/main/resources/data/caveexpansion/loot_table/chests/mine_vein.json) ×2、[`mine_stores`](../src/main/resources/data/caveexpansion/loot_table/chests/mine_stores.json)

| 物品 | 至少一次 | 获得时的总数 |
| --- | ---: | ---: |
| 粗星银 | 100% | 2～14 |
| 悬珀碎晶 | 51% | 1～2 |
| 星灯果 | 42.4% | 2～15 |
| 悬珀升级锻造模板 | 36% | 1～2 |
| 星银镐 | 13.51% | 1～2 |
| 回响耳膜 | 10% | 1 |
| 攀蜥趾垫 | 10% | 1 |
| 粗铁 | 96.16% | 2～62 |
| 粗铜 | 92.03% | 3～78 |
| 煤炭 | 80.64% | 3～104 |
| 粗金 | 75.98% | 1～36 |
| 红石粉 | 71.79% | 3～70 |
| 火把 | 62.96% | 4～30 |
| 青金石 | 60.66% | 2～60 |
| 铁轨 | 53.39% | 4～27 |
| 面包 | 29.9% | 1～9 |
| 钻石 | 25.99% | 1～10 |
| 铁镐 | 15.79% | 1～3 |

</details>

### 林冠与虫巢

<details>
<summary>废弃树屋 · abandoned_treehouse</summary>

[`treehouse_remains`](../src/main/resources/data/caveexpansion/loot_tables/chests/treehouse_remains.json)

| 物品 | 至少一次 | 获得时的总数 |
| --- | ---: | ---: |
| 巨型星灯蛾培养手册 Ⅰ《纸上的翅印》 | 65% | 1 |
| 回响耳膜 | 33.33% | 1 |
| 攀蜥趾垫 | 33.33% | 1 |
| 星灯果 | 33.33% | 2～4 |
| 垂钓蛛丝 | 28.08% | 1～4 |
| 攀蜥手套 | 8% | 1 |
| 面包 | 100% | 1～3 |
| 线 | 66.41% | 1～4 |
| 皮革 | 39.69% | 1～4 |
| 纸 | 39.69% | 1～4 |
| 绿宝石 | 28.08% | 1～4 |
| 蜘蛛网 | 28.08% | 1～4 |
| 指南针 | 14.89% | 1～4 |

</details>

<details>
<summary>巨型鸟巢 · giant_bird_nest</summary>

[`nest_trinkets`](../src/main/resources/data/caveexpansion/loot_tables/chests/nest_trinkets.json)

| 物品 | 至少一次 | 获得时的总数 |
| --- | ---: | ---: |
| 巨型星灯蛾培养手册 Ⅳ《追一根羽毛》 | 60% | 1 |
| 悬珀升级锻造模板 | 50% | 1 |
| 回响耳膜 | 33.33% | 1 |
| 垂钓蛛丝 | 33.33% | 1～2 |
| 攀蜥趾垫 | 33.33% | 1 |
| 悬珀碎晶 | 18% | 1～2 |
| 羽毛 | 100% | 4～9 |
| 发光浆果 | 51.95% | 1～4 |
| 金粒 | 51.95% | 1～4 |
| 鸡蛋 | 51.95% | 1～4 |
| 兔子皮 | 41.49% | 1～4 |
| 紫水晶碎片 | 29.44% | 1～4 |
| 幻翼膜 | 15.67% | 1～4 |

</details>

<details>
<summary>星灯祭坛 · starlight_altar</summary>

[`starlight_offerings`](../src/main/resources/data/caveexpansion/loot_tables/chests/starlight_offerings.json)

| 物品 | 至少一次 | 获得时的总数 |
| --- | ---: | ---: |
| 巨型星灯蛾培养手册 Ⅴ《悬在半空的一笔》 | 70% | 1 |
| 星灯果 | 100% | 3～6 |
| 月光铃兰 | 50.55% | 1～4 |
| 悬珀升级锻造模板 | 40% | 1 |
| 星银锭 | 36.53% | 1～4 |
| 灯火菌褶 | 36.53% | 1～4 |
| 悬珀碎晶 | 32% | 1～2 |
| 附魔星灯果 | 25% | 1 |
| 紫水晶碎片 | 62.17% | 1～4 |
| 荧石粉 | 36.53% | 1～4 |
| 金苹果 | 19.79% | 1～4 |

</details>

<details>
<summary>巨型虫巢 · giant_insect_nest</summary>

[`nest_supplies`](../src/main/resources/data/caveexpansion/loot_table/chests/nest_supplies.json)

| 物品 | 至少一次 | 获得时的总数 |
| --- | ---: | ---: |
| 垂钓蛛丝 | 100% | 2～7 |
| 星灯果 | 100% | 3～6 |
| 附魔星灯果 | 40% | 1 |
| 回声探测器 | 11% | 1 |
| 蛛丝钩索 | 11% | 1 |
| 剪刀 | 100% | 1 |
| 蜂蜜瓶 | 76.48% | 1～4 |
| 火把 | 64.23% | 4～32 |
| 金苹果 | 26.83% | 1～4 |

</details>

### 生活建筑

<details>
<summary>荧湖渔屋 · glowlake_fishery</summary>

[`fishery_locker`](../src/main/resources/data/caveexpansion/loot_table/chests/fishery_locker.json)

| 物品 | 至少一次 | 获得时的总数 |
| --- | ---: | ---: |
| 星灯果 | 47.95% | 1～4 |
| 粗星银 | 26.83% | 1～4 |
| 琥珀菌煲 | 25% | 1 |
| 琥珀菌菇 | 25% | 1 |
| 荧光鳞粉 | 25% | 1 |
| 鹿角苔 | 25% | 1 |
| 灯须鳅桶 | 18% | 1 |
| 附魔星灯果 | 12% | 1 |
| 绿宝石 | 100% | 1～3 |
| 生鲑鱼 | 50% | 1～3 |
| 生鳕鱼 | 50% | 2～4 |
| 脚手架 | 47.95% | 1～4 |
| 面包 | 47.95% | 1～4 |
| 灯笼 | 38.05% | 1～4 |
| 金胡萝卜 | 26.83% | 1～4 |
| 拴绳 | 14.19% | 1～4 |

</details>

<details>
<summary>采菌小屋 · mushroom_cottage</summary>

[`mushroom_pantry`](../src/main/resources/data/caveexpansion/loot_table/chests/mushroom_pantry.json)

| 物品 | 至少一次 | 获得时的总数 |
| --- | ---: | ---: |
| 星灯果 | 100% | 2～5 |
| 琥珀菌菇 | 100% | 1～3 |
| 琥珀菌煲 | 43.94% | 1～2 |
| 灯火菌褶 | 34.46% | 1～4 |
| 粗星银 | 18.57% | 1～4 |
| 荧光鳞粉 | 13.75% | 1 |
| 鹿角苔 | 13.75% | 1 |
| 附魔星灯果 | 5% | 1 |
| 面包 | 59.29% | 1～4 |
| 棕色蘑菇 | 47.95% | 1～4 |
| 煤炭 | 47.95% | 1～4 |
| 紫水晶碎片 | 34.46% | 1～4 |

</details>

<details>
<summary>伐木营地 · logging_camp</summary>

[`lumberyard_supplies`](../src/main/resources/data/caveexpansion/loot_table/chests/lumberyard_supplies.json)

| 物品 | 至少一次 | 获得时的总数 |
| --- | ---: | ---: |
| 星灯果 | 62.3% | 1～8 |
| 暮青原木 | 33.33% | 3～5 |
| 灯火菌褶 | 33.33% | 2～4 |
| 粗星银 | 20% | 1～2 |
| 木炭 | 54.2% | 2～20 |
| 面包 | 54.2% | 1～4 |
| 铁粒 | 43.44% | 3～32 |
| 锁链 | 30.95% | 1～4 |
| 铁斧 | 16.53% | 1～4 |

</details>

<details>
<summary>暮青战塔 · gloam_battle_tower</summary>

新生成的战塔每层依次有 4、4、5、5、6、6、7 名守卫，第七层由垂灯树人、两名丝缚苔耳弓手和四只暮青攀蜥守卫。创造、旁观模式和和平难度不会触发战斗。清场前战印无法用普通工具破坏，每层只结算一次。

前六层各有一桶[补给](../src/main/resources/data/caveexpansion/loot_tables/chests/gloam_tower_supplies.json)，每桶从下列五组各抽一次。不同组可以抽到同种物品。

| 每组抽一次 | 物品、数量及组内概率 |
| --- | --- |
| 食物 | 星灯果 ×3（4/14）、牛排 ×2（3/14）、面包 ×3（3/14）、烤马铃薯 ×3（2/14）、琥珀菌煲 ×1（2/14） |
| 探险用品 | 箭 ×8（5/15）、火把 ×12（3/15）、线 ×4（2/15）、皮革 ×3（2/15）、光灵箭 ×5（2/15）、经验瓶 ×2（1/15） |
| 矿物 | 铁锭 ×2（4/15）、金锭 ×2（3/15）、青金石 ×5（2/15）、绿宝石 ×2（2/15）、星银锭 ×1（2/15）、悬珀碎晶 ×1（2/15） |
| 生物材料 | 攀蜥趾垫 ×1（3/11）、回响耳膜 ×1（2/11）、垂钓蛛丝 ×2（3/11）、缚毒蛛牙 ×1（1/11）、腐木甲片 ×1（2/11） |
| 森林资源 | 荧光鳞粉 ×2（3/14）、鹿角苔 ×2（3/14）、琥珀菌菇 ×2（3/14）、暮羽 ×1（2/14）、悬珀碎晶 ×1（2/14）、星银锭 ×1（1/14） |

第七层的[塔顶奖励](../src/main/resources/data/caveexpansion/loot_tables/chests/gloam_tower_crown.json)必含附魔星灯果 ×1 和星银锭 ×3，另外从下列五组各抽一次。

| 每组抽一次 | 物品、数量及组内概率 |
| --- | --- |
| 矿物 | 钻石 ×1（2/7）、绿宝石 ×5（2/7）、金锭 ×4（2/7）、紫水晶碎片 ×8（1/7） |
| 消耗品 | 金苹果 ×1（3/10）、经验瓶 ×5（3/10）、末影珍珠 ×2（2/10）、金胡萝卜 ×5（2/10） |
| 洞穴矿产 | 悬珀碎晶 ×3（3/8）、粗星银 ×4（3/8）、粗悬珀 ×2（2/8） |
| 生物材料 | 巨甲断颚 ×1（2/11）、缚毒蛛牙 ×2（3/11）、腐木甲片 ×3（3/11）、垂钓蛛丝 ×4（3/11） |
| 探索装备 | 苔耳箭袋 ×1（1/4）、攀蜥手套 ×1（1/4）、蛛丝钩索 ×1（1/4）、回声探测器 ×1（1/4） |

</details>

<details>
<summary>林间哨塔 · forest_watchtower</summary>

[`watchtower_gear`](../src/main/resources/data/caveexpansion/loot_table/chests/watchtower_gear.json)

| 物品 | 至少一次 | 获得时的总数 |
| --- | ---: | ---: |
| 回响耳膜 | 100% | 1 |
| 星灯果 | 100% | 4～8 |
| 月光铃兰 | 45.59% | 1～5 |
| 灯火菌褶 | 45.59% | 1～5 |
| 垂钓蛛丝 | 25% | 1～2 |
| 攀蜥趾垫 | 13.33% | 1 |
| 琥珀菌煲 | 13.33% | 1 |
| 鹿角苔 | 13.33% | 1 |
| 回声探测器 | 9% | 1 |
| 面包 | 72.98% | 1～5 |
| 发光浆果 | 61.15% | 1～5 |
| 灯笼 | 45.59% | 1～5 |
| 拴绳 | 25.52% | 1～5 |

</details>

<details>
<summary>流浪商队 · traveling_caravan</summary>

[`caravan_cargo`](../src/main/resources/data/caveexpansion/loot_table/chests/caravan_cargo.json)

| 物品 | 至少一次 | 获得时的总数 |
| --- | ---: | ---: |
| 星银锭 | 100% | 1～2 |
| 星灯果 | 47.95% | 1～4 |
| 粗星银 | 26.83% | 1～4 |
| 琥珀菌煲 | 25% | 1 |
| 琥珀菌菇 | 25% | 1 |
| 荧光鳞粉 | 25% | 1 |
| 鹿角苔 | 25% | 1 |
| 附魔星灯果 | 12% | 1 |
| 回声探测器 | 6% | 1 |
| 攀蜥手套 | 6% | 1 |
| 蛛丝钩索 | 6% | 1 |
| 绿宝石 | 100% | 1～3 |
| 脚手架 | 47.95% | 1～4 |
| 面包 | 47.95% | 1～4 |
| 灯笼 | 38.05% | 1～4 |
| 金胡萝卜 | 26.83% | 1～4 |
| 拴绳 | 14.19% | 1～4 |

</details>

<details>
<summary>独立牧场 · mosskin_ranch</summary>

[`ranch_pantry`](../src/main/resources/data/caveexpansion/loot_table/chests/ranch_pantry.json)

| 物品 | 至少一次 | 获得时的总数 |
| --- | ---: | ---: |
| 星灯果 | 100% | 3～5 |
| 琥珀菌煲 | 33.33% | 1 |
| 琥珀菌菇 | 33.33% | 1 |
| 鹿角苔 | 33.33% | 1 |
| 荧光鳞粉 | 25% | 1 |
| 附魔星灯果 | 10% | 1 |
| 玻璃瓶 | 100% | 2～4 |

</details>

### 废弃建筑

<details>
<summary>废弃探险营地 · abandoned_camp</summary>

[`expedition_pack`](../src/main/resources/data/caveexpansion/loot_table/chests/expedition_pack.json)

| 物品 | 至少一次 | 获得时的总数 |
| --- | ---: | ---: |
| 星灯果 | 66.67% | 4～8 |
| 月光铃兰 | 30.4% | 1～5 |
| 灯火菌褶 | 30.4% | 1～5 |
| 垂钓蛛丝 | 16.67% | 1～2 |
| 攀蜥趾垫 | 8.89% | 1 |
| 琥珀菌煲 | 8.89% | 1 |
| 鹿角苔 | 8.89% | 1 |
| 回响耳膜 | 7.78% | 1 |
| 附魔星灯果 | 2.67% | 1 |
| 面包 | 48.65% | 1～5 |
| 发光浆果 | 40.76% | 1～5 |
| 灯笼 | 30.4% | 1～5 |
| 拴绳 | 17.01% | 1～5 |
| 火把 | 7.78% | 4～8 |
| 箭 | 7.78% | 3～6 |

</details>

<details>
<summary>翻倒的运输车 · overturned_cart</summary>

[`spilled_cargo`](../src/main/resources/data/caveexpansion/loot_table/chests/spilled_cargo.json)

| 物品 | 至少一次 | 获得时的总数 |
| --- | ---: | ---: |
| 星灯果 | 41.53% | 1～8 |
| 暮青原木 | 22.22% | 3～5 |
| 灯火菌褶 | 22.22% | 2～4 |
| 粗星银 | 13.33% | 1～2 |
| 星银锭 | 4% | 1 |
| 木炭 | 36.14% | 2～20 |
| 面包 | 36.14% | 1～4 |
| 铁粒 | 28.96% | 3～32 |
| 粗铁 | 21.67% | 1～3 |
| 粗铜 | 21.67% | 2～4 |
| 锁链 | 20.63% | 1～4 |
| 铁斧 | 11.02% | 1～4 |

</details>

<details>
<summary>被侵蚀的村舍 · infested_cottage</summary>

[`infested_stores`](../src/main/resources/data/caveexpansion/loot_table/chests/infested_stores.json)

| 物品 | 至少一次 | 获得时的总数 |
| --- | ---: | ---: |
| 垂钓蛛丝 | 78.42% | 1～6 |
| 回响耳膜 | 33.33% | 1 |
| 攀蜥趾垫 | 33.33% | 1 |
| 星灯果 | 33.33% | 2～4 |
| 附魔星灯果 | 15% | 1 |
| 攀蜥手套 | 8% | 1 |
| 面包 | 100% | 1～3 |
| 线 | 66.41% | 1～4 |
| 皮革 | 39.69% | 1～4 |
| 纸 | 39.69% | 1～4 |
| 绿宝石 | 28.08% | 1～4 |
| 蜘蛛网 | 28.08% | 1～4 |
| 指南针 | 14.89% | 1～4 |

</details>

<details>
<summary>腐木伐木场 · rotwood_lumberyard</summary>

[`rotwood_tools`](../src/main/resources/data/caveexpansion/loot_table/chests/rotwood_tools.json)

| 物品 | 至少一次 | 获得时的总数 |
| --- | ---: | ---: |
| 星银锭 | 100% | 1～2 |
| 星灯果 | 62.3% | 1～8 |
| 琥珀菌煲 | 35% | 1 |
| 琥珀菌菇 | 35% | 1 |
| 暮青原木 | 33.33% | 3～5 |
| 灯火菌褶 | 33.33% | 2～4 |
| 粗星银 | 20% | 1～2 |
| 星银斧 | 18% | 1 |
| 木炭 | 54.2% | 2～20 |
| 面包 | 54.2% | 1～4 |
| 铁粒 | 43.44% | 3～32 |
| 锁链 | 30.95% | 1～4 |
| 铁斧 | 16.53% | 1～4 |

</details>

<details>
<summary>荧湖沉船 · glowlake_wreck</summary>

[`wreck_cargo`](../src/main/resources/data/caveexpansion/loot_table/chests/wreck_cargo.json)

| 物品 | 至少一次 | 获得时的总数 |
| --- | ---: | ---: |
| 星银锭 | 100% | 1～3 |
| 粗星银 | 61.69% | 1～8 |
| 星灯果 | 42.4% | 2～15 |
| 悬珀碎晶 | 28% | 1～2 |
| 蛛丝钩索 | 12% | 1 |
| 回响耳膜 | 10% | 1 |
| 攀蜥趾垫 | 10% | 1 |
| 火把 | 62.96% | 4～30 |
| 粗铁 | 60.12% | 2～12 |
| 粗铜 | 60.12% | 3～18 |
| 铁轨 | 53.39% | 4～27 |
| 煤炭 | 50.78% | 3～24 |
| 面包 | 29.9% | 1～9 |
| 铁镐 | 15.79% | 1～3 |
| 粗金 | 14.86% | 1～6 |

</details>

<details>
<summary>废弃升降机 · broken_lift</summary>

[`lift_toolbox`](../src/main/resources/data/caveexpansion/loot_table/chests/lift_toolbox.json)

| 物品 | 至少一次 | 获得时的总数 |
| --- | ---: | ---: |
| 垂钓蛛丝 | 100% | 1～2 |
| 粗星银 | 61.69% | 1～8 |
| 星灯果 | 42.4% | 2～15 |
| 回响耳膜 | 10% | 1 |
| 攀蜥趾垫 | 10% | 1 |
| 攀蜥手套 | 8% | 1 |
| 蛛丝钩索 | 8% | 1 |
| 火把 | 62.96% | 4～30 |
| 粗铁 | 60.12% | 2～12 |
| 粗铜 | 60.12% | 3～18 |
| 铁轨 | 53.39% | 4～27 |
| 煤炭 | 50.78% | 3～24 |
| 面包 | 29.9% | 1～9 |
| 铁镐 | 15.79% | 1～3 |
| 粗金 | 14.86% | 1～6 |

</details>

### 古代遗迹

<details>
<summary>残破石拱门 · broken_arch</summary>

[`arch_cache`](../src/main/resources/data/caveexpansion/loot_table/chests/arch_cache.json)

| 物品 | 至少一次 | 获得时的总数 |
| --- | ---: | ---: |
| 星灯果 | 33.33% | 2～3 |
| 月光铃兰 | 7.78% | 1～2 |
| 粗星银 | 7.78% | 1 |
| 附魔星灯果 | 1.67% | 1 |
| 紫水晶碎片 | 7.78% | 1～3 |

</details>

<details>
<summary>古树庭院 · ancient_tree_courtyard</summary>

[`courtyard_cache`](../src/main/resources/data/caveexpansion/loot_table/chests/courtyard_cache.json)

| 物品 | 至少一次 | 获得时的总数 |
| --- | ---: | ---: |
| 星灯果 | 100% | 4～6 |
| 荧光鳞粉 | 100% | 1～2 |
| 附魔星灯果 | 50% | 1 |
| 琥珀菌煲 | 33.33% | 1 |
| 琥珀菌菇 | 33.33% | 1～2 |
| 鹿角苔 | 33.33% | 1～2 |
| 悬珀碎晶 | 20% | 1～2 |

</details>

<details>
<summary>沉没神殿 · sunken_temple</summary>

[`temple_side_chamber`](../src/main/resources/data/caveexpansion/loot_table/chests/temple_side_chamber.json)、[`temple_altar`](../src/main/resources/data/caveexpansion/loot_table/chests/temple_altar.json)

| 物品 | 至少一次 | 获得时的总数 |
| --- | ---: | ---: |
| 暗海晶石 | 100% | 2～4 |
| 星灯果 | 100% | 3～6 |
| 星银锭 | 100% | 2～7 |
| 荧藻岩 | 100% | 3～5 |
| 悬珀碎晶 | 72.8% | 1～4 |
| 月光铃兰 | 50.55% | 1～4 |
| 悬珀升级锻造模板 | 40% | 1 |
| 灯火菌褶 | 36.53% | 1～4 |
| 垂钓蛛丝 | 33.33% | 1～2 |
| 灯须鳅桶 | 25% | 1 |
| 附魔星灯果 | 25% | 1 |
| 星银头盔 | 15% | 1 |
| 星银靴子 | 15% | 1 |
| 紫水晶碎片 | 74.78% | 1～8 |
| 荧石粉 | 36.53% | 1～4 |
| 金胡萝卜 | 33.33% | 2～4 |
| 金苹果 | 19.79% | 1～4 |

</details>

<details>
<summary>地下墓园 · buried_cemetery</summary>

- [入口工具桶](../src/main/resources/data/caveexpansion/loot_table/chests/gravekeeper_tools.json)必有一把石锹和一把刷子。
- 四座魂灯墓和地下两处青烛陪葬坑各能刷出一枚[归魂陶片](../src/main/resources/data/caveexpansion/loot_table/archaeology/grave_seal.json)。直接破坏可疑沙砾会损失陶片。普通的悲恸纹样陶片不能代替归魂陶片。
- 四座[普通墓](../src/main/resources/data/caveexpansion/loot_table/archaeology/grave_offering.json)各刷出一件随葬品。每座墓的骨头、金粒、紫水晶碎片各占 20%，粗星银、回响耳膜各占 15%，采矿纹样陶片占 10%。

下表仅统计[主棺宝库](../src/main/resources/data/caveexpansion/loot_table/chests/crypt_reliquary.json)一次开启的奖励。每人限开一次，每次消耗三枚归魂陶片。陶片由所有玩家共享。

| 物品 | 至少一次 | 获得时的总数 |
| --- | ---: | ---: |
| 星银锭 | 100% | 1～2 |
| 回响耳膜 | 86.67% | 1～3 |
| 垂钓蛛丝 | 79.15% | 1～6 |
| 攀蜥趾垫 | 33.33% | 1 |
| 回声探测器 | 22% | 1 |
| 悬珀碎晶 | 16% | 1 |
| 攀蜥手套 | 8% | 1 |
| 蛛丝钩索 | 8% | 1 |
| 紫水晶碎片 | 59.29% | 1～4 |
| 金胡萝卜 | 47.95% | 1～4 |
| 幻翼膜 | 34.46% | 1～4 |
| 金苹果 | 18.57% | 1～4 |

</details>

<details>
<summary>星银古殿 · starsilver_palace</summary>

[`palace_armory`](../src/main/resources/data/caveexpansion/loot_table/chests/palace_armory.json)、[`palace_sanctum`](../src/main/resources/data/caveexpansion/loot_table/chests/palace_sanctum.json)

| 物品 | 至少一次 | 获得时的总数 |
| --- | ---: | ---: |
| 星银纹砖 | 100% | 2～4 |
| 悬珀碎晶 | 100% | 2～5 |
| 星灯果 | 100% | 3～6 |
| 星银锭 | 100% | 3～10 |
| 垂钓蛛丝 | 79.15% | 1～6 |
| 月光铃兰 | 50.55% | 1～4 |
| 悬珀升级锻造模板 | 40% | 1 |
| 灯火菌褶 | 36.53% | 1～4 |
| 回响耳膜 | 33.33% | 1 |
| 攀蜥趾垫 | 33.33% | 1 |
| 附魔星灯果 | 25% | 1 |
| 星银剑 | 10% | 1 |
| 星银头盔 | 10% | 1 |
| 星银护腿 | 10% | 1 |
| 星银胸甲 | 10% | 1 |
| 星银靴子 | 10% | 1 |
| 攀蜥手套 | 8% | 1 |
| 蛛丝钩索 | 8% | 1 |
| 紫水晶碎片 | 84.6% | 1～8 |
| 金胡萝卜 | 47.95% | 1～4 |
| 荧石粉 | 36.53% | 1～4 |
| 金苹果 | 34.68% | 1～8 |
| 幻翼膜 | 34.46% | 1～4 |

</details>

### 额外地物

<details>
<summary>横向树洞 · hollow_log</summary>

[`hollow_log`](../src/main/resources/data/caveexpansion/loot_table/chests/hollow_log.json)

| 物品 | 至少一次 | 获得时的总数 |
| --- | ---: | ---: |
| 星灯果 | 33.33% | 2～4 |
| 月光铃兰 | 25% | 1～3 |
| 灯火菌褶 | 25% | 1～2 |
| 余烬蕨 | 16.67% | 1～3 |
| 攀蜥趾垫 | 4.67% | 1 |
| 琥珀菌菇 | 4.67% | 1 |
| 鹿角苔 | 4.67% | 1 |
| 发光浆果 | 47.95% | 2～24 |
| 火把 | 47.95% | 3～32 |
| 线 | 40.13% | 1～16 |
| 铁粒 | 40.13% | 2～24 |
| 面包 | 40.13% | 1～12 |
| 蘑菇煲 | 21.95% | 1～4 |
| 紫水晶碎片 | 14.77% | 1～4 |
| 拴绳 | 11.48% | 1～4 |
| 铁锭 | 9.85% | 1～2 |
| 命名牌 | 4.92% | 1 |
| 金苹果 | 2.46% | 1 |

</details>

<details>
<summary>暮青树桩 · gloam_stump</summary>

[`gloam_stump`](../src/main/resources/data/caveexpansion/loot_table/chests/gloam_stump.json)

| 物品 | 至少一次 | 获得时的总数 |
| --- | ---: | ---: |
| 灯火菌褶 | 55.56% | 2～6 |
| 星灯果 | 39.51% | 2～10 |
| 月光铃兰 | 39.51% | 1～6 |
| 琥珀菌盖 | 39.51% | 2～8 |
| 回响耳膜 | 8% | 1 |
| 垂钓蛛丝 | 8% | 1 |
| 荧光鳞粉 | 8% | 1 |
| 附魔星灯果 | 4% | 1 |
| 发光浆果 | 48.4% | 3～18 |
| 火把 | 38.16% | 5～27 |
| 紫水晶碎片 | 38.16% | 1～9 |
| 纸 | 38.16% | 2～12 |
| 望远镜 | 37.5% | 1 |
| 金胡萝卜 | 26.73% | 1～6 |
| 铜锭 | 26.73% | 1～12 |
| 命名牌 | 25% | 1 |
| 指南针 | 25% | 1 |
| 金苹果 | 12.5% | 1 |

</details>
