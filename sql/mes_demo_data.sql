-- ============================================================================
-- Grandy MES 演示数据（幂等可重复执行）
-- ============================================================================

-- 1. 物料主数据
INSERT IGNORE INTO mes_material (material_code, material_name, spec, material_type, unit, safety_stock, status, del_flag, remark) VALUES
('MAT-RAW-001', '6061铝合金壳体毛坯', '220x160x80mm', 'RAW', 'PCS', 100.0000, 1, 0, '外购压铸毛坯'),
('MAT-RAW-002', '工业级主控PCB板', 'ARM-M7 / 4层板', 'RAW', 'PCS', 80.0000, 1, 0, '核心电子料'),
('MAT-RAW-003', '直流无刷伺服电机', '48V 400W', 'RAW', 'PCS', 50.0000, 1, 0, '关键动力部件'),
('MAT-RAW-004', '温度压力复合传感器', 'IP67 / RS485', 'RAW', 'PCS', 120.0000, 1, 0, '低库存预警演示料'),
('MAT-SEMI-001', 'CNC精加工壳体组件', '阳极氧化/公差±0.02', 'SEMI', 'PCS', 40.0000, 1, 0, '机加车间产出'),
('MAT-FIN-001', 'GD-3000 智能电控箱', '工业物联网版', 'FINISHED', 'SET', 20.0000, 1, 0, '主打成品'),
('MAT-FIN-002', 'GD-5000 伺服驱动总成', '高精密闭环版', 'FINISHED', 'SET', 15.0000, 1, 0, '高端成品');

-- 2. 车间与工位
INSERT IGNORE INTO mes_workshop (workshop_code, workshop_name, manager_name, location, status, del_flag, remark) VALUES
('WS-01', '精密机加车间', '张伟', 'A栋1楼东区', 1, 0, '负责壳体与结构件CNC加工'),
('WS-02', '总装集成车间', '李敏', 'A栋2楼北区', 1, 0, '负责电控与伺服总成装配'),
('WS-03', '测试包装车间', '王强', 'B栋1楼南区', 1, 0, '负责老化测试与成品出库检验');

INSERT IGNORE INTO mes_workstation (station_code, station_name, workshop_id, station_type, status, del_flag, remark)
SELECT 'ST-CNC-01', '五轴加工中心1号位', id, 'CNC', 1, 0, '高精度壳体加工' FROM mes_workshop WHERE workshop_code = 'WS-01';
INSERT IGNORE INTO mes_workstation (station_code, station_name, workshop_id, station_type, status, del_flag, remark)
SELECT 'ST-ASM-01', '电控装配1号产线', id, 'ASSEMBLY', 1, 0, 'GD-3000主产线' FROM mes_workshop WHERE workshop_code = 'WS-02';
INSERT IGNORE INTO mes_workstation (station_code, station_name, workshop_id, station_type, status, del_flag, remark)
SELECT 'ST-ASM-02', '伺服总装2号产线', id, 'ASSEMBLY', 1, 0, 'GD-5000主产线' FROM mes_workshop WHERE workshop_code = 'WS-02';
INSERT IGNORE INTO mes_workstation (station_code, station_name, workshop_id, station_type, status, del_flag, remark)
SELECT 'ST-TST-01', '综合老化测试台1号', id, 'TEST', 1, 0, '满载72小时老化位' FROM mes_workshop WHERE workshop_code = 'WS-03';

-- 3. 标准工序
INSERT IGNORE INTO mes_process (process_code, process_name, process_type, standard_time, status, del_flag, remark) VALUES
('OP-10', 'CNC精密铣削', 'MACHINING', 25.00, 1, 0, '壳体铣削与钻孔'),
('OP-20', '表面阳极氧化', 'SURFACE', 15.00, 1, 0, '防腐蚀表面处理'),
('OP-30', '电控模块装配', 'ASSEMBLY', 30.00, 1, 0, 'PCB与传感器安装接线'),
('OP-40', '伺服电机联调', 'ASSEMBLY', 35.00, 1, 0, '电机与驱动器标定'),
('OP-50', '功能老化测试', 'TESTING', 40.00, 1, 0, '通电老化及协议通讯校验'),
('OP-60', '终检贴标包装', 'PACKING', 10.00, 1, 0, 'FQC终检与扫码装箱');

