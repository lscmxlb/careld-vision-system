package com.careld.child.controller;

import com.careld.child.dto.ChildRequest;
import com.careld.child.entity.ChildProfile;
import com.careld.child.entity.ChildServiceRecord;
import com.careld.child.service.ChildService;
import com.careld.common.exception.BusinessException;
import com.careld.common.log.OperationLog;
import com.careld.common.result.PageResult;
import com.careld.common.result.Result;
import com.careld.common.security.DataScopeHelper;
import com.careld.common.security.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

@Tag(name = "儿童档案管理")
@RestController
@RequestMapping("/api/v1/children")
@RequiredArgsConstructor
public class ChildController {
    private final ChildService childService;

    @Value("${encryption.key:careld-vision-encrypt-key-32byte}")
    private String aesKey;

    @GetMapping
    public Result<List<ChildProfile>> list(@RequestParam(value = "storeId", required = false) Long storeId,
                                           @RequestParam(value = "auditStatus", required = false) Integer auditStatus,
                                           @RequestParam(value = "parentUserId", required = false) Long parentUserId,
                                           @RequestParam(value = "keyword", required = false) String keyword,
                                           @RequestParam(value = "includeDisabled", required = false) Boolean includeDisabled,
                                           @RequestParam(value = "remainingCountMin", required = false) Integer remainingCountMin,
                                           @RequestParam(value = "status", required = false) Integer status,
                                           @RequestParam(value = "statuses", required = false) String statuses) {
        // 数据权限：家长按本人孩子过滤（门店不强制，可为异地医院），其他角色注入 storeId
        Long effectiveStoreId = DataScopeHelper.resolveStoreIdWithParentChoice(storeId);
        Long effectiveParentUserId = DataScopeHelper.resolveUserId(parentUserId);
        return Result.success(childService.listProfiles(effectiveStoreId, auditStatus, effectiveParentUserId, keyword, Boolean.TRUE.equals(includeDisabled), status, parseStatuses(statuses), remainingCountMin, aesKey));
    }

