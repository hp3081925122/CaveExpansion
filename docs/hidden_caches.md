# 隐蔽藏宝点

骸潮遗海和倒悬森林各有 29 种结构。293 处藏点分布在 84 个模板片段中，每座建筑按实际布局有 3～6 个候选位置。可以从屋檐下、平台背面或高处的死角找起。遇到苔毯、破损的铺砖或成堆的货箱，也可以检查下面一格。

- **每座只抽一次。** 抽中后等概率选一个位置。未抽中保留原建筑。楼层、桥段、重复井筒和跨区块生成都不会增加次数。星根天井附带的树冠聚落也按同一座天井处理。
- **原有奖励保持独立。** 藏桶不占用原有箱桶、祭坛、封印和考古位置。只在区块生成时放置，不给已生成的区块补桶。直接导入单个 NBT 模板不会执行整座结构的藏宝逻辑。
- **1.20.1 的原版奖励。** 残断引水渠可开出铁栏杆，沉钟楼和风铃拱门可开出红石灯。它们沿用原版方块的连接和供电规则。
- **奖励分四池。** 保底抽一份补给、一份物资和一项地点特色奖励，另按表中概率加抽一次。下表的加抽概率只在已有藏桶时生效。奖励举例只来自特色池，物品数量及权重见原始战利品表。
- **稀有度按群系分别估算。** 默认主世界选址测算覆盖 5 个种子，每个种子取 640 × 640 区块，共得到 15,143 个有效结构起点。按同群系内各结构的起点数分档。各结构使用固定概率，不随玩家探索次数或世界种子动态调整。不同地形、世界生成配置和其他模组会影响实际遇见结构的频率。

结构名称链接到该建筑的生成配置，奖励举例链接到对应战利品表。废弃探险营地、翻倒的运输车和残破石拱门各有三种布局，表中仅列单次生成的候选数。

## 骸潮遗海