-- 4. BOM 主表与明细
INSERT IGNORE INTO mes_bom (bom_code, material_id, version, is_default, status, del_flag, remark)
SELECT 'BOM-GD3000-V1', id, 'V1.0', 1, 1, 0, 'GD-3000标准BOM' FROM mes_material WHERE material_code = 'MAT-FIN-001';
INSERT IGNORE INTO mes_bom (bom_code, material_id, version, is_default, status, del_flag, remark)
SELECT 'BOM-GD5000-V1', id, 'V1.0', 1, 1, 0, 'GD-5000标准BOM' FROM mes_material WHERE material_code = 'MAT-FIN-002';

INSERT INTO mes_bom_item (bom_id, child_material_id, quantity, loss_rate, remark)
SELECT b.id, m.id, 1.0000, 1.5000, '外壳组件'
FROM mes_bom b, mes_material m
WHERE b.bom_code = 'BOM-GD3000-V1' AND m.material_code = 'MAT-SEMI-001'
  AND NOT EXISTS (SELECT 1 FROM mes_bom_item bi WHERE bi.bom_id = b.id AND bi.child_material_id = m.id);

INSERT INTO mes_bom_item (bom_id, child_material_id, quantity, loss_rate, remark)
SELECT b.id, m.id, 1.0000, 0.5000, '主控板'
FROM mes_bom b, mes_material m
WHERE b.bom_code = 'BOM-GD3000-V1' AND m.material_code = 'MAT-RAW-002'
  AND NOT EXISTS (SELECT 1 FROM mes_bom_item bi WHERE bi.bom_id = b.id AND bi.child_material_id = m.id);

INSERT INTO mes_bom_item (bom_id, child_material_id, quantity, loss_rate, remark)
SELECT b.id, m.id, 2.0000, 1.0000, '每台2颗传感器'
FROM mes_bom b, mes_material m
WHERE b.bom_code = 'BOM-GD3000-V1' AND m.material_code = 'MAT-RAW-004'
  AND NOT EXISTS (SELECT 1 FROM mes_bom_item bi WHERE bi.bom_id = b.id AND bi.child_material_id = m.id);

INSERT INTO mes_bom_item (bom_id, child_material_id, quantity, loss_rate, remark)
SELECT b.id, m.id, 1.0000, 0.5000, '核心伺服电机'
FROM mes_bom b, mes_material m
WHERE b.bom_code = 'BOM-GD5000-V1' AND m.material_code = 'MAT-RAW-003'
  AND NOT EXISTS (SELECT 1 FROM mes_bom_item bi WHERE bi.bom_id = b.id AND bi.child_material_id = m.id);

INSERT INTO mes_bom_item (bom_id, child_material_id, quantity, loss_rate, remark)
SELECT b.id, m.id, 1.0000, 0.5000, '主控板'
FROM mes_bom b, mes_material m
WHERE b.bom_code = 'BOM-GD5000-V1' AND m.material_code = 'MAT-RAW-002'
  AND NOT EXISTS (SELECT 1 FROM mes_bom_item bi WHERE bi.bom_id = b.id AND bi.child_material_id = m.id);

-- 5. 工艺路线与步骤
INSERT IGNORE INTO mes_route (route_code, route_name, material_id, version, is_default, status, del_flag, remark)
SELECT 'RT-GD3000', 'GD-3000 标准装配工艺', id, 'V1.0', 1, 1, 0, '电控箱标准路线' FROM mes_material WHERE material_code = 'MAT-FIN-001';
INSERT IGNORE INTO mes_route (route_code, route_name, material_id, version, is_default, status, del_flag, remark)
SELECT 'RT-GD5000', 'GD-5000 伺服总装工艺', id, 'V1.0', 1, 1, 0, '伺服总成标准路线' FROM mes_material WHERE material_code = 'MAT-FIN-002';

INSERT INTO mes_route_step (route_id, process_id, step_order, standard_time, is_check_point, remark)
SELECT r.id, p.id, 1, 30.00, 0, '模块装配'
FROM mes_route r, mes_process p WHERE r.route_code = 'RT-GD3000' AND p.process_code = 'OP-30'
  AND NOT EXISTS (SELECT 1 FROM mes_route_step s WHERE s.route_id = r.id AND s.step_order = 1);

