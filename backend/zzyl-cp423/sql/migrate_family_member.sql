-- ========================================
-- 绑定家人功能 — 数据库迁移脚本
-- 修复 family_member 表结构 + 创建关系表
-- ========================================

-- 1. phone 列改为可空（绑定家人时不需手机号）
ALTER TABLE family_member MODIFY COLUMN phone VARCHAR(20) NULL DEFAULT NULL COMMENT '手机号';

-- 2. 添加 id_card 列（身份证号）
ALTER TABLE family_member ADD COLUMN IF NOT EXISTS id_card VARCHAR(20) NULL DEFAULT NULL COMMENT '身份证号' AFTER name;

-- 3. 创建家属-老人关系表（一个家属可绑定多个老人）
DROP TABLE IF EXISTS `family_elder_relation`;
CREATE TABLE `family_elder_relation` (
    `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
    `family_member_id` bigint NOT NULL COMMENT '家属ID（关联family_member.id）',
    `elder_id` bigint NOT NULL COMMENT '老人ID（关联elder.id）',
    `remark` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci DEFAULT NULL COMMENT '称呼（如：父亲、爷爷等）',
    `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`) USING BTREE,
    KEY `idx_family_member_id` (`family_member_id`),
    KEY `idx_elder_id` (`elder_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci ROW_FORMAT=DYNAMIC COMMENT='家属老人绑定关系表';
