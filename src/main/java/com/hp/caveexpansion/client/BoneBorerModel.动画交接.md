# 噬骸虫动作

同目录的 `BoneBorerModel.java` 是模型源文件，贴图位于 `assets/caveexpansion/textures/entity/bone_borer.png`。前方为 -Z，背部为 -Y，转角以弧度计。

head (0,18,-5)，jaws 一对咬钳沿 -Z，0 在 +X。body 为五节，基础 y=18.5+i*0.55，z=-3+i*3.4，保持邻节相接。claws[0,2,4] 在正X。蠕行由 stride 和 age 小幅摆动。COIL=1 用13刻压缩各节并张钳，LEAP=2 舒展伸钳，DAZED=3 落地21刻伏低晕眩。平时 mob.getAttackAnim(age-mob.tickCount) 咬合。验收看侧面连续和颚的朝向。
