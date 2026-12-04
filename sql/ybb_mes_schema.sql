/*M!999999\- enable the sandbox mode */ 
-- MariaDB dump 10.19  Distrib 10.11.13-MariaDB, for debian-linux-gnu (x86_64)
--
-- Host: localhost    Database: ybb_mes
-- ------------------------------------------------------
-- Server version	8.4.0

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Table structure for table `cut_plan`
--

DROP TABLE IF EXISTS `cut_plan`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8mb4 */;
CREATE TABLE `cut_plan` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `tenant_id` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `cut_plan_no` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '裁剪单号 (如 CUT20261110001)',
  `schedule_id` bigint NOT NULL COMMENT '关联排产单ID',
  `schedule_no` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '关联排产单号',
  `product_number` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '商品编码',
  `product_name` varchar(150) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '商品名称',
  `bom_id` bigint NOT NULL COMMENT '展开配料所用的 BOM ID',
  `plan_cut_qty` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '计划裁剪总件数',
  `actual_cut_qty` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '实际裁剪完成总件数',
  `cut_date` date NOT NULL COMMENT '计划裁剪日期',
  `bed_no` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '裁床床号/编号',
  `layer_count` int NOT NULL DEFAULT '1' COMMENT '拉布层数',
  `status` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'DRAFT' COMMENT '状态: DRAFT-草稿, CONFIRMED-已下达, CUTTING-裁剪中, COMPLETED-裁剪完成',
  `created_by` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_cut_no` (`tenant_id`,`cut_plan_no`),
  KEY `idx_schedule_id` (`tenant_id`,`schedule_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='裁剪计划主表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `cut_plan_item`
--

