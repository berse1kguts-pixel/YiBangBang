package com.ybb.mes.admin.service;

import com.ybb.mes.admin.model.dto.MenuSaveReq;
import com.ybb.mes.common.system.entity.SysMenu;

import java.util.List;

public interface MenuManageService {

    List<SysMenu> tree();

    void create(MenuSaveReq req);

    void update(Long id, MenuSaveReq req);

    void delete(Long id);
}
