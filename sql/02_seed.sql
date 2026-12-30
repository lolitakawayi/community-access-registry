-- ============================================================================
-- 小区进出人员登记信息管理系统 · 种子测试数据（阶段一地基契约 5.7）
-- 前置：已执行 01_schema.sql
-- 说明：样本覆盖 7.4 测试数据模型
--   - 楼宇 3 个
--   - 业主 5 条（含「已确认」「未确认」两种状态；未确认者进入密码 123456 且无手机号/门牌号）
--   - 访客 4 条（事由覆盖 探亲 / 家政 / 快递 / 维修）
--   - 进出记录 8 条（跨多日、含业主与非业主、含晚 8 点后记录、含同名人员）
--   - 管理员 1 个 admin（密码 admin123，SHA-256 存储）
-- ============================================================================

USE community_access_registry;

-- ---------- 楼宇 ----------
INSERT INTO building (building_name, building_code) VALUES
('1号楼', 'A01'),
('2号楼', 'A02'),
('3号楼', 'A03');

-- ---------- 业主（R1-5 口径：未确认者只有姓名/所属楼宇/身份证号，密码 123456） ----------
INSERT INTO owner (name, id_card, phone, building_id, room_no, password, confirmed) VALUES
('张伟', '110101199001011234', NULL, 1, NULL, '123456', 0),
('李娜', '110101199203024567', NULL, 1, NULL, '123456', 0),
('王强', '110101198812038901', '13800000003', 2, '101', 'qiang888', 1),
('赵敏', '110101199505041111', '13900000004', 2, '202', 'min666', 1),
('刘洋', '110101199710152222', NULL, 3, NULL, '123456', 0);

-- ---------- 访客（R3-1 / R6-1 样本：8 位密码含大小写字母+数字，唯一；拜访时间范围当前有效） ----------
INSERT INTO visitor (name, id_card, phone, reason, visit_start, visit_end, category, password) VALUES
('陈先生', '110101198501013333', '13700000001', '探望父母', NOW() - INTERVAL 1 DAY, NOW() + INTERVAL 1 DAY, '探亲', 'Abc12345'),
('孙阿姨', '110101197506014444', '13700000002', '上门保洁', NOW() - INTERVAL 1 DAY, NOW() + INTERVAL 2 DAY, '家政', 'Bcd23456'),
('快递员小李', '110101199901015555', '13700000003', '送快递包裹', NOW() - INTERVAL 1 DAY, NOW() + INTERVAL 1 DAY, '快递', 'Cde34567'),
('维修工老周', '110101198201016666', '13700000004', '维修厨房水管', NOW() - INTERVAL 1 DAY, NOW() + INTERVAL 3 DAY, '维修', 'Def45678');

-- ---------- 进出记录（R5-1 样本） ----------
INSERT INTO access_record (name, is_owner, id_card, phone, enter_time, leave_time) VALUES
('王强', 1, '110101198812038901', '13800000003', NOW() - INTERVAL 2 DAY + INTERVAL 9 HOUR,  NOW() - INTERVAL 2 DAY + INTERVAL 11 HOUR),
('张伟', 1, '110101199001011234', NULL,           NOW() - INTERVAL 3 DAY + INTERVAL 8 HOUR,  NOW() - INTERVAL 3 DAY + INTERVAL 10 HOUR),
('张伟', 0, '110101199309017777', '13600000005', NOW() - INTERVAL 1 DAY + INTERVAL 21 HOUR, NOW() - INTERVAL 1 DAY + INTERVAL 22 HOUR),
('陈先生', 0, '110101198501013333', '13700000001', NOW() - INTERVAL 1 DAY + INTERVAL 22 HOUR, NOW() - INTERVAL 1 DAY + INTERVAL 23 HOUR),
('李娜', 1, '110101199203024567', NULL,           NOW() - INTERVAL 4 DAY + INTERVAL 7 HOUR,  NOW() - INTERVAL 4 DAY + INTERVAL 9 HOUR),
('刘洋', 1, '110101199710152222', NULL,           NOW() - INTERVAL 5 DAY + INTERVAL 21 HOUR, NOW() - INTERVAL 5 DAY + INTERVAL 23 HOUR),
('赵敏', 1, '110101199505041111', '13900000004', NOW() - INTERVAL 6 DAY + INTERVAL 20 HOUR, NOW() - INTERVAL 6 DAY + INTERVAL 21 HOUR),
('王强', 1, '110101198812038901', '13800000003', NOW() - INTERVAL 6 DAY + INTERVAL 18 HOUR, NOW() - INTERVAL 6 DAY + INTERVAL 19 HOUR);

-- ---------- 管理员（R4-1 实现载体：admin / admin123，SHA-256 存储；usb_key 对应根目录 usbkey.txt 内容） ----------
INSERT INTO admin (username, password, usb_key) VALUES ('admin', SHA2('admin123', 256), 'USB-KEY-ADMIN-2026');