| 结构 | 藏宝概率 | 候选数 | 特色奖励举例 | 加抽概率 |
| --- | ---: | ---: | --- | ---: |
| [遗弃小艇](../src/main/resources/data/caveexpansion/worldgen/structure/abandoned_skiff.json) | 15% | 4 | [钓鱼竿、线、橡木船](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/abandoned_skiff.json) | 20% |
| [海化石台地](../src/main/resources/data/caveexpansion/worldgen/structure/fossil_shelf.json) | 15% | 4 | [古鲸骨块、骨头、菊石页岩](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/fossil_shelf.json) | 18% |
| [帆耳狐穴](../src/main/resources/data/caveexpansion/worldgen/structure/fox_den.json) | 15% | 4 | [兔子皮、甜浆果、兔子脚](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/fox_den.json) | 18% |
| [浮游露池](../src/main/resources/data/caveexpansion/worldgen/structure/jelly_nursery.json) | 15% | 4 | [浮游露、荧光墨囊、玻璃瓶](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/jelly_nursery.json) | 20% |
| [听潮灯塔](../src/main/resources/data/caveexpansion/worldgen/structure/tide_beacon.json) | 15% | 5 | [引港灯、荧石粉、红石粉](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/tide_beacon.json) | 32% |
| [采骨人营地](../src/main/resources/data/caveexpansion/worldgen/structure/bone_divers_camp.json) | 20% | 5 | [古鲸骨块、盐甲片、海晶砂粒](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/bone_divers_camp.json) | 32% |
| [猎骨者哨所](../src/main/resources/data/caveexpansion/worldgen/structure/bonehunter_hideout.json) | 20% | 4 | [箭、沙鳗棘刺、噬骸颚](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/bonehunter_hideout.json) | 24% |
| [断船囚牢](../src/main/resources/data/caveexpansion/worldgen/structure/brig_wreck.json) | 20% | 5 | [锁链、锈锚链环、铁栏杆](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/brig_wreck.json) | 33% |
| [盐铁采掘场](../src/main/resources/data/caveexpansion/worldgen/structure/brine_iron_pit.json) | 20% | 5 | [粗盐铁、盐钢锭、铁轨](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/brine_iron_pit.json) | 33% |
| [残断引水渠](../src/main/resources/data/caveexpansion/worldgen/structure/broken_aqueduct.json) | 20% | 4 | [铁栏杆、铁镐、锁链](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/broken_aqueduct.json) | 22% |
| [漂泊者篝火](../src/main/resources/data/caveexpansion/worldgen/structure/drifters_camp.json) | 20% | 4 | [打火石、海盐、火把](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/drifters_camp.json) | 20% |
| [养珠庭院](../src/main/resources/data/caveexpansion/worldgen/structure/pearl_hatchery.json) | 20% | 5 | [潮珠、珠母片、珠光糖](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/pearl_hatchery.json) | 34% |
| [螺月小祠](../src/main/resources/data/caveexpansion/worldgen/structure/shell_shrine.json) | 20% | 4 | [鹦鹉螺壳、潮珠、珠光糖](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/shell_shrine.json) | 24% |
| [栈道税亭](../src/main/resources/data/caveexpansion/worldgen/structure/toll_booth.json) | 20% | 4 | [绿宝石、金锭、纸](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/toll_booth.json) | 22% |
| [鲸落遗骸](../src/main/resources/data/caveexpansion/worldgen/structure/whale_fall.json) | 20% | 5 | [鲸鸣髓晶、鲸灵之泪、古鲸骨块](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/whale_fall.json) | 58% |
| [风铃拱门](../src/main/resources/data/caveexpansion/worldgen/structure/windchime_arch.json) | 20% | 4 | [哨笛芦、紫水晶碎片、音符盒](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/windchime_arch.json) | 22% |
| [日晒盐场](../src/main/resources/data/caveexpansion/worldgen/structure/evaporation_pans.json) | 25% | 5 | [海盐、盐晶花、晒盐盆](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/evaporation_pans.json) | 30% |
| [悬索礼拜堂](../src/main/resources/data/caveexpansion/worldgen/structure/hanging_chapel.json) | 25% | 5 | [紫水晶簇、灵魂灯笼、蓝色蜡烛](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/hanging_chapel.json) | 38% |
| [盐帆港](../src/main/resources/data/caveexpansion/worldgen/structure/saltwind_harbor.json) | 25% | 5 | [潮纹币、命名牌、盐钢斧](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/saltwind_harbor.json) | 42% |
| [海图馆](../src/main/resources/data/caveexpansion/worldgen/structure/chart_house.json) | 30% | 5 | [空地图、指南针、书与笔](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/chart_house.json) | 38% |
| [王冠礁](../src/main/resources/data/caveexpansion/worldgen/structure/crown_reef.json) | 30% | 5 | [晚霞海扇、潮珠、晚霞礁石](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/crown_reef.json) | 50% |
| [沉钟楼](../src/main/resources/data/caveexpansion/worldgen/structure/sunken_belfry.json) | 30% | 5 | [钟、红石灯、紫水晶块](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/sunken_belfry.json) | 52% |
| [三潮密库](../src/main/resources/data/caveexpansion/worldgen/structure/tide_vault.json) | 30% | 5 | [潮纹币、海晶灯、潮珠](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/tide_vault.json) | 42% |
| [浮空船市](../src/main/resources/data/caveexpansion/worldgen/structure/high_flotilla.json) | 35% | 5 | [潮纹币、星帆鱼、钓鱼竿（附魔）](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/high_flotilla.json) | 46% |
| [掠潮船坞](../src/main/resources/data/caveexpansion/worldgen/structure/privateer_drydock.json) | 35% | 5 | [锈锚链环、盐钢弯刀（附魔）、箭](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/privateer_drydock.json) | 42% |
| [搁浅的远航船](../src/main/resources/data/caveexpansion/worldgen/structure/stranded_galleon.json) | 35% | 5 | [潮纹币、指南针、金苹果](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/stranded_galleon.json) | 45% |
| [观潮星台](../src/main/resources/data/caveexpansion/worldgen/structure/tide_observatory.json) | 40% | 5 | [望远镜、时钟、紫水晶簇](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/tide_observatory.json) | 55% |
| [鲸骨圣堂](../src/main/resources/data/caveexpansion/worldgen/structure/whalebone_cathedral.json) | 40% | 5 | [鲸鸣髓晶、鲸灵之泪、回潮螺](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/whalebone_cathedral.json) | 55% |
| [归航升降井](../src/main/resources/data/caveexpansion/worldgen/structure/tide_lift.json) | 75% | 5 | [锁链、黏液球、红石粉](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/tide_lift.json) | 42% |

