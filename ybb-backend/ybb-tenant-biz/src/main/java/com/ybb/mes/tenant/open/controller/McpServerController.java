package com.ybb.mes.tenant.open.controller;

import com.alibaba.fastjson2.JSON;
import com.ybb.mes.common.open.OpenPrincipal;
import com.ybb.mes.common.open.OpenScope;
import com.ybb.mes.tenant.open.auth.OpenContext;
import com.ybb.mes.tenant.open.service.OpenDataService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * 标准 MCP Server 端点（Streamable HTTP / JSON-RPC 2.0）
 * <p>复用数据开放中心能力与 OAuth 2.0 授权，一厂一授权即可对接 Claude / Cursor / Dify 等智能体。
 */
@Slf4j
@Tag(name = "数据开放中心 - MCP Server")
@RestController
@RequestMapping("/api/open/mcp")
@RequiredArgsConstructor
public class McpServerController {

    private static final String CHANNEL = "MCP";
    private static final String PROTOCOL_VERSION = "2024-11-05";

    private final OpenDataService openDataService;

    @Operation(summary = "MCP Server 元信息探针")
    @GetMapping
    public Map<String, Object> info() {
        OpenPrincipal principal = OpenContext.get();
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("name", "ybb-mes-mcp");
        info.put("version", "1.0.0");
        info.put("protocolVersion", PROTOCOL_VERSION);
        info.put("tenantId", principal != null ? principal.getTenantId() : null);
        info.put("scopes", principal != null ? principal.getScopes() : Set.of());
        return info;
    }

    @Operation(summary = "MCP JSON-RPC 2.0 统一处理入口 (Streamable HTTP)")
    @PostMapping
    public ResponseEntity<Map<String, Object>> handleRpc(@RequestBody Map<String, Object> request) {
        Object id = request.get("id");
        String method = String.valueOf(request.getOrDefault("method", ""));

        if ("notifications/initialized".equals(method) || "notifications/cancelled".equals(method)) {
            return ResponseEntity.status(HttpStatus.ACCEPTED).build();
        }

        try {
            Object result = switch (method) {
                case "initialize" -> buildInitializeResult();
                case "ping" -> Map.of();
                case "tools/list" -> Map.of("tools", buildVisibleTools());
                case "tools/call" -> executeToolCall(asMap(request.get("params")));
                default -> throw new IllegalArgumentException("不支持的 MCP method: " + method);
            };
            return ResponseEntity.ok(rpcSuccess(id, result));
        } catch (Exception ex) {
            log.warn("[MCP] 调用异常 method={}, err={}", method, ex.getMessage());
            return ResponseEntity.ok(rpcError(id, -32603, ex.getMessage()));
        }
    }

    private Map<String, Object> buildInitializeResult() {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("protocolVersion", PROTOCOL_VERSION);
        res.put("capabilities", Map.of("tools", Map.of("listChanged", false)));
        res.put("serverInfo", Map.of(
                "name", "ybb-mes-mcp",
                "version", "1.0.0"
        ));
        res.put("instructions", "衣帮帮制衣 MES 智能助手服务：仅暴露当前工厂授权范围内的只读经营、订单、库存与质检查询能力。");
        return res;
    }

