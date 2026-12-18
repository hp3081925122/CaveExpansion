# 盐帆民与落难者动作

同目录的 `SaltfarerModel.java` 是模型源文件，贴图位于 `assets/caveexpansion/textures/entity/saltfarer.png`。前方为 -Z，背部为 -Y，转角以弧度计。

落难者另用 castaway.png。TideMerchant 头轴 (0,8,-0.4)，头左右不超 0.82、俯仰不超 0.45。帽子随头，hats[0..6] 对应 job() 前七项，SURVIVOR 用 hats[7]。rope 只在 bound() 可见。
胳膊 arms[0] 在 +X，脚 feet[0] 同侧，步态 stride×0.72，脚幅 0.86，手臂反相 0.55。尾巴 tail 从背往 +Z，向下垂约 0.55，左右扫动周期 54 刻。受缚时双臂前抱，停止步态。waving() 从 20 减至 0，前后缓入缓出，抬起负 X 侧手臂，在头侧挥两次。
验收时看两种贴图、职业切换、绳结和挥手结束不残留。
