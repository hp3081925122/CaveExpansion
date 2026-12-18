# 守灯人动作

同目录的 `BeaconKeeperModel.java` 是模型源文件，贴图位于 `assets/caveexpansion/textures/entity/beacon_keeper.png`。前方为 -Z，背部为 -Y，转角以弧度计。

实体 TideMerchant。头轴 (0,5,-0.5)，左右 0.67，俯仰 0.4。步态 stride×0.8，短腿 feet[0] 在正 X，行走幅度 0.63。两翼 wings[0] 在正 X，始终朝前抬约 0.95 并略外展，翼下灯 lamp 绕 (0,10,0) 反相抵消翼转，周期 58 刻自然缓摆，灯底不穿地。wings[1] 放松，交谈 waving() 由 20 减到 0 时抬起扇两次。tail 小尾伸向 +Z，步行时略上扬。
验收看灯的下摆与翅膀、脚掌接触和翅膀复位。
