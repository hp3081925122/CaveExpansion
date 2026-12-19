# 巡港海象动作

同目录的 `HarborGuardModel.java` 是模型源文件，贴图位于 `assets/caveexpansion/textures/entity/harbor_guard.png`。前方为 -Z，背部为 -Y，转角以弧度计。

实体 HarborGuard，头轴 (0,3,0)，低头不超 0.3，左右看不超 0.65，防止长牙穿胸。legs[0]、arms[0] 都在正 X，stride×0.67，腿幅 0.85，手幅 0.3。手臂前举用负 X 旋转。arms[0] 始终握盾，buckler 在手前，反向抵消手臂俯仰。arms[1] 持长矛，spear 在手前，常态枪尖指向 -Y，沿 +X 转向 -Z。攻击使用 mob.getAttackAnim(age-mob.tickCount)，0 到 1 约 6 刻，先后收，三分之一到三分之二向前刺，余下复位。移动时武器底端不插地，警戒时略抬盾。
验收看空闲、挥刺峰值、收手是否穿盾，矛尖高度和握把。