    private List<Map<String, Object>> buildVisibleTools() {
        OpenPrincipal principal = OpenContext.get();
        List<Map<String, Object>> tools = new ArrayList<>();

        if (principal == null || principal.hasScope(OpenScope.BOARD_READ)) {
            tools.add(toolDef(
                    "get_factory_boss_board",
                    "获取全厂老板经营概览：包含本月准时交付率、应交/已交订单数、在手订单数、已逾期数、今日产出件数、全厂质检合格率及3天内交期风险订单明细。",
                    Map.of("type", "object", "properties", Map.of())
            ));
            tools.add(toolDef(
                    "get_workshop_manager_board",
                    "获取车间主任生产大盘：包含未排产订单、7天内到期订单、各工段在制扎数与全量在制订单进度。",
                    Map.of("type", "object", "properties", Map.of())
            ));
        }

        if (principal == null || principal.hasScope(OpenScope.ORDER_READ)) {
            tools.add(toolDef(
                    "query_production_tasks",
                    "查询生产任务单列表（含金蝶任务单号、关联销售单号、款式摘要、数量、接收状态、计划开完工日期）。",
                    Map.of(
                            "type", "object",
                            "properties", Map.of(
                                    "keyword", Map.of("type", "string", "description", "可选，按任务单号或销售单号模糊查询"),
                                    "acceptStatus", Map.of("type", "string", "description", "可选，接收状态：PENDING-待接收, ACCEPTED-已接收, REJECTED-已退回"),
                                    "limit", Map.of("type", "integer", "description", "返回条数上限，默认10，最大20")
                            )
                    )
            ));
        }

        if (principal == null || principal.hasScope(OpenScope.PRODUCT_READ)) {
            tools.add(toolDef(
                    "query_products",
                    "查询商品与物料档案（含编码、名称、规格型号、所属分类、计量单位及条码）。",
                    Map.of(
                            "type", "object",
                            "properties", Map.of(
                                    "keyword", Map.of("type", "string", "description", "可选，按商品编码、名称或条码搜索"),
                                    "limit", Map.of("type", "integer", "description", "返回条数上限，默认10，最大20")
                            )
                    )
            ));
        }

        if (principal == null || principal.hasScope(OpenScope.INVENTORY_READ)) {
            tools.add(toolDef(
                    "query_realtime_inventory",
                    "查询金蝶物料实时即时库存与可用库存（按物料编码/名称模糊检索）。",
                    Map.of(
                            "type", "object",
                            "properties", Map.of(
                                    "keyword", Map.of("type", "string", "description", "可选，按物料编码或名称过滤"),
                                    "limit", Map.of("type", "integer", "description", "返回条数上限，默认10，最大20")
                            )
                    )
            ));
        }

        if (principal == null || principal.hasScope(OpenScope.QC_READ)) {
            tools.add(toolDef(
                    "query_qc_summary",
                    "查询近N日全厂质检汇总统计：包含总检验数、合格/返修/报废/待检数量、合格率及最近不合格明细。",
                    Map.of(
                            "type", "object",
                            "properties", Map.of(
                                    "days", Map.of("type", "integer", "description", "统计天数，默认7天，最大90天")
                            )
                    )
            ));
        }
        return tools;
    }

    private Map<String, Object> executeToolCall(Map<String, Object> params) {
        String toolName = String.valueOf(params.getOrDefault("name", ""));
        Map<String, Object> args = asMap(params.get("arguments"));

        try {
            Object payload = switch (toolName) {
                case "get_factory_boss_board" -> openDataService.getBossBoard(CHANNEL, toolName);
                case "get_workshop_manager_board" -> openDataService.getManagerBoard(CHANNEL, toolName);
                case "query_production_tasks" -> openDataService.queryTasks(
                        CHANNEL, toolName,
                        strArg(args, "keyword"),
                        strArg(args, "acceptStatus"),
                        intArg(args, "limit"));
                case "query_products" -> openDataService.queryProducts(
                        CHANNEL, toolName,
                        strArg(args, "keyword"),
                        intArg(args, "limit"));
                case "query_realtime_inventory" -> openDataService.queryInventory(
                        CHANNEL, toolName,
                        strArg(args, "keyword"),
                        intArg(args, "limit"));
                case "query_qc_summary" -> openDataService.queryQcSummary(
                        CHANNEL, toolName,
                        intArg(args, "days"));
                default -> throw new IllegalArgumentException("未知的 MCP 工具: " + toolName);
            };
            return Map.of(
                    "content", List.of(Map.of("type", "text", "text", JSON.toJSONString(payload))),
                    "isError", false
            );
        } catch (Exception ex) {
            return Map.of(
                    "content", List.of(Map.of("type", "text", "text", "工具执行失败: " + ex.getMessage())),
                    "isError", true
            );
        }
    }

    private Map<String, Object> toolDef(String name, String description, Map<String, Object> inputSchema) {
        Map<String, Object> tool = new LinkedHashMap<>();
        tool.put("name", name);
        tool.put("description", description);
        tool.put("inputSchema", inputSchema);
        return tool;
    }

    private Map<String, Object> rpcSuccess(Object id, Object result) {
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("jsonrpc", "2.0");
        resp.put("id", id);
        resp.put("result", result);
        return resp;
    }

    private Map<String, Object> rpcError(Object id, int code, String message) {
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("jsonrpc", "2.0");
        resp.put("id", id);
        resp.put("error", Map.of("code", code, "message", message != null ? message : "error"));
        return resp;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> asMap(Object obj) {
        if (obj instanceof Map<?, ?> map) {
            return (Map<String, Object>) map;
        }
        return Map.of();
    }

    private String strArg(Map<String, Object> args, String key) {
        Object val = args.get(key);
        return val != null ? String.valueOf(val) : null;
    }

    private Integer intArg(Map<String, Object> args, String key) {
        Object val = args.get(key);
        if (val == null) {
            return null;
        }
        if (val instanceof Number n) {
            return n.intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(val));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
