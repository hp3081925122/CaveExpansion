# 礁冠巨蟹动作

同目录的 `ReefCrownModel.java` 是模型源文件，贴图位于 `assets/caveexpansion/textures/entity/reef_crown.png`。前方为 -Z，背部为 -Y，转角以弧度计。

实体 SeaChampion。carapace 在 (0,13,0)，crown 随背甲，eyes 与 elbows、claws、legs 偶数在正 X。八条腿左右交错步行，轻抬后落地，相对初始方向要令前两对向前转，后两对向后转。t=mob.elapsed()+age-mob.tickCount。招式 mob.move() 为 TideMove，wind、duration、recovery 为刻。CLAWS 和 SHEAR 抬起大钳，向外分开后瞬间夹合，上钳 claws 从支点往 -Z 伸，沿 X 负旋转张开。CORAL、REEF_BURST 举起双钳伸出眼睛，抖动背甲，复位。验收步态和抬钳。