INSERT INTO mes_route_step (route_id, process_id, step_order, standard_time, is_check_point, remark)
SELECT r.id, p.id, 2, 40.00, 1, '关键老化质检点'
FROM mes_route r, mes_process p WHERE r.route_code = 'RT-GD3000' AND p.process_code = 'OP-50'
  AND NOT EXISTS (SELECT 1 FROM mes_route_step s WHERE s.route_id = r.id AND s.step_order = 2);

INSERT INTO mes_route_step (route_id, process_id, step_order, standard_time, is_check_point, remark)
SELECT r.id, p.id, 3, 10.00, 1, '终检包装'
FROM mes_route r, mes_process p WHERE r.route_code = 'RT-GD3000' AND p.process_code = 'OP-60'
  AND NOT EXISTS (SELECT 1 FROM mes_route_step s WHERE s.route_id = r.id AND s.step_order = 3);

INSERT INTO mes_route_step (route_id, process_id, step_order, standard_time, is_check_point, remark)
SELECT r.id, p.id, 1, 25.00, 0, '伺服电机与驱动板预装'
FROM mes_route r, mes_process p WHERE r.route_code = 'RT-GD5000' AND p.process_code = 'OP-40'
  AND NOT EXISTS (SELECT 1 FROM mes_route_step s WHERE s.route_id = r.id AND s.step_order = 1);

INSERT INTO mes_route_step (route_id, process_id, step_order, standard_time, is_check_point, remark)
SELECT r.id, p.id, 2, 35.00, 1, '伺服扭矩标定与老化测试'
FROM mes_route r, mes_process p WHERE r.route_code = 'RT-GD5000' AND p.process_code = 'OP-50'
  AND NOT EXISTS (SELECT 1 FROM mes_route_step s WHERE s.route_id = r.id AND s.step_order = 2);

INSERT INTO mes_route_step (route_id, process_id, step_order, standard_time, is_check_point, remark)
SELECT r.id, p.id, 3, 10.00, 1, '终检贴标包装'
FROM mes_route r, mes_process p WHERE r.route_code = 'RT-GD5000' AND p.process_code = 'OP-60'
  AND NOT EXISTS (SELECT 1 FROM mes_route_step s WHERE s.route_id = r.id AND s.step_order = 3);

-- 6. 生产工单
INSERT IGNORE INTO mes_work_order (order_no, material_id, route_id, workshop_id, plan_qty, completed_qty, scrap_qty, status, priority, plan_start_time, plan_end_time, actual_start_time, actual_end_time, del_flag, remark)
SELECT 'WO20261217001', m.id, r.id, w.id, 200.0000, 200.0000, 3.0000, 'COMPLETED', 1,
       '2026-12-15 08:00:00', '2026-12-16 18:00:00', '2026-12-15 08:15:00', '2026-12-16 17:30:00', 0, '首批交付订单已完成'
FROM mes_material m, mes_route r, mes_workshop w
WHERE m.material_code = 'MAT-FIN-001' AND r.route_code = 'RT-GD3000' AND w.workshop_code = 'WS-02';

INSERT IGNORE INTO mes_work_order (order_no, material_id, route_id, workshop_id, plan_qty, completed_qty, scrap_qty, status, priority, plan_start_time, plan_end_time, actual_start_time, del_flag, remark)
SELECT 'WO20261217002', m.id, r.id, w.id, 150.0000, 92.0000, 4.0000, 'IN_PROGRESS', 1,
       '2026-12-17 08:00:00', '2026-12-18 18:00:00', '2026-12-17 08:10:00', 0, '今日急单，产线加急生产中'
FROM mes_material m, mes_route r, mes_workshop w
WHERE m.material_code = 'MAT-FIN-001' AND r.route_code = 'RT-GD3000' AND w.workshop_code = 'WS-02';

INSERT IGNORE INTO mes_work_order (order_no, material_id, route_id, workshop_id, plan_qty, completed_qty, scrap_qty, status, priority, plan_start_time, plan_end_time, actual_start_time, del_flag, remark)
SELECT 'WO20261217003', m.id, r.id, w.id, 80.0000, 35.0000, 1.0000, 'IN_PROGRESS', 2,
       '2026-12-17 09:00:00', '2026-12-19 18:00:00', '2026-12-17 09:20:00', 0, '伺服总成批次生产'
FROM mes_material m, mes_route r, mes_workshop w
WHERE m.material_code = 'MAT-FIN-002' AND r.route_code = 'RT-GD5000' AND w.workshop_code = 'WS-02';

