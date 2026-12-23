package com.hp.caveexpansion;

import javax.annotation.Nullable;

// 每个区块只在雕刻到装饰完成期间暂存洞顶高度，避免同坐标的不同维度相互覆盖。
public interface PendingRoof {
    @Nullable
    byte[] caveexpansion$getRoof();

    void caveexpansion$setRoof(@Nullable byte[] heights);
}
