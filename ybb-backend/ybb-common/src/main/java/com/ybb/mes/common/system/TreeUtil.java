package com.ybb.mes.common.system;

import com.ybb.mes.common.system.entity.SysDept;
import com.ybb.mes.common.system.entity.SysMenu;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 树结构组装工具
 */
public final class TreeUtil {

    private TreeUtil() {
    }

    public static List<SysMenu> buildMenuTree(List<SysMenu> menus) {
        Map<Long, SysMenu> nodeMap = new LinkedHashMap<>();
        for (SysMenu menu : menus) {
            menu.setChildren(new ArrayList<>());
            nodeMap.put(menu.getId(), menu);
        }
        List<SysMenu> roots = new ArrayList<>();
        for (SysMenu menu : menus) {
            SysMenu parent = menu.getParentId() == null ? null : nodeMap.get(menu.getParentId());
            if (menu.getParentId() == null || menu.getParentId() == 0L || parent == null) {
                roots.add(menu);
            } else {
                parent.getChildren().add(menu);
            }
        }
        sortMenus(roots);
        return roots;
    }

    public static List<SysDept> buildDeptTree(List<SysDept> depts) {
        Map<Long, SysDept> nodeMap = new LinkedHashMap<>();
        for (SysDept dept : depts) {
            dept.setChildren(new ArrayList<>());
            nodeMap.put(dept.getId(), dept);
        }
        List<SysDept> roots = new ArrayList<>();
        for (SysDept dept : depts) {
            SysDept parent = dept.getParentId() == null ? null : nodeMap.get(dept.getParentId());
            if (dept.getParentId() == null || dept.getParentId() == 0L || parent == null) {
                roots.add(dept);
            } else {
                parent.getChildren().add(dept);
            }
        }
        sortDepts(roots);
        return roots;
    }

    private static void sortMenus(List<SysMenu> nodes) {
        nodes.sort((a, b) -> compareSort(a.getSortNo(), b.getSortNo(), a.getId(), b.getId()));
        for (SysMenu node : nodes) {
            sortMenus(node.getChildren());
        }
    }

    private static void sortDepts(List<SysDept> nodes) {
        nodes.sort((a, b) -> compareSort(a.getSortNo(), b.getSortNo(), a.getId(), b.getId()));
        for (SysDept node : nodes) {
            sortDepts(node.getChildren());
        }
    }

    private static int compareSort(Integer sortA, Integer sortB, Long idA, Long idB) {
        int left = sortA == null ? Integer.MAX_VALUE : sortA;
        int right = sortB == null ? Integer.MAX_VALUE : sortB;
        if (left != right) {
            return Integer.compare(left, right);
        }
        return Long.compare(idA == null ? 0L : idA, idB == null ? 0L : idB);
    }
}
