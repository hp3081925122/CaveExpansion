# 采骨潜士动作

同目录的 `BoneDiverModel.java` 是模型源文件，贴图位于 `assets/caveexpansion/textures/entity/bone_diver.png`。前方为 -Z，背部为 -Y，转角以弧度计。

实体 TideMerchant。铜盔 dome 轴 (0,5.5,0)，随头左右偏 0.6、俯仰 0.23。背罐 tank 轴 (0,7,4)，与呼吸同相上下移 0.12，约 64 刻。步态沉重，stride×0.62，boots[0] 在正 X，幅度 0.7。arms 同侧与脚反相 0.46，平时略向外。waving() 从 20 到 0，点头加负 X 侧手臂敬礼一次，前后自然归位。
验收看头盔和领口不分离，背罐贴背，鞋尖跟腿转。
