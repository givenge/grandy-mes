package com.grandy.web.service;

import cn.hutool.core.util.StrUtil;
import com.grandy.framework.exception.BusinessException;
import com.grandy.framework.exception.ResultCode;
import com.grandy.web.domain.*;
import com.grandy.web.domain.dto.*;
import lombok.RequiredArgsConstructor;
import org.babyfish.jimmer.Page;
import org.babyfish.jimmer.sql.JSqlClient;
import org.babyfish.jimmer.sql.ast.mutation.SaveMode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;

@Service
@RequiredArgsConstructor
public class MesEquipmentOeeService {

    private final JSqlClient sqlClient;

    public MesEquipmentOeeDetailView selectById(Long id) {
        return sqlClient.findById(MesEquipmentOeeDetailView.class, id);
    }

    public Page<MesEquipmentOeePageView> selectPage(MesEquipmentOeeSpecification spec, PageQuery pageQuery) {
        MesEquipmentOeeTable table = MesEquipmentOeeTable.$;
        return sqlClient.createQuery(table)
                .where(spec)
                .orderBy(table.recordDate().desc(), table.id().desc())
                .select(table.fetch(MesEquipmentOeePageView.class))
                .fetchPage(pageQuery.getOffset() / pageQuery.getPageSize(), pageQuery.getPageSize());
    }

    public List<MesEquipmentOeePageView> selectList(MesEquipmentOeeSpecification spec) {
        MesEquipmentOeeTable table = MesEquipmentOeeTable.$;
        return sqlClient.createQuery(table)
                .where(spec)
                .orderBy(table.recordDate().desc(), table.id().desc())
                .select(table.fetch(MesEquipmentOeePageView.class))
                .execute();
    }

