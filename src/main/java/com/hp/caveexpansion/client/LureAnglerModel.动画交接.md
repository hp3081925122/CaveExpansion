# 灯诱鮟鱇动作

同目录的 `LureAnglerModel.java` 是模型源文件，贴图位于 `assets/caveexpansion/textures/entity/lure_angler.png`。前方为 -Z，背部为 -Y，转角以弧度计。

body 轴 (0,16,0)，teeth 下颚沿 -Z 长8，tail 后尾，pole 轴 (0,-5.5,0)，子灯 glow 悬在前方。fins[0] 在正 X。正常浮动周期 56刻，尾摆周期31刻。BECKON=1 时用27刻抬起诱灯，逐渐增大并脉动，发力逼近；DIM=2 失去注意后 28 刻诱灯收缩，身体侧歪。近战用 mob.getAttackAnim(age-mob.tickCount) 张合下颚。验收看灯柄与灯球相接，腹部与鳍可辨。
