# 锈锚水手动作

同目录的 `RustMarinerModel.java` 是模型源文件，贴图位于 `assets/caveexpansion/textures/entity/rust_mariner.png`。前方为 -Z，背部为 -Y，转角以弧度计。

头轴 (0,1.5,-1) 左右 0.78、俯仰 0.44。四肢步幅 stride×0.65，legs[0] 在正 X，arms[0] 同侧，步态反相。平时 arms[1] 拖锚，arms[0] 用 mob.getAttackAnim(age-mob.tickCount) 近攻击。action()==1 时 CAST=15 刻前摇抬手，CAST 到 RETURN=21 抛出，RECOVER=29 拉回，jaw 张口。t=mob.elapsed()+age-mob.tickCount，锚弹出格数为 mob.reach(t)，模型渲染倍率1。anchor 从 (-6.5,10,-8) 向 (0,7,-16*reach) 伸出，rope (0,7,-5) 长度 16，用 zScale 控制，未抛出时隐藏。动画验收时看锚与链根和复位。