    /** statuses 逗号分隔多状态（医院端「全部」=0,1，不含已隐藏 2） */
    private List<Integer> parseStatuses(String statuses) {
        if (statuses == null || statuses.isBlank()) {
            return null;
        }
        try {
            return Arrays.stream(statuses.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .map(Integer::parseInt)
                    .toList();
        } catch (NumberFormatException e) {
            throw new BusinessException(400, "statuses 参数格式错误");
        }
    }

    @GetMapping("/pending-count")
    public Result<Long> pendingCount(@RequestParam(value = "storeId", required = false) Long storeId,
                                     @RequestParam(value = "parentUserId", required = false) Long parentUserId) {
        // 数据权限：家长按本人孩子过滤（门店不强制），其他角色注入 storeId
        Long effectiveStoreId = DataScopeHelper.resolveStoreIdWithParentChoice(storeId);
        Long effectiveParentUserId = DataScopeHelper.resolveUserId(parentUserId);
        return Result.success(childService.countPending(effectiveStoreId, effectiveParentUserId));
    }

    @Operation(summary = "按监护人手机号精确核验本店儿童（门店预约选人用）")
    @GetMapping("/by-phone")
    public Result<List<ChildProfile>> searchByGuardianPhone(@RequestParam("phone") String phone,
                                                            @RequestParam(value = "storeId", required = false) Long storeId) {
        if (phone == null || !phone.matches("^1[3-9]\\d{9}$")) {
            throw new BusinessException(400, "请输入正确的11位手机号");
        }
        Long effectiveStoreId = DataScopeHelper.resolveStoreId(storeId);
        if (effectiveStoreId == null) {
            throw new BusinessException(400, "缺少门店信息，无法查询");
        }
        return Result.success(childService.searchByGuardianPhone(effectiveStoreId, phone, aesKey));
    }

    @Operation(summary = "预约选人选项（已审核且启用，明文姓名/手机号+剩余次数）")
    @GetMapping("/pick-options")
    public Result<List<ChildProfile>> pickOptions(@RequestParam(value = "storeId", required = false) Long storeId,
                                                  @RequestParam(value = "keyword", required = false) String keyword) {
        Long effectiveStoreId = DataScopeHelper.resolveStoreId(storeId);
        if (effectiveStoreId == null) {
            throw new BusinessException(400, "缺少门店信息，无法查询");
        }
        return Result.success(childService.pickOptions(effectiveStoreId, keyword, aesKey));
    }

    @Operation(summary = "家长按登录手机号认领未绑定的儿童档案（登录后自动调用）")
    @PostMapping("/claim-by-phone")
    public Result<Map<String, Object>> claimByPhone() {
        return Result.success(childService.claimByPhone(aesKey));
    }

    @GetMapping("/{id}")
    public Result<ChildProfile> get(@PathVariable Long id) {
        return Result.success(childService.getProfile(id, aesKey));
    }

    @OperationLog(module = "children", action = "create", description = "新建儿童档案")
    @PostMapping
    public Result<Long> create(@RequestBody ChildRequest request) {
        // 将前端字段映射到实体
        ChildProfile profile = new ChildProfile();
        profile.setNameMask(request.getName());        // 前端 name → 实体 nameMask
        profile.setPhoneMask(request.getPhone());      // 前端 phone → 实体 phoneMask
        profile.setParentName(request.getParentName());
        profile.setRelation(request.getRelation());
        profile.setDoctorId(request.getDoctorId());
        profile.setDoctorName(request.getDoctorName());
        profile.setBirthDate(request.getBirthDate());
        profile.setGender(request.getGender());
        profile.setHomeAddress(request.getHomeAddress());
        profile.setSchool(request.getSchool());
        profile.setDeliveryType(request.getDeliveryType());
        profile.setBedtime(request.getBedtime());
        profile.setWakeTime(request.getWakeTime());
        profile.setEyeCondition(request.getEyeCondition());
        profile.setNakedVisionBoth(request.getNakedVisionBoth());
        profile.setNakedVisionLeft(request.getNakedVisionLeft());
        profile.setNakedVisionRight(request.getNakedVisionRight());
        profile.setMedicalHistory(request.getMedicalHistory());
        profile.setAllergyInfo(request.getAllergyInfo());
        profile.setFamilyHistory(request.getFamilyHistory());
        // storeId: 前端未传则归属当前用户所在门店（避免门店用户创建后因数据权限看不到）
        Long storeId = request.getStoreId();
        if (storeId == null) {
            storeId = UserContext.getCurrentStoreId() != null ? UserContext.getCurrentStoreId() : 1L;
        }
        profile.setStoreId(storeId);
        // 来源标记：家长（user_type=3）添加 → 待审核并绑定家长；医院侧添加 → 来源医生
        if (UserContext.getCurrentUserType() != null && UserContext.getCurrentUserType() == 3) {
            profile.setSourceType(1);
            profile.setParentUserId(UserContext.getCurrentUserId());
        } else {
            profile.setSourceType(2);
            profile.setSourceUserId(UserContext.getCurrentUserId());
        }
        return Result.success(childService.createProfile(profile, aesKey));
    }

    @OperationLog(module = "children", action = "update", description = "编辑儿童档案")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody ChildRequest request) {
        ChildProfile profile = new ChildProfile();
        profile.setNameMask(request.getName());
        profile.setPhoneMask(request.getPhone());
        profile.setParentName(request.getParentName());
        profile.setRelation(request.getRelation());
        profile.setDoctorId(request.getDoctorId());
        profile.setDoctorName(request.getDoctorName());
        profile.setBirthDate(request.getBirthDate());
        profile.setGender(request.getGender());
        profile.setHomeAddress(request.getHomeAddress());
        profile.setSchool(request.getSchool());
        profile.setDeliveryType(request.getDeliveryType());
        profile.setBedtime(request.getBedtime());
        profile.setWakeTime(request.getWakeTime());
        profile.setEyeCondition(request.getEyeCondition());
        profile.setNakedVisionBoth(request.getNakedVisionBoth());
        profile.setNakedVisionLeft(request.getNakedVisionLeft());
        profile.setNakedVisionRight(request.getNakedVisionRight());
        profile.setMedicalHistory(request.getMedicalHistory());
        profile.setAllergyInfo(request.getAllergyInfo());
        profile.setFamilyHistory(request.getFamilyHistory());
        childService.updateProfile(id, profile, aesKey);
        return Result.success();
    }

    @OperationLog(module = "children", action = "audit", description = "审核儿童档案")
    @PostMapping("/{id}/audit")
    public Result<Void> audit(@PathVariable Long id, @RequestBody Map<String, Object> params,
                              @RequestAttribute("userId") Long userId) {
        Long doctorId = params.get("doctorId") == null ? null : ((Number) params.get("doctorId")).longValue();
        childService.auditProfile(id, (Integer) params.get("auditStatus"),
                (String) params.get("auditRemark"), userId, doctorId, (String) params.get("doctorName"));
        return Result.success();
    }

