# 结构测试木棍 · 种子 30819

这条固定路线适用于洞厅选址调整前已生成对应区块的普通主世界。新区块请使用下表的结构 ID 定位，例如 `/locate structure caveexpansion:starsilver_palace`。建议使用创造模式。结构测试木棍已从创造栏隐藏，可用以下命令获取。

```mcfunction
/give @s caveexpansion:structure_test_stick
```

手持木棍右键空气或方块，每次前进一站，冷却半秒。第 29 站之后回到第 1 站。进度保存在物品上，悬停查看下一站，换一根新木棍即可从头开始。右键方块会优先传送，要开箱请先切换物品。

下表按巡游顺序列出每种结构的一处落脚点。传送到方块水平中心，朝向建筑。星银古殿的落点距离地龙约 12 格。旧版已生成的区块、修改世界生成的数据包或其他模组可能改变地形和结构位置。木棍会优先检查原落点，受阻时在附近找可站立的位置，失败时保留进度。

遗迹生成组调整后，新区块的第 11 站和第 24 站可能与表中不同。可用 `/locate structure caveexpansion:broken_arch` 和 `/locate structure caveexpansion:buried_cemetery` 分别定位残破石拱门和地下墓园。

| 站次 | 结构 | 结构 ID | 传送指令 |
| ---: | --- | --- | --- |
| 1 | 星银古殿 | `caveexpansion:starsilver_palace` | `/tp @s -167.5 -42 372.5 180 0` |
| 2 | 苔耳试炼场 | `caveexpansion:mosskin_ring` | `/tp @s -173.5 -37 296.5 -90 0` |
| 3 | 采菌小屋 | `caveexpansion:mushroom_cottage` | `/tp @s -141.5 -45 360.5 -90 0` |
| 4 | 翻倒的运输车 | `caveexpansion:overturned_cart` | `/tp @s -167.5 -40 322.5 0 0` |
| 5 | 星灯祭坛 | `caveexpansion:starlight_altar` | `/tp @s -220.5 8 337.5 -90 0` |
| 6 | 废弃树屋 | `caveexpansion:abandoned_treehouse` | `/tp @s -245.5 12 233.5 -90 0` |
| 7 | 林冠集市 | `caveexpansion:canopy_market` | `/tp @s -303.5 1 406.5 180 0` |
| 8 | 悬灯驿站 | `caveexpansion:lantern_waystation` | `/tp @s -439.5 -44 496.5 180 0` |
| 9 | 苔灯村 | `caveexpansion:mosslight_village` | `/tp @s -551.5 -41 718.5 0 0` |
| 10 | 巨型鸟巢 | `caveexpansion:giant_bird_nest` | `/tp @s -621.5 16 810.5 -104 0` |
| 11 | 残破石拱门 | `caveexpansion:broken_arch` | `/tp @s -669.5 -43 776.5 -90 0` |
| 12 | 苔耳树冠聚落 | `caveexpansion:canopy_hamlet` | `/tp @s -687.5 11 927.5 143 0` |
| 13 | 流浪商队 | `caveexpansion:traveling_caravan` | `/tp @s -615.5 -29 942.5 180 0` |
| 14 | 古树庭院 | `caveexpansion:ancient_tree_courtyard` | `/tp @s -910.5 -38 856.5 -90 0` |
| 15 | 废弃升降机 | `caveexpansion:broken_lift` | `/tp @s -636.5 -40 1384.5 -90 0` |
| 16 | 伐木营地 | `caveexpansion:logging_camp` | `/tp @s -2343.5 -41 1362.5 0 0` |
| 17 | 林间哨塔 | `caveexpansion:forest_watchtower` | `/tp @s 596.5 -44 759.5 -76 0` |
| 18 | 星根天井 | `caveexpansion:starroot_skylight` | `/tp @s 602.5 69 879.5 164 0` |
| 19 | 苔灯矿井 | `caveexpansion:mosslight_mine` | `/tp @s 637.5 -33 924.5 129 0` |
| 20 | 被侵蚀的村舍 | `caveexpansion:infested_cottage` | `/tp @s 984.5 -45 786.5 0 0` |
| 21 | 腐木伐木场 | `caveexpansion:rotwood_lumberyard` | `/tp @s 1137.5 -39 696.5 -90 0` |
| 22 | 废弃探险营地 | `caveexpansion:abandoned_camp` | `/tp @s 1416.5 -39 483.5 0 0` |
| 23 | 荧湖渔屋 | `caveexpansion:glowlake_fishery` | `/tp @s 1304.5 -46 1037.5 180 0` |
| 24 | 地下墓园 | `caveexpansion:buried_cemetery` | `/tp @s 705.5 -32 2344.5 -90 0` |
| 25 | 独立牧场 | `caveexpansion:mosskin_ranch` | `/tp @s 1713.5 -42 2935.5 -82 0` |
| 26 | 沉没神殿 | `caveexpansion:sunken_temple` | `/tp @s 1712.5 -42 3000.5 90 0` |
| 27 | 荧湖沉船 | `caveexpansion:glowlake_wreck` | `/tp @s 2364.5 -46 -1656.5 76 0` |
| 28 | 巨型虫巢 | `caveexpansion:giant_insect_nest` | `/tp @s 1972.5 -35 -1335.5 90 0` |
| 29 | 暮青战塔 | `caveexpansion:gloam_battle_tower` | `/tp @s -513.5 -37 -5943.5 -90 0` |

该坐标对应扩建后新生成的战塔，入口在第一层西侧。用非和平难度、生存或冒险模式靠近中央战印可触发挑战。其他种子可用 `/locate structure caveexpansion:gloam_battle_tower` 查找。
