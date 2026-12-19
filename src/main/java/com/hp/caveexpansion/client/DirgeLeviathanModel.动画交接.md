# 鲸葬之主动作

左右眉骨 brow 贴在颅骨两侧，垂须 barbel 跟随下颌，鸣唱时向两侧张开。正面应能看到两侧眉骨里的青色魂火。

同目录的 `DirgeLeviathanModel.java` 是模型源文件，贴图位于 `assets/caveexpansion/textures/entity/dirge_leviathan.png`。前方为 -Z，背部为 -Y，转角以弧度计。

实体 SeaChampion。spine 在 (0,10,10)，前移碰撞中心到肩部，武器鲸影沿用几何中心 (0,0,-0.5)，头颅 head，jaw 下颌绕头内轴张嘴，沿 -Z 长21，soul 心脏，horns 角，tail、fin 尾段。flippers[0] 在正 X，ribs 八条肋骨，偶数在正 X。t=mob.elapsed()+age-mob.tickCount。招式 mob.move() 为 TideMove，有 wind、duration、recovery。自然浮动周期 73 刻，尾鳍竖向摆动、胸鳍对称，MAW、BREACH 在起手时张嘴、冲刺合嘴。DIRGE、RIBS、REQUIEM 仰首，肋骨从前到后收张，心脏以 22 刻脉动并向下露出，CHANGE 两角张开。验收头颅、下颚和尾部相连。