## 倒悬森林

| 结构 | 藏宝概率 | 候选数 | 特色奖励举例 | 加抽概率 |
| --- | ---: | ---: | --- | ---: |
| [废弃树屋](../src/main/resources/data/caveexpansion/worldgen/structure/abandoned_treehouse.json) | 10% | 5 | [蛛丝绳、星灯果串灯、攀蜥趾垫](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/abandoned_treehouse.json) | 24% |
| [林冠集市](../src/main/resources/data/caveexpansion/worldgen/structure/canopy_market.json) | 10% | 5 | [蛛丝绳、命名牌、星灯果灯笼](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/canopy_market.json) | 38% |
| [林间哨塔](../src/main/resources/data/caveexpansion/worldgen/structure/forest_watchtower.json) | 10% | 4 | [光灵箭、弓（附魔）、望远镜](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/forest_watchtower.json) | 28% |
| [悬灯驿站](../src/main/resources/data/caveexpansion/worldgen/structure/lantern_waystation.json) | 10% | 6 | [星灯果、星灯果串灯、暮羽](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/lantern_waystation.json) | 38% |
| [苔耳试炼场](../src/main/resources/data/caveexpansion/worldgen/structure/mosskin_ring.json) | 15% | 5 | [苔耳箭袋、光灵箭、弓（附魔）](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/mosskin_ring.json) | 40% |
| [翻倒的运输车](../src/main/resources/data/caveexpansion/worldgen/structure/overturned_cart.json) | 15% | 3 | [铁轨、干草捆、铁粒](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/overturned_cart.json) | 18% |
| [星灯祭坛](../src/main/resources/data/caveexpansion/worldgen/structure/starlight_altar.json) | 15% | 5 | [荧光鳞粉、星灯果串灯、紫水晶簇](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/starlight_altar.json) | 38% |
| [残破石拱门](../src/main/resources/data/caveexpansion/worldgen/structure/broken_arch.json) | 20% | 3 | [苔石砖、月光铃兰、荧光墨囊](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/broken_arch.json) | 20% |
| [巨型鸟巢](../src/main/resources/data/caveexpansion/worldgen/structure/giant_bird_nest.json) | 25% | 5 | [暮羽、鸡蛋、干草捆](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/giant_bird_nest.json) | 28% |
| [苔灯矿井](../src/main/resources/data/caveexpansion/worldgen/structure/mosslight_mine.json) | 25% | 6 | [粗星银、动力铁轨、激活铁轨](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/mosslight_mine.json) | 34% |
| [苔灯村](../src/main/resources/data/caveexpansion/worldgen/structure/mosslight_village.json) | 25% | 6 | [琥珀菌菇、荧光鳞粉、星灯果灯笼](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/mosslight_village.json) | 34% |
| [星根天井](../src/main/resources/data/caveexpansion/worldgen/structure/starroot_skylight.json) | 25% | 6 | [蛛丝绳、回响耳膜、星灯果灯笼](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/starroot_skylight.json) | 33% |
| [废弃探险营地](../src/main/resources/data/caveexpansion/worldgen/structure/abandoned_camp.json) | 30% | 3 | [火把、皮革、打火石](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/abandoned_camp.json) | 20% |
| [采菌小屋](../src/main/resources/data/caveexpansion/worldgen/structure/mushroom_cottage.json) | 30% | 4 | [琥珀菌菇、灯火菌褶、红色蘑菇](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/mushroom_cottage.json) | 22% |
| [苔耳树冠聚落](../src/main/resources/data/caveexpansion/worldgen/structure/canopy_hamlet.json) | 35% | 6 | [星灯果串灯、垂钓蛛丝、暮羽](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/canopy_hamlet.json) | 42% |
| [废弃升降机](../src/main/resources/data/caveexpansion/worldgen/structure/broken_lift.json) | 40% | 4 | [锁链、蛛丝绳、攀蜥趾垫](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/broken_lift.json) | 25% |
| [被侵蚀的村舍](../src/main/resources/data/caveexpansion/worldgen/structure/infested_cottage.json) | 40% | 4 | [垂钓蛛丝、缚毒蛛牙、蜘蛛网](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/infested_cottage.json) | 26% |
| [巨型虫巢](../src/main/resources/data/caveexpansion/worldgen/structure/giant_insect_nest.json) | 45% | 6 | [垂钓蛛丝、巨甲断颚、缚毒蛛牙](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/giant_insect_nest.json) | 43% |
| [荧湖渔屋](../src/main/resources/data/caveexpansion/worldgen/structure/glowlake_fishery.json) | 45% | 4 | [钓鱼竿（附魔）、荧光墨囊、荧藻岩](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/glowlake_fishery.json) | 32% |
| [流浪商队](../src/main/resources/data/caveexpansion/worldgen/structure/traveling_caravan.json) | 45% | 4 | [命名牌、皮革、拴绳](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/traveling_caravan.json) | 30% |
| [地下墓园](../src/main/resources/data/caveexpansion/worldgen/structure/buried_cemetery.json) | 50% | 5 | [灵魂灯笼、刷子、蜡烛](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/buried_cemetery.json) | 46% |
| [伐木营地](../src/main/resources/data/caveexpansion/worldgen/structure/logging_camp.json) | 50% | 5 | [暮青原木、木炭、铁斧（附魔）](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/logging_camp.json) | 26% |
| [腐木伐木场](../src/main/resources/data/caveexpansion/worldgen/structure/rotwood_lumberyard.json) | 50% | 5 | [腐朽暮青原木、腐木甲片、巨甲断颚](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/rotwood_lumberyard.json) | 35% |
| [星银古殿](../src/main/resources/data/caveexpansion/worldgen/structure/starsilver_palace.json) | 50% | 6 | [星银纹砖、附魔书、星银头盔（附魔）](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/starsilver_palace.json) | 58% |
| [古树庭院](../src/main/resources/data/caveexpansion/worldgen/structure/ancient_tree_courtyard.json) | 60% | 5 | [鹿角苔、月光铃兰、星灯果串灯](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/ancient_tree_courtyard.json) | 46% |
| [暮青战塔](../src/main/resources/data/caveexpansion/worldgen/structure/gloam_battle_tower.json) | 65% | 6 | [光灵箭、盾牌、金苹果](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/gloam_battle_tower.json) | 50% |
| [荧湖沉船](../src/main/resources/data/caveexpansion/worldgen/structure/glowlake_wreck.json) | 65% | 4 | [海晶碎片、钓鱼竿（附魔）、鹦鹉螺壳](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/glowlake_wreck.json) | 38% |
| [独立牧场](../src/main/resources/data/caveexpansion/worldgen/structure/mosskin_ranch.json) | 65% | 5 | [鹿角苔、小麦植株、蜜脾](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/mosskin_ranch.json) | 34% |
| [沉没神殿](../src/main/resources/data/caveexpansion/worldgen/structure/sunken_temple.json) | 75% | 5 | [海晶灯、鹦鹉螺壳、荧藻岩](../src/main/resources/data/caveexpansion/loot_tables/chests/hidden/sunken_temple.json) | 52% |

## 调整藏点

每份结构定义的 `hidden_cache` 字段独立生效。把 `chance` 设为 0 可禁用这座结构的藏桶，设为 1 可在新生成的结构中检查点位。移除整个字段也可禁用。修改世界生成配置后需重新载入世界。

`loot_table` 指向完整的战利品表 ID。`spots` 以模板 ID 分组，`pos` 为原始模板内的局部坐标，`block` 填该处未经处理的原方块 ID。生成时会跟随片段旋转并核对换材后的方块。若模板变化导致材质不符、目标不再是完整可破坏方块或已有方块实体，就跳过这次放置。