DROP TABLE IF EXISTS `cut_plan_item`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8mb4 */;
CREATE TABLE `cut_plan_item` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `tenant_id` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `cut_plan_id` bigint NOT NULL COMMENT '关联 cut_plan.id',
  `material_number` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '子件物料编码',
  `material_name` varchar(150) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '子件物料名称',
  `unit_name` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '单位',
  `machinepos` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '用料部位',
  `unit_dosage` decimal(14,6) NOT NULL DEFAULT '0.000000' COMMENT '单件定额用量 (分子/分母*(1+损耗))',
  `req_qty` decimal(14,4) NOT NULL DEFAULT '0.0000' COMMENT '计划需求总量 (单件定额*总件数)',
  `actual_qty` decimal(14,4) NOT NULL DEFAULT '0.0000' COMMENT '实领/实裁用料量',
  `remark` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  KEY `idx_cut_plan_id` (`cut_plan_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='裁剪配料展开明细';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `cut_plan_size`
--

DROP TABLE IF EXISTS `cut_plan_size`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8mb4 */;
CREATE TABLE `cut_plan_size` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `tenant_id` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `cut_plan_id` bigint NOT NULL COMMENT '关联 cut_plan.id',
  `color_code` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '颜色编码',
  `color_name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '颜色名称',
  `size_code` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '尺码编码',
  `plan_qty` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '计划裁剪数',
  `actual_qty` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '实裁数',
  PRIMARY KEY (`id`),
  KEY `idx_cut_plan_size` (`cut_plan_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='裁剪尺码明细';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `equipment`
--

DROP TABLE IF EXISTS `equipment`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8mb4 */;
CREATE TABLE `equipment` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `tenant_id` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `eq_code` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '设备编号 (如 SEW-001)',
  `eq_name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '设备名称 (如 电脑平缝机, 自动裁床)',
  `eq_type` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'SEWING' COMMENT '设备类型：SEWING-缝制 CUTTING-裁剪 IRONING-整烫 PACKING-包装 QUALITY-质检 OTHER-其他',
  `model` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '型号',
  `brand` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '品牌',
  `workshop` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '安装车间',
  `location` varchar(128) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '安装位置',
  `keeper` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '责任人',
  `supplier` varchar(128) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '供应商',
  `purchase_date` date DEFAULT NULL COMMENT '采购日期',
  `enabled_date` date DEFAULT NULL COMMENT '启用日期',
  `status` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'NORMAL' COMMENT '状态: NORMAL-正常, MAINT-维保中, FAULT-故障, SCRAP-报废',
  `remark` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_eq_code` (`tenant_id`,`eq_code`)
) ENGINE=InnoDB AUTO_INCREMENT=10 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='设备台账';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `equipment_inspection`
--

DROP TABLE IF EXISTS `equipment_inspection`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8mb4 */;
CREATE TABLE `equipment_inspection` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `tenant_id` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '租户ID',
  `inspection_no` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '巡检单号',
  `equipment_id` bigint NOT NULL COMMENT '设备ID',
  `eq_code` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '设备编码快照',
  `eq_name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '设备名称快照',
  `inspect_type` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'DAILY' COMMENT '巡检类型：DAILY-日常 WEEKLY-周检 MONTHLY-月检 SPECIAL-专项',
  `inspector` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '巡检人',
  `inspect_time` datetime NOT NULL COMMENT '巡检时间',
  `result` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'NORMAL' COMMENT '巡检结果：NORMAL-正常 ABNORMAL-异常',
  `problem_desc` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '异常描述',
  `handle_status` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '处理状态：PENDING-待处理 DONE-已处理，正常记录为空',
  `handler` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '处理人',
  `handle_time` datetime DEFAULT NULL COMMENT '处理时间',
  `handle_remark` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '处理说明',
  `remark` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_inspection_no` (`tenant_id`,`inspection_no`),
  KEY `idx_tenant_equipment` (`tenant_id`,`equipment_id`),
  KEY `idx_tenant_inspect_time` (`tenant_id`,`inspect_time`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='设备巡检记录';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `inspect_record`
--

DROP TABLE IF EXISTS `inspect_record`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8mb4 */;
CREATE TABLE `inspect_record` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `tenant_id` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `record_no` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '巡检单号',
  `eq_code` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '设备编号',
  `inspect_date` date NOT NULL COMMENT '巡检日期',
  `result` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'OK' COMMENT '巡检结论: OK-正常, ABNORMAL-异常',
  `problem_desc` text COLLATE utf8mb4_unicode_ci COMMENT '异常描述',
  `inspector` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '巡检人',
  `repair_status` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT 'NONE' COMMENT '报修闭环: NONE-无需, PENDING-待处理, REPAIRED-已修复',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_eq_date` (`tenant_id`,`eq_code`,`inspect_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='设备巡点检记录';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `kd_config`
--

DROP TABLE IF EXISTS `kd_config`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8mb4 */;
CREATE TABLE `kd_config` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `tenant_id` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `server_url` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'https://api.kingdee.com' COMMENT 'api gateway',
  `client_id` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT 'client id',
  `sign_secret` varchar(1024) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT 'sign secret (AES encrypted)',
  `domain` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT 'IDC domain',
  `outer_instance_id` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT 'outer instance id',
  `app_key` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT 'app key',
  `app_secret` varchar(1024) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT 'app secret (AES encrypted)',
  `account_id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT 'account id',
  `access_token` varchar(2048) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT 'app token (AES encrypted)',
  `token_expire_time` datetime DEFAULT NULL COMMENT 'Token过期时间',
  `last_sync_time` datetime DEFAULT NULL COMMENT 'last sync auth time',
  `auto_sync_auth` tinyint NOT NULL DEFAULT '1' COMMENT 'auto sync auth',
  `sync_mode` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'AUTO' COMMENT '同步策略模式: AUTO-智能混合(Webhook优先+定时兜底) POLLING_ONLY-纯定时轮询(无公网本地部署)',
  `last_webhook_time` datetime DEFAULT NULL COMMENT '最近一次收到Webhook事件的心跳时间',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态：1-有效 0-无效',
  `remark` varchar(500) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT 'remark',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_config` (`tenant_id`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='金蝶集成连接配置';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `kd_sync_cursor`
--

DROP TABLE IF EXISTS `kd_sync_cursor`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8mb4 */;
CREATE TABLE `kd_sync_cursor` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `tenant_id` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `sync_type` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '同步对象类型: MATERIAL, UNIT, STORE, BOM, MO_TASK',
  `last_modify_time` datetime DEFAULT NULL COMMENT '上次增量同步的最大修改时间游标',
  `last_sync_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '上次执行同步时间',
  `status` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'IDLE' COMMENT '状态: IDLE, RUNNING, FAILED',
  `error_msg` text COLLATE utf8mb4_unicode_ci COMMENT '最近一次异常信息',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_type` (`tenant_id`,`sync_type`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='金蝶增量同步游标记录';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `kd_sync_log`
--

DROP TABLE IF EXISTS `kd_sync_log`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8mb4 */;
CREATE TABLE `kd_sync_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '日志ID',
  `tenant_id` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `sync_type` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '同步对象: MATERIAL, UNIT, STORE, BOM, MO_TASK',
  `trigger_type` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'AUTO' COMMENT '触发类型: AUTO-定时, MANUAL-手动, RETRY-单条重试',
  `sync_mode` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '同步模式：FULL-全量 INCREMENTAL-增量',
  `biz_id` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '对应单据/记录金蝶ID或编码',
  `status` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '执行结果: SUCCESS, FAILED, PARTIAL',
  `total_count` int NOT NULL DEFAULT '0' COMMENT '处理总条数',
  `success_count` int NOT NULL DEFAULT '0' COMMENT '成功条数',
  `fail_count` int NOT NULL DEFAULT '0' COMMENT '失败条数',
  `request_params` text COLLATE utf8mb4_unicode_ci COMMENT '请求参数',
  `response_summary` text COLLATE utf8mb4_unicode_ci COMMENT '响应摘要/错误明细',
  `start_time` datetime NOT NULL COMMENT '开始时间',
  `end_time` datetime DEFAULT NULL COMMENT '结束时间',
  `cost_ms` bigint DEFAULT '0' COMMENT '耗时毫秒',
  PRIMARY KEY (`id`),
  KEY `idx_tenant_type_time` (`tenant_id`,`sync_type`,`start_time`)
) ENGINE=InnoDB AUTO_INCREMENT=83 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='金蝶同步执行日志';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `manpower_assign`
--

DROP TABLE IF EXISTS `manpower_assign`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8mb4 */;
CREATE TABLE `manpower_assign` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `tenant_id` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `schedule_id` bigint NOT NULL COMMENT '排产单ID',
  `team_id` bigint NOT NULL COMMENT '班组ID',
  `work_date` date NOT NULL COMMENT '排班/派工日期',
  `step_code` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '指派工序',
  `worker_name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '人员姓名',
  `assigned_qty` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '分配计划件数',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_assign_date` (`tenant_id`,`work_date`,`team_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='人力分派记录';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `md_aux_type`
--

DROP TABLE IF EXISTS `md_aux_type`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8mb4 */;
CREATE TABLE `md_aux_type` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '本地主键',
  `tenant_id` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `kd_id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '金蝶属性维度内码ID',
  `number` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '维度编码',
  `name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '维度名称',
  `parent_kd_id` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '上级维度金蝶ID',
  `enable` tinyint NOT NULL DEFAULT '1' COMMENT '是否启用：1-是 0-否',
  `sync_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '同步落地时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_kd_id` (`tenant_id`,`kd_id`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='辅助属性维度（金蝶同步）';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `md_aux_value`
--

DROP TABLE IF EXISTS `md_aux_value`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8mb4 */;
CREATE TABLE `md_aux_value` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '本地主键',
  `tenant_id` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `kd_id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '金蝶属性值内码ID',
  `number` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '属性值编码',
  `name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '属性值名称',
  `type_kd_id` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '所属维度金蝶ID',
  `enable` tinyint NOT NULL DEFAULT '1' COMMENT '是否启用：1-是 0-否',
  `sync_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '同步落地时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_kd_id` (`tenant_id`,`kd_id`),
  KEY `idx_tenant_type` (`tenant_id`,`type_kd_id`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='辅助属性值（金蝶同步）';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `md_bom`
--

DROP TABLE IF EXISTS `md_bom`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8mb4 */;
CREATE TABLE `md_bom` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '本地主键',
  `tenant_id` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `kd_id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '金蝶 BOM 内码ID',
  `number` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'BOM 编码',
  `product_number` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '父件商品编码',
  `product_name` varchar(128) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '父件成衣名称',
  `color_name` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '成衣颜色',
  `size_name` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '成衣尺码',
  `product_unit_name` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '父件单位',
  `version` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '1.0' COMMENT 'BOM 版本号',
  `status` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'C' COMMENT '审核状态: C-已审核, A-创建/草稿, B-审核中',
  `enable` tinyint NOT NULL DEFAULT '1' COMMENT '是否启用: 1-启用 0-停用',
  `is_default` tinyint NOT NULL DEFAULT '1' COMMENT '是否默认有效版本: 1-是 0-否',
  `yield` decimal(8,4) NOT NULL DEFAULT '100.0000' COMMENT '成品率(%)',
  `kd_modify_time` datetime DEFAULT NULL COMMENT '金蝶端更新时间',
  `sync_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '同步落地时间',
  `routing_id` bigint DEFAULT NULL COMMENT '关联 MES 工艺路线ID',
  `routing_status` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT 'UNBOUND' COMMENT '工艺状态: UNBOUND-未绑定, BOUND-已绑定, NEED_REVIEW-待核验',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_kd_id` (`tenant_id`,`kd_id`),
  KEY `idx_product_version` (`tenant_id`,`product_number`,`enable`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=8 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='BOM主档';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `md_bom_item`
--

DROP TABLE IF EXISTS `md_bom_item`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8mb4 */;
CREATE TABLE `md_bom_item` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '本地主键',
  `tenant_id` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `bom_id` bigint NOT NULL COMMENT '本地 md_bom.id',
  `seq` int NOT NULL DEFAULT '1' COMMENT '分录行号/项次',
  `material_id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '子件物料金蝶ID',
  `material_number` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '子件物料编码',
  `material_name` varchar(150) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '子件物料名称',
  `material_unit_id` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '子件单位金蝶ID',
  `material_unit_name` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '子件单位名称(join 单位表落地)',
  `aux_prop_id` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '辅助属性组合金蝶ID',
  `aux_prop_name` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '辅助属性组合名称(如 红色/S)',
  `color_name` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '颜色',
  `size_name` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '尺码',
  `dosage_numerator` decimal(14,6) NOT NULL DEFAULT '1.000000' COMMENT '用量分子',
  `dosage_denominator` decimal(14,6) NOT NULL DEFAULT '1.000000' COMMENT '用量分母',
  `scrap` decimal(8,4) NOT NULL DEFAULT '0.0000' COMMENT '损耗率(%)',
  `fixed_loss` decimal(14,6) NOT NULL DEFAULT '0.000000' COMMENT '固定损耗',
  `machinepos` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '用料位置(如 大身/领子/袖口)',
  `model` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '规格型号',
  `material_remark` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '子件备注',
  `sync_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '同步时间',
  PRIMARY KEY (`id`),
  KEY `idx_bom_id` (`bom_id`),
  KEY `idx_material_number` (`tenant_id`,`material_number`)
) ENGINE=InnoDB AUTO_INCREMENT=67 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='BOM用料明细';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `md_category`
--

DROP TABLE IF EXISTS `md_category`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8mb4 */;
CREATE TABLE `md_category` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '本地主键',
  `tenant_id` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `kd_id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '金蝶分类内码ID',
  `parent_kd_id` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '上级分类金蝶ID',
  `number` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '分类编码',
  `name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '分类名称',
  `level` int NOT NULL DEFAULT '1' COMMENT '层级',
  `is_leaf` tinyint NOT NULL DEFAULT '1' COMMENT '是否末级：1-是 0-否',
  `kd_modify_time` datetime DEFAULT NULL COMMENT '金蝶端更新时间',
  `sync_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '同步落地时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_kd_id` (`tenant_id`,`kd_id`),
  KEY `idx_tenant_parent` (`tenant_id`,`parent_kd_id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='商品类别（金蝶同步）';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `md_operation`
--

DROP TABLE IF EXISTS `md_operation`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8mb4 */;
CREATE TABLE `md_operation` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `tenant_id` varchar(32) NOT NULL DEFAULT '1001' COMMENT '租户编号',
  `op_code` varchar(50) NOT NULL COMMENT '工序编码',
  `op_name` varchar(100) NOT NULL COMMENT '工序名称',
  `op_category` varchar(32) NOT NULL DEFAULT 'SEW' COMMENT '工序类别: CUT-裁剪, SEW-车缝, FINISH-后整, PACK-包装',
  `machine_type` varchar(64) DEFAULT NULL COMMENT '适用设备: 平缝机/包缝机/双针车/专机/大烫台/手工',
  `std_man_hour` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '基准标准工时(秒)',
  `default_price` decimal(10,4) NOT NULL DEFAULT '0.0000' COMMENT '基准计件单价(元)',
  `is_qc_point` tinyint NOT NULL DEFAULT '0' COMMENT '是否关键质控点: 1-是, 0-否',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态: 1-正常, 2-已归档',
  `remark` varchar(255) DEFAULT NULL COMMENT '工序要点/备注',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_tenant_op` (`tenant_id`,`status`,`op_category`)
) ENGINE=InnoDB AUTO_INCREMENT=11 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='标准工序库/工艺配置';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `md_process`
--

DROP TABLE IF EXISTS `md_process`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8mb4 */;
CREATE TABLE `md_process` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '工序ID',
  `tenant_id` varchar(32) NOT NULL DEFAULT '1001' COMMENT '租户号',
  `category_id` bigint NOT NULL COMMENT '所属大类ID',
  `process_code` varchar(50) NOT NULL COMMENT '工序编码',
  `process_name` varchar(100) NOT NULL COMMENT '工序名称',
  `std_man_hour` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '参考标准工时(秒)',
  `piece_price` decimal(10,4) NOT NULL DEFAULT '0.0000' COMMENT '参考计件单价(元)',
  `is_qc_point` tinyint NOT NULL DEFAULT '0' COMMENT '是否关键质控点 1-是 0-否',
  `qc_item_codes` text DEFAULT NULL COMMENT '关联质检项编码列表(逗号分隔或JSON)',
  `sort_no` int NOT NULL DEFAULT '0' COMMENT '排序序号',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态 1-启用 0-停用',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `created_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_process_code` (`tenant_id`,`process_code`),
  KEY `idx_tenant_category` (`tenant_id`,`category_id`,`sort_no`)
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='工序字典表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `md_process_category`
--

DROP TABLE IF EXISTS `md_process_category`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8mb4 */;
CREATE TABLE `md_process_category` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '大类ID',
  `tenant_id` varchar(32) NOT NULL DEFAULT '1001' COMMENT '租户号',
  `category_code` varchar(50) NOT NULL COMMENT '大类编码(CUT/SEW/PACK)',
  `category_name` varchar(100) NOT NULL COMMENT '大类名称(裁剪/缝制/包装)',
  `icon` varchar(50) DEFAULT 'tool' COMMENT '图标标识',
  `sort_no` int NOT NULL DEFAULT '0' COMMENT '展示顺序',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态 1-启用 0-停用',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `created_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_category_code` (`tenant_id`,`category_code`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='工艺大类表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `md_product`
--

DROP TABLE IF EXISTS `md_product`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8mb4 */;
CREATE TABLE `md_product` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '本地主键',
  `tenant_id` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `kd_id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '金蝶物料内码ID',
  `number` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '业务编码（金蝶编码，如SP00001/WL001）',
  `name` varchar(150) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '物料/商品名称',
  `short_name` varchar(150) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '商品简称',
  `model` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '规格型号',
  `barcode` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '条形码',
  `check_type` tinyint NOT NULL DEFAULT '1' COMMENT '商品类型：1-普通 2-套装 3-服务',
  `base_unit_id` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '基本单位金蝶ID',
  `base_unit_name` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '基本单位名称',
  `brand_name` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '品牌',
  `stock_id` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '默认仓库金蝶ID',
  `stock_name` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '默认仓库名称',
  `parent_id` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '上级分类金蝶ID',
  `parent_name` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '商品类别名称（金蝶冗余）',
  `parent_number` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '商品类别编码（金蝶冗余）',
  `is_batch` tinyint NOT NULL DEFAULT '0' COMMENT '是否启用批次: 1-是 0-否',
  `is_asst_attr` tinyint NOT NULL DEFAULT '0' COMMENT '是否启用辅助属性: 1-是 0-否',
  `is_pur_inspect` tinyint NOT NULL DEFAULT '0' COMMENT '是否采购检验: 1-是 0-否',
  `is_subm_inspect` tinyint NOT NULL DEFAULT '0' COMMENT '是否委外检验: 1-是 0-否',
  `is_mo_inspect` tinyint NOT NULL DEFAULT '0' COMMENT '是否生产检验: 1-是 0-否',
  `is_self_restraint` tinyint NOT NULL DEFAULT '0' COMMENT '是否自制：1-是 0-否',
  `is_show_aux_barcode` tinyint NOT NULL DEFAULT '0' COMMENT '是否显示辅助属性条码：1-是 0-否',
  `enable` tinyint NOT NULL DEFAULT '1' COMMENT '状态: 1-启用 0-停用',
  `kd_deleted` tinyint NOT NULL DEFAULT '0' COMMENT '金蝶已删除/失效：1-是 0-否',
  `kd_modify_time` datetime DEFAULT NULL COMMENT '金蝶端更新时间',
  `sync_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '同步落地时间',
  `season` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT 'MES季节/批次',
  `designer` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '设计师',
  `image_url` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '款式图片',
  `remark` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT 'MES备注',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_kd_id` (`tenant_id`,`kd_id`),
  UNIQUE KEY `uk_tenant_number` (`tenant_id`,`number`),
  KEY `idx_tenant_inspect` (`tenant_id`,`is_mo_inspect`,`is_pur_inspect`),
  KEY `idx_tenant_parent` (`tenant_id`,`parent_id`),
  KEY `idx_tenant_kd_deleted` (`tenant_id`,`kd_deleted`)
) ENGINE=InnoDB AUTO_INCREMENT=535 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='商品与物料主档';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `md_product_aux_value`
--

DROP TABLE IF EXISTS `md_product_aux_value`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8mb4 */;
CREATE TABLE `md_product_aux_value` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '本地主键',
  `tenant_id` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `product_kd_id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '商品金蝶ID',
  `slot_no` int NOT NULL DEFAULT '1' COMMENT '属性位序（对应金蝶 aux_id1..5）',
  `type_kd_id` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '属性维度金蝶ID',
  `type_name` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '属性维度名称',
  `value_kd_id` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '属性值金蝶ID',
  `value_name` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '属性值名称',
  `sort_no` int NOT NULL DEFAULT '0' COMMENT '展示排序',
  `sync_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '同步落地时间',
  PRIMARY KEY (`id`),
  KEY `idx_tenant_product` (`tenant_id`,`product_kd_id`)
) ENGINE=InnoDB AUTO_INCREMENT=493 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='商品辅助属性值（金蝶同步）';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `md_product_file`
--

DROP TABLE IF EXISTS `md_product_file`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8mb4 */;
CREATE TABLE `md_product_file` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '本地主键',
  `tenant_id` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `product_kd_id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '商品金蝶ID',
  `file_type` varchar(16) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'IMAGE' COMMENT '类型：IMAGE-商品图片 SKU_IMAGE-SKU图片 ATTACHMENT-附件',
  `sku_id` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '金蝶SKU分录ID',
  `sku_number` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT 'SKU编码',
  `aux1_value_id` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '颜色属性值金蝶ID(aux_id1)',
  `aux1_value_name` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '颜色名(aux1_name)',
  `url` varchar(500) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '文件地址',
  `sort_no` int NOT NULL DEFAULT '0' COMMENT '排序',
  `sync_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '同步落地时间',
  PRIMARY KEY (`id`),
  KEY `idx_tenant_product` (`tenant_id`,`product_kd_id`,`file_type`),
  KEY `idx_tenant_product_sku` (`tenant_id`,`product_kd_id`,`file_type`,`sku_id`)
) ENGINE=InnoDB AUTO_INCREMENT=29 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='商品图片与附件（金蝶同步）';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `md_routing`
--

DROP TABLE IF EXISTS `md_routing`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8mb4 */;
CREATE TABLE `md_routing` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `tenant_id` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `routing_code` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '工艺路线编码',
  `routing_name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '工艺路线名称',
  `product_number` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '关联商品编码(若指定)',
  `version` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'V1.0' COMMENT '路线版本',
  `bom_id` bigint DEFAULT NULL COMMENT '关联 BOM ID',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态: 1-启用 0-停用',
  `total_std_hour` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '整件总标准工时(秒)',
  `total_piece_price` decimal(10,4) NOT NULL DEFAULT '0.0000' COMMENT '整件计件总工价(元)',
  `remark` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_routing_code` (`tenant_id`,`routing_code`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='工艺路线主表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `md_routing_step`
--

DROP TABLE IF EXISTS `md_routing_step`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8mb4 */;
CREATE TABLE `md_routing_step` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `tenant_id` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `routing_id` bigint NOT NULL COMMENT '工艺路线ID',
  `process_id` bigint DEFAULT NULL COMMENT '工序字典引用ID',
  `category_id` bigint DEFAULT NULL COMMENT '所属工艺大类ID',
  `category_name` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '所属工艺大类名称',
  `step_seq` int NOT NULL COMMENT '工序序号(10, 20, 30...)',
  `step_code` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '工序编码(如 CUT, SEW, IRON, PACK)',
  `step_name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '工序名称(如 裁剪, 缝纫, 整烫, 包装)',
  `std_man_hour` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '标准工时(分/秒)',
  `piece_price` decimal(10,4) NOT NULL DEFAULT '0.0000' COMMENT '计件单价(元)',
  `is_qc_point` tinyint NOT NULL DEFAULT '0' COMMENT '是否关键质检点: 1-是 0-否',
  `qc_item_codes` text DEFAULT NULL COMMENT '关联质检项编码列表(逗号分隔或JSON)',
  `qc_plan_id` bigint DEFAULT NULL COMMENT '关联质检方案ID(md_qc_plan.id)',
  `qc_plan_name` varchar(128) COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '关联质检方案名称快照',
  `parallel_group` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '并行分支组标识(相同非空字符串视为同一并行组)',
  `remark` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  KEY `idx_routing_step` (`routing_id`,`step_seq`),
  KEY `idx_routing_step_qc_plan` (`tenant_id`,`qc_plan_id`)
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='工艺路线工序明细';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `md_style_color`
--

DROP TABLE IF EXISTS `md_style_color`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8mb4 */;
CREATE TABLE `md_style_color` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `tenant_id` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `product_number` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '商品编码',
  `color_code` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '颜色编码',
  `color_name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '颜色名称',
  `seq` int NOT NULL DEFAULT '0' COMMENT '排序',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_product_color` (`tenant_id`,`product_number`,`color_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='款式颜色扩展';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `md_style_size`
--

DROP TABLE IF EXISTS `md_style_size`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8mb4 */;
CREATE TABLE `md_style_size` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `tenant_id` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `product_number` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '商品编码',
  `size_code` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '尺码编码(如 S, M, L, XL)',
  `size_name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '尺码名称',
  `seq` int NOT NULL DEFAULT '0' COMMENT '尺码排号排序',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_product_size` (`tenant_id`,`product_number`,`size_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='款式尺码扩展';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `md_unit`
--

DROP TABLE IF EXISTS `md_unit`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8mb4 */;
CREATE TABLE `md_unit` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '本地主键',
  `tenant_id` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `kd_id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '金蝶单位内码ID',
  `number` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '单位编码',
  `name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '单位名称',
  `precision_val` int NOT NULL DEFAULT '2' COMMENT '精度',
  `enable` tinyint NOT NULL DEFAULT '1' COMMENT '1-启用 0-停用',
  `kd_modify_time` datetime DEFAULT NULL COMMENT '金蝶端更新时间',
  `sync_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '同步落地时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_kd_id` (`tenant_id`,`kd_id`),
  UNIQUE KEY `uk_tenant_number` (`tenant_id`,`number`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='计量单位';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `md_warehouse`
--

DROP TABLE IF EXISTS `md_warehouse`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8mb4 */;
CREATE TABLE `md_warehouse` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '本地主键',
  `tenant_id` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `kd_id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '金蝶仓库内码ID',
  `number` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '仓库编码',
  `name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '仓库名称',
  `enable` tinyint NOT NULL DEFAULT '1' COMMENT '1-启用 0-停用',
  `kd_modify_time` datetime DEFAULT NULL COMMENT '金蝶端更新时间',
  `sync_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '同步落地时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_kd_id` (`tenant_id`,`kd_id`),
  UNIQUE KEY `uk_tenant_number` (`tenant_id`,`number`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='仓库档案';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `mo_task`
--

DROP TABLE IF EXISTS `mo_task`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8mb4 */;
CREATE TABLE `mo_task` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '本地主键',
  `tenant_id` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `kd_id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '金蝶任务单内码ID',
  `bill_no` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '任务单号 (如 MO20261110001)',
  `bill_date` date NOT NULL COMMENT '单据日期',
  `plan_start_date` date DEFAULT NULL COMMENT '金蝶计划开工日期',
  `plan_end_date` date DEFAULT NULL COMMENT '金蝶计划完工交期',
  `bill_status` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'AUDITED' COMMENT '单据状态: AUDITED-已审核等',
  `custom_field` json DEFAULT NULL COMMENT '金蝶自定义字段JSON(色码/外部批次等透出)',
  `remark` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '表头备注',
  `kd_modify_time` datetime DEFAULT NULL COMMENT '金蝶端更新时间',
  `sync_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '同步快照时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_kd_id` (`tenant_id`,`kd_id`),
  UNIQUE KEY `uk_tenant_bill_no` (`tenant_id`,`bill_no`),
  KEY `idx_dates` (`tenant_id`,`plan_start_date`,`plan_end_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='金蝶生产任务单快照';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `mo_task_item`
--

DROP TABLE IF EXISTS `mo_task_item`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8mb4 */;
CREATE TABLE `mo_task_item` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '本地主键',
  `tenant_id` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `task_id` bigint NOT NULL COMMENT '本地 mo_task.id',
  `kd_entry_id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '金蝶任务单分录内码ID',
  `seq` int NOT NULL DEFAULT '1' COMMENT '分录项次',
  `product_id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '商品金蝶ID',
  `product_number` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '商品编码',
  `product_name` varchar(150) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '商品名称',
  `unit_name` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '计量单位',
  `plan_qty` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '计划生产数量',
  `scheduled_qty` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '已排产累计数量(防超排)',
  `color_text` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '提取的颜色文本描述',
  `size_text` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '提取的尺码文本描述',
  `item_custom_field` json DEFAULT NULL COMMENT '分录自定义字段JSON',
  `remark` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '分录备注',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_task_entry` (`tenant_id`,`task_id`,`kd_entry_id`),
  KEY `idx_product_task` (`tenant_id`,`product_number`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='生产任务单商品行';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `ps_schedule`
--

DROP TABLE IF EXISTS `ps_schedule`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8mb4 */;
CREATE TABLE `ps_schedule` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '排产单ID',
  `tenant_id` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `schedule_no` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '排产单号 (如 SCH20261110001)',
  `task_id` bigint NOT NULL COMMENT '关联的生产任务单ID',
  `task_bill_no` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '关联金蝶任务单号',
  `plan_start_date` date NOT NULL COMMENT '排产开工日期',
  `plan_end_date` date NOT NULL COMMENT '排产完工日期',
  `delivery_date` date DEFAULT NULL COMMENT '约定交期',
  `status` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'DRAFT' COMMENT '状态: DRAFT-草稿, AUDITED-已审核(排产确认), IN_PROD-生产中, FINISHED-已完工, CLOSED-关闭',
  `total_plan_qty` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '排产总数量',
  `audited_by` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '审核人',
  `audited_time` datetime DEFAULT NULL COMMENT '审核时间',
  `remark` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '排产备注',
  `created_by` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '创建人',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_schedule_no` (`tenant_id`,`schedule_no`),
  KEY `idx_task_id` (`tenant_id`,`task_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='生产排产单';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `ps_schedule_item`
--

DROP TABLE IF EXISTS `ps_schedule_item`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8mb4 */;
CREATE TABLE `ps_schedule_item` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `tenant_id` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `schedule_id` bigint NOT NULL COMMENT '关联 ps_schedule.id',
  `task_item_id` bigint NOT NULL COMMENT '关联 mo_task_item.id',
  `product_number` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '商品编码',
  `product_name` varchar(150) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '商品名称',
  `color_code` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '颜色编码',
  `color_name` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '颜色名称',
  `size_code` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '尺码编码',
  `locked_bom_id` bigint NOT NULL COMMENT '排产时锁定的 BOM ID (防后续版本漂移)',
  `schedule_qty` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '本行排产数量',
  `cut_qty` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '已裁剪累计量',
  `reported_qty` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '已完工/报工累计量',
  `remark` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  KEY `idx_schedule_id` (`schedule_id`),
  KEY `idx_task_item_id` (`task_item_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='生产排产明细行';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `qc_check`
--

DROP TABLE IF EXISTS `qc_check`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8mb4 */;
CREATE TABLE `qc_check` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '检验单主键',
  `tenant_id` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `check_no` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '检验单号',
  `inspect_type` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '检验类型: MO_INSPECT, PUR_INSPECT, SUBM_INSPECT',
  `source_biz_no` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '来源单号(排产单/到货单)',
  `product_number` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '商品/物料编码',
  `product_name` varchar(150) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '商品/物料名称',
  `total_qty` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '报检总数量',
  `sample_qty` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '抽检数量',
  `qualified_qty` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '合格数量',
  `defect_qty` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '不合格数量',
  `judge_result` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'PENDING' COMMENT '结论: PASS-合格, FAIL-不合格, CONCESSION-让步接收',
  `inspector` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '检验员',
  `check_time` datetime DEFAULT NULL COMMENT '检验时间',
  `remark` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_check_no` (`tenant_id`,`check_no`),
  KEY `idx_source_biz` (`tenant_id`,`source_biz_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='质检检验记录';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `qc_standard`
--

DROP TABLE IF EXISTS `qc_standard`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8mb4 */;
CREATE TABLE `qc_standard` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `tenant_id` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `standard_code` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '质检标准编码',
  `standard_name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '标准名称',
  `inspect_type` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '检验类型: MO_INSPECT-生产, PUR_INSPECT-采购, SUBM_INSPECT-委外',
  `product_number` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '适用商品(可为空表示通用)',
  `sampling_rule` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT 'AQL' COMMENT '抽样规则',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '1-启用 0-停用',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_standard_code` (`tenant_id`,`standard_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='质检标准定义';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `sys_dept`
--

DROP TABLE IF EXISTS `sys_dept`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_dept` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '部门ID',
  `tenant_id` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '租户编号',
  `parent_id` bigint NOT NULL DEFAULT '0' COMMENT '父级ID，0-顶级',
  `dept_name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '部门名称',
  `icon` varchar(16) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '部门图标',
  `leader` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '负责人',
  `phone` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '联系电话',
  `sort_no` int NOT NULL DEFAULT '0' COMMENT '排序号',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态：1-正常 0-停用',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_tenant_parent` (`tenant_id`,`parent_id`)
) ENGINE=InnoDB AUTO_INCREMENT=31 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='租户部门';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `sys_menu`
--

DROP TABLE IF EXISTS `sys_menu`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_menu` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '菜单ID',
  `parent_id` bigint NOT NULL DEFAULT '0' COMMENT '父级ID，0-顶级',
  `menu_name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '菜单名称',
  `menu_code` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '菜单编码',
  `menu_type` varchar(16) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'MENU' COMMENT '类型：DIR-目录 MENU-菜单',
  `route_path` varchar(128) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '路由地址',
  `icon` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '图标（emoji）',
  `sort_no` int NOT NULL DEFAULT '0' COMMENT '排序号',
  `visible` tinyint NOT NULL DEFAULT '1' COMMENT '是否显示：1-显示 0-隐藏',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态：1-启用 0-停用',
  `remark` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_menu_code` (`menu_code`),
  KEY `idx_parent` (`parent_id`)
) ENGINE=InnoDB AUTO_INCREMENT=22 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='企业 MES 菜单';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `sys_platform_user`
--

DROP TABLE IF EXISTS `sys_platform_user`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_platform_user` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  `username` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '登录账号',
  `password` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'BCrypt 密码',
  `real_name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '姓名',
  `phone` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '手机号',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态：1-正常 0-停用',
  `is_super` tinyint NOT NULL DEFAULT '0' COMMENT '是否超级管理员：1-是 0-否',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='平台端用户';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `sys_role`
--

DROP TABLE IF EXISTS `sys_role`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_role` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '角色ID',
  `tenant_id` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '租户编号',
  `role_name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '角色名称',
  `role_code` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '角色编码',
  `remark` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态：1-启用 0-停用',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_role_code` (`tenant_id`,`role_code`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='租户角色';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `sys_role_menu`
--

DROP TABLE IF EXISTS `sys_role_menu`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_role_menu` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `tenant_id` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '租户编号',
  `role_id` bigint NOT NULL COMMENT '角色ID',
  `menu_id` bigint NOT NULL COMMENT '菜单ID',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_menu` (`role_id`,`menu_id`),
  KEY `idx_tenant_menu` (`tenant_id`,`menu_id`)
) ENGINE=InnoDB AUTO_INCREMENT=20 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色菜单关联';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `sys_sync_task`
--

DROP TABLE IF EXISTS `sys_sync_task`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_sync_task` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `tenant_id` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '租户编号',
  `task_code` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '任务编码：MATERIAL_SYNC / BOM_SYNC',
  `task_name` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '任务名称',
  `sync_type` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '同步对象类型：MATERIAL / BOM',
  `description` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '任务说明',
  `schedule_time` varchar(8) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '03:00' COMMENT '每日执行时间 HH:mm',
  `sync_mode` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'FULL' COMMENT '同步模式：FULL-全量 INCREMENTAL-增量',
  `enabled` tinyint NOT NULL DEFAULT '1' COMMENT '是否启用：1-启用 0-停用',
  `run_on_startup` tinyint NOT NULL DEFAULT '0' COMMENT '启动时执行：1-是 0-否',
  `last_run_time` datetime DEFAULT NULL COMMENT '最近一次执行时间',
  `last_run_status` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '最近执行状态：RUNNING/SUCCESS/PARTIAL/FAILED',
  `last_run_mode` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '最近一次同步模式',
  `last_run_cost_ms` bigint DEFAULT NULL COMMENT '最近一次执行耗时毫秒',
  `last_run_message` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '最近一次执行结果摘要',
  `last_trigger_type` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '最近一次触发方式：AUTO/MANUAL/TASK/STARTUP',
  `sort_no` int NOT NULL DEFAULT '0' COMMENT '排序号',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_task` (`tenant_id`,`task_code`),
  KEY `idx_enabled_time` (`enabled`,`schedule_time`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='金蝶同步任务配置';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `sys_tenant`
--

DROP TABLE IF EXISTS `sys_tenant`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_tenant` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '租户内码',
  `tenant_id` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '租户编号（登录时输入，如 1001）',
  `tenant_name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '企业名称',
  `logo` mediumtext COLLATE utf8mb4_unicode_ci COMMENT '企业LOGO（base64 data URL）',
  `contact_name` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '联系人',
  `contact_phone` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '联系电话',
  `email` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '企业邮箱',
  `address` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '企业地址',
  `intro` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '企业简介',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态：1-正常 0-停用',
  `remark` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_id` (`tenant_id`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统租户';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `sys_tenant_menu`
--

DROP TABLE IF EXISTS `sys_tenant_menu`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_tenant_menu` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `tenant_id` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '租户编号',
  `menu_id` bigint NOT NULL COMMENT '菜单ID',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_menu` (`tenant_id`,`menu_id`),
  KEY `idx_menu` (`menu_id`)
) ENGINE=InnoDB AUTO_INCREMENT=135 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='租户菜单授权';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `sys_user`
--

DROP TABLE IF EXISTS `sys_user`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_user` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  `tenant_id` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '租户编号',
  `username` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '登录账号',
  `password` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'BCrypt 密码',
  `real_name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '姓名',
  `phone` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '手机号',
  `email` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '邮箱',
  `avatar` mediumtext COLLATE utf8mb4_unicode_ci COMMENT '头像（base64 data URL）',
  `dept_id` bigint DEFAULT NULL COMMENT '所属部门ID',
  `is_admin` tinyint NOT NULL DEFAULT '0' COMMENT '是否租户超管：1-是 0-否',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态：1-正常 0-停用',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_username` (`tenant_id`,`username`),
  KEY `idx_tenant_dept` (`tenant_id`,`dept_id`)
) ENGINE=InnoDB AUTO_INCREMENT=8 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='租户用户';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `sys_user_role`
--

DROP TABLE IF EXISTS `sys_user_role`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_user_role` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `tenant_id` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '租户编号',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `role_id` bigint NOT NULL COMMENT '角色ID',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_role` (`user_id`,`role_id`),
  KEY `idx_tenant_role` (`tenant_id`,`role_id`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户角色关联';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `work_report`
--

DROP TABLE IF EXISTS `work_report`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8mb4 */;
CREATE TABLE `work_report` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `tenant_id` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `report_no` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '报工流水号',
  `schedule_id` bigint NOT NULL COMMENT '排产单ID',
  `product_number` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '商品编码',
  `step_code` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '工序编码',
  `step_name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '工序名称',
  `worker_id` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '员工工号',
  `worker_name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '员工姓名',
  `team_id` bigint DEFAULT NULL COMMENT '班组ID',
  `qualified_qty` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '合格数量',
  `defect_qty` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '次品/瑕疵数量',
  `piece_price` decimal(10,4) NOT NULL DEFAULT '0.0000' COMMENT '单件计件工价',
  `total_wage` decimal(12,2) NOT NULL DEFAULT '0.00' COMMENT '计件金额小计',
  `report_date` date NOT NULL COMMENT '报工日期',
  `report_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '报工时间',
  `source_channel` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'PC' COMMENT '采集渠道: PC, PDA, RFID',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_report_no` (`tenant_id`,`report_no`),
  KEY `idx_worker_date` (`tenant_id`,`worker_name`,`report_date`),
  KEY `idx_schedule_step` (`tenant_id`,`schedule_id`,`step_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='人员报工明细记录';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `work_team`
--

DROP TABLE IF EXISTS `work_team`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8mb4 */;
CREATE TABLE `work_team` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `tenant_id` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `team_code` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '班组编码',
  `team_name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '班组名称 (如 裁床一组, 缝纫二组)',
  `leader_name` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '组长',
  `workshop` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '所属车间',
  `member_count` int NOT NULL DEFAULT '0' COMMENT '成员人数',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '1-有效 0-停用',
  `created_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_team` (`tenant_id`,`team_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='班组档案';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Table structure for table `sys_code_sequence`
DROP TABLE IF EXISTS `sys_code_sequence`;
CREATE TABLE `sys_code_sequence` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `tenant_id` varchar(32) NOT NULL DEFAULT 'default' COMMENT '租户ID',
  `biz_type` varchar(50) NOT NULL COMMENT '业务类型: QC_ITEM, PROCESS, ROUTING, QC_CHECK, MO, BUNDLE',
  `prefix` varchar(32) NOT NULL COMMENT '编码前缀: 如 CUT_QC, SEW, ROUT, MO',
  `current_seq` bigint NOT NULL DEFAULT 0 COMMENT '当前序列值',
  `seq_length` int NOT NULL DEFAULT 3 COMMENT '序列号补齐位数',
  `date_pattern` varchar(20) DEFAULT NULL COMMENT '日期格式',
  `current_date_str` varchar(20) DEFAULT NULL COMMENT '当前日期分段标记',
  `version` bigint NOT NULL DEFAULT 0 COMMENT 'CAS乐观锁版本号',
  `updated_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_biz_prefix` (`tenant_id`, `biz_type`, `prefix`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统业务编码规则与CAS发号序列表';

-- Dump completed on 2026-11-13 13:58:42
