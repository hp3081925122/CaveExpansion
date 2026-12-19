# 盐壳伏兽动作

同目录的 `SaltMimicModel.java` 是模型源文件，贴图位于 `assets/caveexpansion/textures/entity/salt_mimic.png`。前方为 -Z，背部为 -Y，转角以弧度计。

初始 SEALED=0 闭壳，lid 与 face 均在 y19，也是背铰链，feet 隐藏。CRACK=1 时 t=mob.elapsed()+age-mob.tickCount，14刻逐渐站起（y19 到 y15，脚从底下伸出，feet 轴18.8），前沿绕局部 X 负转抬起 0.55，前 9 刻小幅抖。OPEN=2 时走路左右错相，limbs[0,2] 在正 X，0、1 是前脚。mob.getAttackAnim(age-mob.tickCount) 咬时快速合盖。REEL=3 为镐击硬直28刻，开盖到0.82左右摇晃。验收检查待机闭缝、露出眼睛与脚接地。
