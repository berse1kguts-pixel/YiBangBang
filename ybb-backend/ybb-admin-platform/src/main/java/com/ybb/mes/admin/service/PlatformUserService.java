package com.ybb.mes.admin.service;

import com.ybb.mes.admin.model.dto.PlatformUserSaveReq;
import com.ybb.mes.admin.model.vo.PlatformUserVO;
import com.ybb.mes.common.result.PageResult;

public interface PlatformUserService {

    PageResult<PlatformUserVO> page(long current, long size, String keyword, Integer status);

    void create(PlatformUserSaveReq req);

    void update(Long id, PlatformUserSaveReq req);

    void resetPassword(Long id, String password);

    void updateStatus(Long id, Integer status);

    void delete(Long id);
}
