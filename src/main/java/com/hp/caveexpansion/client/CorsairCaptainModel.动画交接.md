# 掠潮船长动作

同目录的 `CorsairCaptainModel.java` 是模型源文件，贴图位于 `assets/caveexpansion/textures/entity/corsair_captain.png`。前方为 -Z，背部为 -Y，转角以弧度计。

实体 SeaChampion。头轴 (0,1,-0.65)，步态 stride×0.65。boots[0] 与左侧身体的 claw 在正X，sword 在负 X，plume 头羽和 cape 随行走、年龄摆动。t=mob.elapsed()+age-mob.tickCount，招式 mob.move() 为 TideMove。SABER、CROSSCUT 抬起 sword，前摇末快速转体横斩。BOARD 压身长刃前刺，注意剑沿局部 -Z，旋转到 -Z 前伸后避开地面。BROADSIDE 举大钳向前开合，pincer 和 claw 保持铰接。
每个技能的 wind 是前摇刻数，duration 是打击刻数，recovery 是复位刻数。验收注意木腿落地、侧面可见刀身、手臂复位。