INSERT IGNORE INTO mes_work_order (order_no, material_id, route_id, workshop_id, plan_qty, completed_qty, scrap_qty, status, priority, plan_start_time, plan_end_time, del_flag, remark)
SELECT 'WO20261217004', m.id, r.id, w.id, 120.0000, 0.0000, 0.0000, 'RELEASED', 2,
       '2026-12-18 08:00:00', '2026-12-20 18:00:00', 0, '明日排产已下达'
FROM mes_material m, mes_route r, mes_workshop w
WHERE m.material_code = 'MAT-FIN-001' AND r.route_code = 'RT-GD3000' AND w.workshop_code = 'WS-02';

INSERT IGNORE INTO mes_work_order (order_no, material_id, route_id, workshop_id, plan_qty, completed_qty, scrap_qty, status, priority, plan_start_time, plan_end_time, del_flag, remark)
SELECT 'WO20261217005', m.id, r.id, w.id, 60.0000, 0.0000, 0.0000, 'DRAFT', 3,
       '2026-12-20 08:00:00', '2026-12-22 18:00:00', 0, '待评审草稿工单'
FROM mes_material m, mes_route r, mes_workshop w
WHERE m.material_code = 'MAT-FIN-002' AND r.route_code = 'RT-GD5000' AND w.workshop_code = 'WS-02';

-- 7. 工序报工
INSERT IGNORE INTO mes_work_report (report_no, work_order_id, process_id, workstation_id, operator_name, qualified_qty, unqualified_qty, work_hours, batch_no, report_time, remark)
SELECT 'RP20261217001', o.id, p.id, s.id, '陈涛', 50.0000, 2.0000, 4.50, 'BATCH-261217-A', '2026-12-17 10:30:00', '上午第一批报工'
FROM mes_work_order o, mes_process p, mes_workstation s
WHERE o.order_no = 'WO20261217002' AND p.process_code = 'OP-30' AND s.station_code = 'ST-ASM-01';

INSERT IGNORE INTO mes_work_report (report_no, work_order_id, process_id, workstation_id, operator_name, qualified_qty, unqualified_qty, work_hours, batch_no, report_time, remark)
SELECT 'RP20261217002', o.id, p.id, s.id, '刘芳', 42.0000, 2.0000, 3.50, 'BATCH-261217-B', '2026-12-17 12:00:00', '上午第二批报工'
FROM mes_work_order o, mes_process p, mes_workstation s
WHERE o.order_no = 'WO20261217002' AND p.process_code = 'OP-50' AND s.station_code = 'ST-TST-01';

INSERT IGNORE INTO mes_work_report (report_no, work_order_id, process_id, workstation_id, operator_name, qualified_qty, unqualified_qty, work_hours, batch_no, report_time, remark)
SELECT 'RP20261217003', o.id, p.id, s.id, '周明', 35.0000, 1.0000, 3.00, 'BATCH-261217-C', '2026-12-17 11:45:00', '伺服总成联调完成'
FROM mes_work_order o, mes_process p, mes_workstation s
WHERE o.order_no = 'WO20261217003' AND p.process_code = 'OP-40' AND s.station_code = 'ST-ASM-02';

-- 8. 质检记录
INSERT IGNORE INTO mes_quality_record (record_no, work_order_id, inspect_type, sample_qty, qualified_qty, unqualified_qty, result, defect_reason, disposition, inspector_name, inspect_time, remark)
SELECT 'QC20261217001', id, 'IPQC', 20.0000, 20.0000, 0.0000, 'PASS', '', '正常放行', '赵静', '2026-12-17 10:40:00', '首件抽检全检合格'
FROM mes_work_order WHERE order_no = 'WO20261217002';

INSERT IGNORE INTO mes_quality_record (record_no, work_order_id, inspect_type, sample_qty, qualified_qty, unqualified_qty, result, defect_reason, disposition, inspector_name, inspect_time, remark)
SELECT 'QC20261217002', id, 'IPQC', 15.0000, 12.0000, 3.0000, 'FAIL', 'RS485通讯端子虚焊导致偶发丢包', '返工补焊并加严抽检', '赵静', '2026-12-17 11:50:00', '已通知工艺工程师复核'
FROM mes_work_order WHERE order_no = 'WO20261217002';