    @OperationLog(module = "children", action = "status", description = "儿童档案状态变更")
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestBody Map<String, Object> params,
                                     @RequestAttribute("userId") Long userId) {
        childService.updateStatus(id, (Integer) params.get("status"), userId);
        return Result.success();
    }

    @OperationLog(module = "children", action = "restore", description = "恢复已删除档案")
    @Operation(summary = "恢复已删除（隐藏）档案（医生端/医院端）")
    @PutMapping("/{id}/restore")
    public Result<Void> restore(@PathVariable Long id) {
        childService.restoreProfile(id);
        return Result.success();
    }

    @GetMapping("/search")
    public Result<List<ChildProfile>> search(@RequestParam("storeId") Long storeId, @RequestParam("keyword") String keyword) {
        return Result.success(childService.searchForTv(storeId, keyword));
    }

    @Operation(summary = "剩余可约次数")
    @GetMapping("/{id}/remaining-count")
    public Result<Integer> remainingCount(@PathVariable Long id) {
        ChildProfile profile = childService.getProfile(id, aesKey);
        return Result.success(profile.getRemainingCount() == null ? 0 : profile.getRemainingCount());
    }

    @OperationLog(module = "children", action = "grant", description = "授权可约次数")
    @Operation(summary = "添加服务记录（授予可约次数，需缴费金额/缴费方式/开单医生）")
    @PostMapping("/{id}/service-records")
    public Result<Long> addServiceRecord(@PathVariable Long id,
                                         @RequestBody Map<String, Object> body,
                                         @RequestAttribute("userId") Long userId) {
        Integer count = body.get("changeCount") == null ? null : ((Number) body.get("changeCount")).intValue();
        BigDecimal paymentAmount = body.get("paymentAmount") == null ? null
                : new BigDecimal(body.get("paymentAmount").toString());
        String paymentMethod = (String) body.get("paymentMethod");
        Long doctorId = body.get("doctorId") == null ? null : ((Number) body.get("doctorId")).longValue();
        String doctorName = (String) body.get("doctorName");
        String remark = (String) body.get("remark");
        return Result.success(childService.grantServiceRecord(id, count, paymentAmount,
                paymentMethod, doctorId, doctorName, remark, userId));
    }

    @Operation(summary = "服务次数变更流水")
    @GetMapping("/{id}/service-records")
    public Result<List<ChildServiceRecord>> serviceRecords(@PathVariable Long id) {
        return Result.success(childService.listServiceRecords(id));
    }

    @Operation(summary = "授权记录分页（含预约授权与体验卡兑换）")
    @GetMapping("/service-records/page")
    public Result<PageResult<ChildServiceRecord>> authorizationRecordPage(
            @RequestParam(value = "storeId", required = false) Long storeId,
            @RequestParam(value = "childName", required = false) String childName,
            @RequestParam(value = "phone", required = false) String phone,
            @RequestParam(value = "changeType", required = false) Integer changeType,
            @RequestParam(value = "doctorName", required = false) String doctorName,
            @RequestParam(value = "startDate", required = false) String startDate,
            @RequestParam(value = "endDate", required = false) String endDate,
            @RequestParam(value = "page", defaultValue = "1") Integer page,
            @RequestParam(value = "size", defaultValue = "10") Integer size) {
        // 数据权限：家长按所选医院（可为异地），其他角色沿用原逻辑
        Long effectiveStoreId = DataScopeHelper.resolveStoreIdWithParentChoice(storeId);
        return Result.success(childService.pageAuthorizationRecords(effectiveStoreId, childName, phone,
                changeType, doctorName, startDate, endDate, page, size, aesKey));
    }

    @OperationLog(module = "children", action = "cancelGrant", description = "取消授权（作废授权记录）")
    @Operation(summary = "取消授权：作废授权记录并扣减儿童可用次数（取消原因必填）")
    @PostMapping("/service-records/{id}/cancel")
    public Result<Void> cancelAuthorization(@PathVariable Long id,
                                            @RequestBody Map<String, Object> body,
                                            @RequestAttribute("userId") Long userId) {
        String reason = body == null || body.get("reason") == null ? null : body.get("reason").toString();
        childService.cancelAuthorization(id, userId, reason);
        return Result.success();
    }

    @Operation(summary = "授权记录开单医生姓名选项（去重，供筛选下拉）")
    @GetMapping("/service-records/doctor-names")
    public Result<List<String>> authorizationDoctorNames(
            @RequestParam(value = "storeId", required = false) Long storeId) {
        Long effectiveStoreId = DataScopeHelper.resolveStoreIdWithParentChoice(storeId);
        return Result.success(childService.listAuthorizationDoctorNames(effectiveStoreId));
    }

    @OperationLog(module = "children", action = "delete", description = "删除（隐藏）儿童档案")
    @Operation(summary = "家长删除档案（隐藏，可被医生端/医院端恢复）")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        childService.hideProfile(id);
        return Result.success();
    }
}
