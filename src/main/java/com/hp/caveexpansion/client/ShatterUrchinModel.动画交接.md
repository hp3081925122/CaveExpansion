# 碎骨海胆动作

同目录的 `ShatterUrchinModel.java` 是模型源文件，贴图位于 `assets/caveexpansion/textures/entity/shatter_urchin.png`。前方为 -Z，背部为 -Y，转角以弧度计。

orb 轴 (0,17,0)，pupil 在前面，按年龄 70 刻呼吸。12根 spikes 轴 (0,18,0)，指向各自 -Z 长 12，Y 已设好。6枚 petals 向上，调 xRot 略向外。action()==1 时 t=mob.elapsed()+age-mob.tickCount，第 0-16 刻尖刺向上合拢（负 xRot），核心膨胀，17-19 刻突然沿水平面绽放到半径 3 格，20-33 刻收回。渲染倍率1，长刺用 zScale 4。验收看脉冲半径与跳跃时机。