INSERT IGNORE INTO mes_quality_record (record_no, work_order_id, inspect_type, sample_qty, qualified_qty, unqualified_qty, result, defect_reason, disposition, inspector_name, inspect_time, remark)
SELECT 'QC20261216001', id, 'FQC', 30.0000, 30.0000, 0.0000, 'PASS', '', '准予入库发货', '孙丽', '2026-12-16 17:45:00', '终检合格'
FROM mes_work_order WHERE order_no = 'WO20261217001';

-- 9. 设备台账与点检报修
INSERT IGNORE INTO mes_equipment (equipment_code, equipment_name, model, workstation_id, status, owner_name, last_inspection_time, del_flag, remark)
SELECT 'EQ-CNC-001', '德玛吉五轴加工中心', 'DMU-50', id, 'RUNNING', '张伟', '2026-12-17 08:00:00', 0, '运行正常'
FROM mes_workstation WHERE station_code = 'ST-CNC-01';

INSERT IGNORE INTO mes_equipment (equipment_code, equipment_name, model, workstation_id, status, owner_name, last_inspection_time, del_flag, remark)
SELECT 'EQ-ASM-001', '全自动锁螺丝机', 'AS-600', id, 'FAULT', '李敏', '2026-12-16 08:30:00', 0, '供料器卡料停机报修中'
FROM mes_workstation WHERE station_code = 'ST-ASM-01';

INSERT IGNORE INTO mes_equipment (equipment_code, equipment_name, model, workstation_id, status, owner_name, last_inspection_time, del_flag, remark)
SELECT 'EQ-TST-001', '高低温老化试验箱', 'TH-1000', id, 'RUNNING', '王强', '2026-12-17 08:15:00', 0, '满载运行中'
FROM mes_workstation WHERE station_code = 'ST-TST-01';

INSERT IGNORE INTO mes_equipment (equipment_code, equipment_name, model, workstation_id, status, owner_name, last_inspection_time, del_flag, remark)
SELECT 'EQ-ASM-002', '伺服扭矩标定台', 'TQ-200', id, 'MAINTENANCE', '李敏', '2026-12-15 09:00:00', 0, '季度精度校准中'
FROM mes_workstation WHERE station_code = 'ST-ASM-02';

INSERT INTO mes_equipment_log (equipment_id, log_type, status, content, result, operator_name, log_time, remark)
SELECT id, 'INSPECTION', 'DONE', '班前主轴温升、冷却液液位与气压点检', '各项指标正常', '张伟', '2026-12-17 08:00:00', ''
FROM mes_equipment WHERE equipment_code = 'EQ-CNC-001'
  AND NOT EXISTS (SELECT 1 FROM mes_equipment_log l WHERE l.equipment_id = mes_equipment.id AND l.log_type = 'INSPECTION');

INSERT INTO mes_equipment_log (equipment_id, log_type, status, content, result, operator_name, log_time, remark)
SELECT id, 'REPAIR', 'OPEN', '自动锁螺丝机供料轨道卡料报警，气缸动作迟缓', '待更换电磁阀组件', '李敏', '2026-12-17 11:20:00', '影响1号产线节拍'
FROM mes_equipment WHERE equipment_code = 'EQ-ASM-001'
  AND NOT EXISTS (SELECT 1 FROM mes_equipment_log l WHERE l.equipment_id = mes_equipment.id AND l.log_type = 'REPAIR');

-- 10. 生产异常
INSERT IGNORE INTO mes_exception (exception_no, title, exception_type, severity, status, work_order_id, workstation_id, equipment_id, description, reporter_name, handler_name, handle_result, occur_time, remark)
SELECT 'EX20261217001', '自动锁螺丝机卡料导致1号装配线停线', 'EQUIPMENT', 'HIGH', 'OPEN', o.id, s.id, e.id,
       'EQ-ASM-001 连续出现供料卡顿报警，已暂停自动工位改人工临时顶岗。', '陈涛', '', '', '2026-12-17 11:25:00', '需设备部优先处理'
FROM mes_work_order o, mes_workstation s, mes_equipment e
WHERE o.order_no = 'WO20261217002' AND s.station_code = 'ST-ASM-01' AND e.equipment_code = 'EQ-ASM-001';

INSERT IGNORE INTO mes_exception (exception_no, title, exception_type, severity, status, work_order_id, workstation_id, description, reporter_name, handler_name, handle_result, occur_time, remark)
SELECT 'EX20261217002', '温压传感器线边余量不足安全库存', 'MATERIAL', 'MEDIUM', 'HANDLING', o.id, s.id,
       'MAT-RAW-004 当前线边库仅剩 45 PCS，低于安全库存 120 PCS，影响明日 WO20261217004 排产。', '李敏', '仓库-吴刚', '已向中心仓发起紧急调拨，预计14:00到位', '2026-12-17 10:15:00', ''
