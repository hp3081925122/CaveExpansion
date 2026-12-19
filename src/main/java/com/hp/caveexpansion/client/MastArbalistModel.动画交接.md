# 桅哨弩手动作

同目录的 `MastArbalistModel.java` 是模型源文件，贴图位于 `assets/caveexpansion/textures/entity/mast_arbalist.png`。前方为 -Z，背部为 -Y，转角以弧度计。

头 (0,3,0)，步幅 stride×0.65，feet[0] 在正 X，arms[0] 同侧托住弩，arms[1] 握扳机。头下有三条触须 beard，30刻错相摆动。弩 bow 轴 (-1.8,6,0)，空闲向下 0.62，action()==1 时前10刻端平，瞄准目标俯仰。t=mob.elapsed()+age-mob.tickCount，第 18、29 刻两箭，发射后 3 刻枪托后坐，bolt 暂隐，string 拉伸复位，37刻结束。验收看双手贴弩、上弦和前端方向。
