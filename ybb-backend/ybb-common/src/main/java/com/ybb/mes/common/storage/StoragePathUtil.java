package com.ybb.mes.common.storage;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.io.file.FileNameUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.ybb.mes.common.auth.AuthContext;

import java.util.Date;

/**
 * 存储路径与命名规范工具类
 */
public final class StoragePathUtil {

    private StoragePathUtil() {
    }

    /**
     * 生成规范的多租户业务存储路径
     * 格式: {tenantId}/{category}/{yyyyMM}/{uuid}.{ext}
     */
    public static String buildObjectKey(String category, String originalFilename) {
        String tenantId = AuthContext.tenantId();
        if (StrUtil.isBlank(tenantId)) {
            tenantId = "default";
        }
        String safeCat = StrUtil.isBlank(category) ? "common" : category.trim().toLowerCase();
        String yyyyMM = DateUtil.format(new Date(), "yyyyMM");
        String ext = FileNameUtil.extName(originalFilename);
        String uuid = IdUtil.fastSimpleUUID();
        String fileName = StrUtil.isNotBlank(ext) ? uuid + "." + ext.toLowerCase() : uuid;
        return String.format("%s/%s/%s/%s", tenantId, safeCat, yyyyMM, fileName);
    }
}