    /**
     * 综合 OEE 看板数据：平均三率与 OEE、设备对比、停机原因分布
     */
    public Map<String, Object> getOeeDashboard(LocalDate recordDate) {
        MesEquipmentOeeTable table = MesEquipmentOeeTable.$;
        List<MesEquipmentOeePageView> rows = sqlClient.createQuery(table)
                .whereIf(recordDate != null, () -> table.recordDate().eq(recordDate))
                .orderBy(table.recordDate().desc(), table.oeeRate().desc())
                .select(table.fetch(MesEquipmentOeePageView.class))
                .execute();

        BigDecimal sumAvail = BigDecimal.ZERO;
        BigDecimal sumPerf = BigDecimal.ZERO;
        BigDecimal sumQual = BigDecimal.ZERO;
        BigDecimal sumOee = BigDecimal.ZERO;
        int totalDowntime = 0;

        Map<String, Integer> downtimeByReason = new LinkedHashMap<>();
        Map<String, List<BigDecimal>> eqOeeMap = new LinkedHashMap<>();

        for (MesEquipmentOeePageView r : rows) {
            sumAvail = sumAvail.add(r.getAvailabilityRate());
            sumPerf = sumPerf.add(r.getPerformanceRate());
            sumQual = sumQual.add(r.getQualityRate());
            sumOee = sumOee.add(r.getOeeRate());
            totalDowntime += r.getDowntimeMinutes();

            if (r.getDowntimeMinutes() > 0) {
                String reason = StrUtil.isNotBlank(r.getDowntimeReason()) ? r.getDowntimeReason() : "OTHER";
                downtimeByReason.merge(reason, r.getDowntimeMinutes(), Integer::sum);
            }
            String eqLabel = StrUtil.isNotBlank(r.getEquipmentName()) ? r.getEquipmentName() : r.getEquipmentCode();
            eqOeeMap.computeIfAbsent(eqLabel, k -> new ArrayList<>()).add(r.getOeeRate());
        }

        int n = rows.size();
        BigDecimal avgAvail = n > 0 ? sumAvail.divide(BigDecimal.valueOf(n), 2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        BigDecimal avgPerf = n > 0 ? sumPerf.divide(BigDecimal.valueOf(n), 2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        BigDecimal avgQual = n > 0 ? sumQual.divide(BigDecimal.valueOf(n), 2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        BigDecimal avgOee = n > 0 ? sumOee.divide(BigDecimal.valueOf(n), 2, RoundingMode.HALF_UP) : BigDecimal.ZERO;

        List<Map<String, Object>> equipmentComparison = new ArrayList<>();
        for (Map.Entry<String, List<BigDecimal>> entry : eqOeeMap.entrySet()) {
            BigDecimal sum = entry.getValue().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal avg = sum.divide(BigDecimal.valueOf(entry.getValue().size()), 2, RoundingMode.HALF_UP);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("equipmentName", entry.getKey());
            item.put("oeeRate", avg);
            equipmentComparison.add(item);
        }

        List<Map<String, Object>> downtimeReasons = new ArrayList<>();
        downtimeByReason.entrySet().stream()
                .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                .forEach(e -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("reason", e.getKey());
                    item.put("minutes", e.getValue());
                    downtimeReasons.add(item);
                });

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("recordCount", n);
        summary.put("avgAvailability", avgAvail);
        summary.put("avgPerformance", avgPerf);
        summary.put("avgQuality", avgQual);
        summary.put("avgOee", avgOee);
        summary.put("totalDowntimeMinutes", totalDowntime);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("summary", summary);
        result.put("equipmentComparison", equipmentComparison);
        result.put("downtimeReasons", downtimeReasons);
        result.put("records", rows);
        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    public Long insert(MesEquipmentOeeSaveInput input) {
        int planned = input.getPlannedMinutes() != null ? input.getPlannedMinutes() : 480;
        int downtime = input.getDowntimeMinutes() != null ? input.getDowntimeMinutes() : 0;
        BigDecimal cycle = input.getIdealCycleSec() != null ? input.getIdealCycleSec() : BigDecimal.valueOf(60);
        int total = input.getTotalOutput() != null ? input.getTotalOutput() : 0;
        int good = input.getGoodOutput() != null ? Math.min(input.getGoodOutput(), total) : 0;
        OeeRates rates = calculateOee(planned, downtime, cycle, total, good);

        MesEquipmentOee entity = MesEquipmentOeeDraft.$.produce(input.toEntity(), draft -> {
            if (StrUtil.isBlank(input.getShiftName())) draft.setShiftName("白班");
            draft.setPlannedMinutes(planned);
            draft.setDowntimeMinutes(downtime);
            draft.setIdealCycleSec(cycle);
            draft.setTotalOutput(total);
            draft.setGoodOutput(good);
            draft.setAvailabilityRate(rates.availability);
            draft.setPerformanceRate(rates.performance);
            draft.setQualityRate(rates.quality);
            draft.setOeeRate(rates.oee);
            if (StrUtil.isBlank(input.getSourceType())) draft.setSourceType("MANUAL");
        });
        return sqlClient.saveCommand(entity).setMode(SaveMode.INSERT_ONLY).execute().getModifiedEntity().id();
    }

    @Transactional(rollbackFor = Exception.class)
    public Boolean update(MesEquipmentOeeUpdateInput input) {
        MesEquipmentOee existing = sqlClient.findById(MesEquipmentOee.class, input.getId());
        if (existing == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "OEE记录不存在");
        }
        int planned = input.getPlannedMinutes() != null ? input.getPlannedMinutes() : existing.plannedMinutes();
        int downtime = input.getDowntimeMinutes() != null ? input.getDowntimeMinutes() : existing.downtimeMinutes();
        BigDecimal cycle = input.getIdealCycleSec() != null ? input.getIdealCycleSec() : existing.idealCycleSec();
        int total = input.getTotalOutput() != null ? input.getTotalOutput() : existing.totalOutput();
        int good = input.getGoodOutput() != null ? Math.min(input.getGoodOutput(), total) : existing.goodOutput();
        OeeRates rates = calculateOee(planned, downtime, cycle, total, good);

        MesEquipmentOee entity = MesEquipmentOeeDraft.$.produce(input.toEntity(), draft -> {
            draft.setPlannedMinutes(planned);
            draft.setDowntimeMinutes(downtime);
            draft.setIdealCycleSec(cycle);
            draft.setTotalOutput(total);
            draft.setGoodOutput(good);
            draft.setAvailabilityRate(rates.availability);
            draft.setPerformanceRate(rates.performance);
            draft.setQualityRate(rates.quality);
            draft.setOeeRate(rates.oee);
        });
        return sqlClient.saveCommand(entity).setMode(SaveMode.UPDATE_ONLY).execute().getTotalAffectedRowCount() > 0;
    }

    /**
     * 接入设备遥测数据（MQTT 订阅或前端模拟上报）：
     * 1) 实时更新设备状态
     * 2) 累加今日白班 OEE 产出/停机并重算三率与综合 OEE
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> ingestTelemetry(
            String equipmentCode,
            String status,
            int outputDelta,
            int goodDelta,
            int downtimeDelta,
            String downtimeReason
    ) {
        if (StrUtil.isBlank(equipmentCode)) {
            throw new BusinessException(ResultCode.FAIL, "设备编码不能为空");
        }
        MesEquipmentTable eqTable = MesEquipmentTable.$;
        MesEquipment equipment = sqlClient.createQuery(eqTable)
                .where(eqTable.equipmentCode().eq(equipmentCode.trim()))
                .select(eqTable)
                .fetchOneOrNull();
        if (equipment == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "未找到设备: " + equipmentCode);
        }

        if (StrUtil.isNotBlank(status)) {
            MesEquipment updatedEq = MesEquipmentDraft.$.produce(draft -> {
                draft.setId(equipment.id());
                draft.setStatus(status.trim().toUpperCase());
            });
            sqlClient.saveCommand(updatedEq).setMode(SaveMode.UPDATE_ONLY).execute();
        }

        LocalDate today = LocalDate.now();
        String shift = "白班";
        MesEquipmentOeeTable oeeTable = MesEquipmentOeeTable.$;
        MesEquipmentOee existing = sqlClient.createQuery(oeeTable)
                .where(oeeTable.equipmentId().eq(equipment.id()))
                .where(oeeTable.recordDate().eq(today))
                .where(oeeTable.shiftName().eq(shift))
                .select(oeeTable)
                .fetchOneOrNull();

        int planned = existing != null ? existing.plannedMinutes() : 480;
        int downtime = Math.max(0, (existing != null ? existing.downtimeMinutes() : 0) + Math.max(0, downtimeDelta));
        int total = Math.max(0, (existing != null ? existing.totalOutput() : 0) + Math.max(0, outputDelta));
        int good = Math.min(total, Math.max(0, (existing != null ? existing.goodOutput() : 0) + Math.max(0, goodDelta)));
        BigDecimal cycle = existing != null ? existing.idealCycleSec() : BigDecimal.valueOf(120);
        String reason = StrUtil.isNotBlank(downtimeReason)
                ? downtimeReason.trim().toUpperCase()
                : (existing != null ? existing.downtimeReason() : "");

        OeeRates rates = calculateOee(planned, downtime, cycle, total, good);

        MesEquipmentOee saved;
        if (existing != null) {
            saved = MesEquipmentOeeDraft.$.produce(draft -> {
                draft.setId(existing.id());
                draft.setDowntimeMinutes(downtime);
                draft.setDowntimeReason(reason);
                draft.setTotalOutput(total);
                draft.setGoodOutput(good);
                draft.setAvailabilityRate(rates.availability);
                draft.setPerformanceRate(rates.performance);
                draft.setQualityRate(rates.quality);
                draft.setOeeRate(rates.oee);
                draft.setSourceType("MQTT");
            });
            sqlClient.saveCommand(saved).setMode(SaveMode.UPDATE_ONLY).execute();
        } else {
            saved = MesEquipmentOeeDraft.$.produce(draft -> {
                draft.applyEquipment(e -> e.setId(equipment.id()));
                draft.setRecordDate(today);
                draft.setShiftName(shift);
                draft.setPlannedMinutes(planned);
                draft.setDowntimeMinutes(downtime);
                draft.setDowntimeReason(reason);
                draft.setIdealCycleSec(cycle);
                draft.setTotalOutput(total);
                draft.setGoodOutput(good);
                draft.setAvailabilityRate(rates.availability);
                draft.setPerformanceRate(rates.performance);
                draft.setQualityRate(rates.quality);
                draft.setOeeRate(rates.oee);
                draft.setSourceType("MQTT");
                draft.setRemark("MQTT实时遥测自动汇总");
            });
            sqlClient.saveCommand(saved).setMode(SaveMode.INSERT_ONLY).execute();
        }

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("equipmentCode", equipment.equipmentCode());
        resp.put("equipmentName", equipment.equipmentName());
        resp.put("status", StrUtil.isNotBlank(status) ? status.trim().toUpperCase() : equipment.status());
        resp.put("totalOutput", total);
        resp.put("goodOutput", good);
        resp.put("downtimeMinutes", downtime);
        resp.put("oeeRate", rates.oee);
        return resp;
    }

    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteByIds(Long[] ids) {
        return sqlClient.deleteByIds(MesEquipmentOee.class, Arrays.asList(ids))
                .getTotalAffectedRowCount() > 0;
    }

    public static OeeRates calculateOee(int plannedMin, int downtimeMin, BigDecimal idealCycleSec, int totalOutput, int goodOutput) {
        int runMin = Math.max(0, plannedMin - downtimeMin);
        BigDecimal avail = plannedMin > 0
                ? BigDecimal.valueOf(runMin * 100.0 / plannedMin).setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        BigDecimal perf = BigDecimal.ZERO;
        if (runMin > 0 && idealCycleSec != null && idealCycleSec.compareTo(BigDecimal.ZERO) > 0 && totalOutput > 0) {
            BigDecimal rawPerf = idealCycleSec.multiply(BigDecimal.valueOf(totalOutput))
                    .multiply(BigDecimal.valueOf(100))
                    .divide(BigDecimal.valueOf(runMin * 60L), 2, RoundingMode.HALF_UP);
            perf = rawPerf.min(new BigDecimal("100.00"));
        }
        BigDecimal qual = totalOutput > 0
                ? BigDecimal.valueOf(goodOutput * 100.0 / totalOutput).setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        BigDecimal oee = avail.multiply(perf).multiply(qual)
                .divide(BigDecimal.valueOf(10000), 2, RoundingMode.HALF_UP);
        return new OeeRates(avail, perf, qual, oee);
    }

    public record OeeRates(BigDecimal availability, BigDecimal performance, BigDecimal quality, BigDecimal oee) {}
}
