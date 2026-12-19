# 失航星使动作

同目录的 `LostNavigatorModel.java` 是模型源文件，贴图位于 `assets/caveexpansion/textures/entity/lost_navigator.png`。前方为 -Z，背部为 -Y，转角以弧度计。

实体 SeaChampion。heart 在 (0,4,0)，mask 是心脏子级。背后大圈 meridian 和小圈 orbit 在 XY 平面，中心 needle。左右 sleeves[0] 在正 X。四只 tablets 围绕本体水平旋转。t=mob.elapsed()+age-mob.tickCount。招式 mob.move() 为 TideMove，wind、duration、recovery 均为刻。待机周期 80 刻微微上浮，两轮绕 Z 反向匀转，不随换招跳帧。COMPASS 和 METEORS 向上开臂，MERIDIAN、ECLIPSE 转动加速，悬牌向外张开，主体微微仰头。WAKE、CHANGE 由小到大展开。验收注意围绕半径、复位和转轮角度。
