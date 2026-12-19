# 沉钟守卫动作

同目录的 `BellWardenModel.java` 是模型源文件，贴图位于 `assets/caveexpansion/textures/entity/bell_warden.png`。前方为 -Z，背部为 -Y，转角以弧度计。

实体 SeaChampion。bell 轴 (0,-3.5,0)，clapper 悬挂在 bell 内轴(0,13,-3.8)，arch 在 (-5.5高度)；arms 和 feet 正 X 对应索引0，沉重步态 stride×0.56。招式 mob.move() 返回 TideMove，有 wind、duration、recovery。t=mob.elapsed()+age-mob.tickCount。HAMMER 与 CLAPPER 在前摇时举起两臂，落锤后回收；TOLL 和 RETURN_TOLL 令钟体以 23 刻周期绕 Z 摇动，钟舌反相偏转、双臂外展。验收钟底可见钟舌，双手与腕部连接自然，头部不超钟楼。