FROM mes_work_order o, mes_workstation s
WHERE o.order_no = 'WO20261217002' AND s.station_code = 'ST-ASM-01';

INSERT IGNORE INTO mes_exception (exception_no, title, exception_type, severity, status, work_order_id, description, reporter_name, handler_name, handle_result, occur_time, close_time, remark)
SELECT 'EX20261216001', '外壳喷涂色差轻微偏暗', 'QUALITY', 'LOW', 'CLOSED', o.id,
       '首批来料中有5件外壳氧化色差，已隔离并由供应商补发合格件。', '赵静', '质量-孙丽', '隔离退回供应商并完成替代件复检合格', '2026-12-16 14:00:00', '2026-12-16 16:30:00', ''
FROM mes_work_order o WHERE o.order_no = 'WO20261217001';

-- 11. 线边库存与流水（含低于安全库存的预警物料）
INSERT IGNORE INTO mes_inventory (material_id, workshop_id, location, batch_no, qty, locked_qty, remark)
SELECT m.id, w.id, 'LINE-A1', 'LOT-261201', 180.0000, 0.0000, '库存充足'
FROM mes_material m, mes_workshop w WHERE m.material_code = 'MAT-RAW-001' AND w.workshop_code = 'WS-01';

INSERT IGNORE INTO mes_inventory (material_id, workshop_id, location, batch_no, qty, locked_qty, remark)
SELECT m.id, w.id, 'LINE-B1', 'LOT-261205', 65.0000, 0.0000, '低于安全库存80，需补料'
FROM mes_material m, mes_workshop w WHERE m.material_code = 'MAT-RAW-002' AND w.workshop_code = 'WS-02';

INSERT IGNORE INTO mes_inventory (material_id, workshop_id, location, batch_no, qty, locked_qty, remark)
SELECT m.id, w.id, 'LINE-B2', 'LOT-261208', 95.0000, 0.0000, '库存正常'
FROM mes_material m, mes_workshop w WHERE m.material_code = 'MAT-RAW-003' AND w.workshop_code = 'WS-02';

INSERT IGNORE INTO mes_inventory (material_id, workshop_id, location, batch_no, qty, locked_qty, remark)
SELECT m.id, w.id, 'LINE-B1', 'LOT-261210', 45.0000, 0.0000, '低于安全库存120，急需补料'
FROM mes_material m, mes_workshop w WHERE m.material_code = 'MAT-RAW-004' AND w.workshop_code = 'WS-02';

INSERT IGNORE INTO mes_inventory (material_id, workshop_id, location, batch_no, qty, locked_qty, remark)
SELECT m.id, w.id, 'LINE-B1', 'LOT-261215', 70.0000, 0.0000, '半成品缓冲库'
FROM mes_material m, mes_workshop w WHERE m.material_code = 'MAT-SEMI-001' AND w.workshop_code = 'WS-02';

INSERT IGNORE INTO mes_inventory_txn (txn_no, txn_type, material_id, workshop_id, work_order_id, location, batch_no, change_qty, balance_qty, operator_name, txn_time, remark)
SELECT 'TX20261217001', 'INBOUND', m.id, w.id, NULL, 'LINE-B1', 'LOT-261210', 200.0000, 200.0000, '吴刚', '2026-12-17 08:05:00', '早班线边配料入库'
FROM mes_material m, mes_workshop w WHERE m.material_code = 'MAT-RAW-004' AND w.workshop_code = 'WS-02';

INSERT IGNORE INTO mes_inventory_txn (txn_no, txn_type, material_id, workshop_id, work_order_id, location, batch_no, change_qty, balance_qty, operator_name, txn_time, remark)
SELECT 'TX20261217002', 'ISSUE', m.id, w.id, o.id, 'LINE-B1', 'LOT-261210', -155.0000, 45.0000, '陈涛', '2026-12-17 09:00:00', 'WO20261217002 产线领料'
FROM mes_material m, mes_workshop w, mes_work_order o
WHERE m.material_code = 'MAT-RAW-004' AND w.workshop_code = 'WS-02' AND o.order_no = 'WO20261217002';
