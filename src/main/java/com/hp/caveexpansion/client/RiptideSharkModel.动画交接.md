# 浪影鲨动作

同目录的 `RiptideSharkModel.java` 是模型源文件，贴图位于 `assets/caveexpansion/textures/entity/riptide_shark.png`。前方为 -Z，背部为 -Y，转角以弧度计。

trunk 轴 (0,16,0)，jaw 支点在 -8，tail 支点 +9，fluke 在尾后 8，fins[0] 在正 X。尾摆周期 24 刻，尾叶迟 0.8 弧度，左右胸鳍反向，俯仰随 getDeltaMovement().y。TRACK=1 锁定 23 刻，减慢摆速，张嘴。RUSH=2 最长16刻，体态拉平后咬，VEER=3 逃逸22刻抬头转弯。验收看游泳方向与嘴部闭合。
