package com.ybb.mes.tenant.dev.service;

import com.ybb.mes.tenant.dev.model.dto.DevCraftImageSaveReq;
import com.ybb.mes.tenant.dev.model.dto.DevLayoutSaveReq;
import com.ybb.mes.tenant.dev.model.entity.DevLayoutCraftImage;
import com.ybb.mes.tenant.dev.model.entity.DevLayoutStyleDesc;

import java.util.List;

/**
 * 制版设计与款式工艺业务
 */
public interface DevLayoutService {

    DevLayoutStyleDesc get(Long projectId);

    DevLayoutStyleDesc save(DevLayoutSaveReq req);

    /** 一键提交审版：review_status -> PENDING */
    void submitReview(Long projectId);

    List<DevLayoutCraftImage> craftImages(Long projectId);

    Long saveCraftImage(DevCraftImageSaveReq req);

    void deleteCraftImage(Long imageId);
}
