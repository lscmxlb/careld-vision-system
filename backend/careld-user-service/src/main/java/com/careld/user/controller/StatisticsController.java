package com.careld.user.controller;

import com.careld.common.result.Result;
import com.careld.common.security.DataScopeHelper;
import com.careld.user.dto.StatisticsDtos;
import com.careld.user.service.StatisticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Map;

/**
 * 数据统计控制器
 */
@Tag(name = "数据统计")
@RestController
@RequestMapping("/api/v1/statistics")
@RequiredArgsConstructor
public class StatisticsController {

    private final StatisticsService statisticsService;

    @Operation(summary = "看板统计")
    @GetMapping("/dashboard")
    public Result<StatisticsDtos.DashboardStats> dashboard(@RequestParam(value = "storeId", required = false) Long storeId) {
        return Result.success(statisticsService.dashboard(DataScopeHelper.resolveStoreId(storeId)));
    }

    @Operation(summary = "医生端工作台统计（儿童档案/当前已预约/已完成养护）")
    @GetMapping("/workbench")
    public Result<StatisticsDtos.WorkbenchStats> workbench(@RequestParam(value = "storeId", required = false) Long storeId) {
        return Result.success(statisticsService.workbenchStats(DataScopeHelper.resolveStoreId(storeId)));
    }

    @Operation(summary = "医院数据统计（基本信息 + 动态统计）")
    @GetMapping("/store-overview")
    public Result<StatisticsDtos.StoreOverview> storeOverview(@RequestParam("storeId") Long storeId) {
        return Result.success(statisticsService.storeOverview(DataScopeHelper.resolveStoreId(storeId)));
    }

    @Operation(summary = "医院数据统计-按时间段统计（新增档案/授权次数与数量/预约/养护）")
    @GetMapping("/store-period-stats")
    public Result<StatisticsDtos.StorePeriodStats> storePeriodStats(
            @RequestParam("storeId") Long storeId,
            @RequestParam("startDate") LocalDate startDate,
            @RequestParam("endDate") LocalDate endDate) {
        return Result.success(statisticsService.storePeriodStats(
                DataScopeHelper.resolveStoreId(storeId), startDate, endDate));
    }

    @Operation(summary = "门店客流统计")
    @GetMapping("/store-traffic")
    public Result<StatisticsDtos.StoreTraffic> storeTraffic(
            @RequestParam(value = "storeId", required = false) Long storeId,
            @RequestParam(value = "startDate", required = false) LocalDate startDate,
            @RequestParam(value = "endDate", required = false) LocalDate endDate,
            @RequestParam(value = "groupBy", defaultValue = "day") String groupBy) {
        LocalDate end = endDate != null ? endDate : LocalDate.now();
        LocalDate start = startDate != null ? startDate : end.minusDays(30);
        return Result.success(statisticsService.storeTraffic(DataScopeHelper.resolveStoreId(storeId), start, end, groupBy));
    }

    @Operation(summary = "视力改善统计")
    @GetMapping("/vision-improvement")
    public Result<StatisticsDtos.VisionImprovement> visionImprovement(
            @RequestParam(value = "storeId", required = false) Long storeId,
            @RequestParam(value = "startDate", required = false) LocalDate startDate,
            @RequestParam(value = "endDate", required = false) LocalDate endDate) {
        LocalDate end = endDate != null ? endDate : LocalDate.now();
        LocalDate start = startDate != null ? startDate : end.minusDays(30);
        return Result.success(statisticsService.visionImprovement(DataScopeHelper.resolveStoreId(storeId), start, end));
    }

    @Operation(summary = "全国门店数据汇总")
    @GetMapping("/national-summary")
    public Result<StatisticsDtos.NationalSummary> nationalSummary(
            @RequestParam(value = "startDate", required = false) LocalDate startDate,
            @RequestParam(value = "endDate", required = false) LocalDate endDate) {
        LocalDate end = endDate != null ? endDate : LocalDate.now();
        LocalDate start = startDate != null ? startDate : end.minusDays(30);
        return Result.success(statisticsService.nationalSummary(start, end));
    }

    @Operation(summary = "预约/检测趋势")
    @GetMapping("/weekly-trend")
    public Result<StatisticsDtos.WeeklyTrend> weeklyTrend(
            @RequestParam(value = "storeId", required = false) Long storeId,
            @RequestParam(value = "period", defaultValue = "week") String period) {
        return Result.success(statisticsService.weeklyTrend(DataScopeHelper.resolveStoreId(storeId), period));
    }

    @Operation(summary = "视力检测统计")
    @GetMapping("/vision-stats")
    public Result<StatisticsDtos.VisionStatistics> visionStats(
            @RequestParam(value = "storeId", required = false) Long storeId,
            @RequestParam(value = "startDate", required = false) LocalDate startDate,
            @RequestParam(value = "endDate", required = false) LocalDate endDate) {
        LocalDate end = endDate != null ? endDate : LocalDate.now();
        LocalDate start = startDate != null ? startDate : end.minusDays(30);
        return Result.success(statisticsService.visionStats(DataScopeHelper.resolveStoreId(storeId), start, end));
    }

    @Operation(summary = "数据导出")
    @PostMapping("/export")
    public Result<StatisticsDtos.ExportResponse> export(@RequestBody Map<String, Object> body) {
        String exportType = body.get("exportType") == null ? null : String.valueOf(body.get("exportType"));
        Long storeId = body.get("storeId") == null ? null : Long.valueOf(body.get("storeId").toString());
        storeId = DataScopeHelper.resolveStoreId(storeId);
        LocalDate startDate = LocalDate.parse(String.valueOf(body.get("startDate")));
        LocalDate endDate = LocalDate.parse(String.valueOf(body.get("endDate")));
        String format = body.get("format") == null ? "csv" : String.valueOf(body.get("format"));
        return Result.success(statisticsService.export(exportType, storeId, startDate, endDate, format));
    }
}
