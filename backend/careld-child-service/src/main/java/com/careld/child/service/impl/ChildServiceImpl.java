package com.careld.child.service.impl;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.careld.child.entity.ChildProfile;
import com.careld.child.entity.ChildServiceRecord;
import com.careld.child.entity.ParentUser;
import com.careld.child.mapper.ChildMapper;
import com.careld.child.mapper.ChildServiceRecordMapper;
import com.careld.child.service.ChildService;
import com.careld.common.exception.BusinessException;
import com.careld.common.notify.NotifyEventTypes;
import com.careld.common.notify.NotifyTaskWriter;
import com.careld.common.result.PageResult;
import com.careld.common.security.AesUtil;
import com.careld.common.security.DataScopeHelper;
import com.careld.common.security.UserContext;
import com.careld.common.utils.MaskUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ChildServiceImpl implements ChildService {

    private static final Set<String> ALLOWED_PAYMENT_METHODS = Set.of("自费支付", "医保-个人余额", "医保-统筹支付", "免费体验", "其它");

    private static final DateTimeFormatter VOID_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private static final int REMARK_MAX_LENGTH = 255;

    /** 医生建档自动创建家长账号的默认初始密码（与医务人员默认密码一致） */
    private static final String DEFAULT_PARENT_PASSWORD = "4009993608";

    private static final BCryptPasswordEncoder PASSWORD_ENCODER = new BCryptPasswordEncoder();

    private final ChildMapper childMapper;
    private final ChildServiceRecordMapper serviceRecordMapper;
    private final NotifyTaskWriter notifyTaskWriter;
    @Override
    @Transactional
    public Long createProfile(ChildProfile profile, String aesKey) {
        String plainPhone = profile.getPhoneMask();
        profile.setNameEncrypted(AesUtil.encrypt(profile.getNameMask(), aesKey));
        profile.setPhoneEncrypted(AesUtil.encrypt(plainPhone, aesKey));
        profile.setNameMask(MaskUtil.maskName(profile.getNameMask()));
        profile.setPhoneMask(MaskUtil.maskPhone(plainPhone));
        // 来源与审核：医生添加自动通过；家长添加默认待审核，门店配置「自动审核」时直接通过（来源由控制器按用户类型设置）
        if (profile.getSourceType() != null && profile.getSourceType() == 1) {
            if (isChildAutoAudit(profile.getStoreId())) {
                profile.setAuditStatus(1);
                profile.setAuditedAt(LocalDateTime.now());
            } else {
                profile.setAuditStatus(0);
            }
        } else {
            profile.setSourceType(2);
            profile.setAuditStatus(1);
        }
        // 家长账号随建档所选医院同步组织信息：家长端建档回写本人账号，医院侧建档按监护人手机号建/绑账号
        Long parentUserId = profile.getParentUserId();
        if (parentUserId != null) {
            syncParentOrg(parentUserId, profile.getStoreId());
        } else if (plainPhone != null && plainPhone.matches("^1[3-9]\\d{9}$")) {
            parentUserId = ensureParentUser(plainPhone, profile.getParentName(), profile.getStoreId());
            if (parentUserId != null) {
                profile.setParentUserId(parentUserId);
            }
        }
        profile.setStatus(1);
        profile.setChildCode(generateChildCode());
        childMapper.insert(profile);
        // 「基础信息-儿童档案-体验服务」：配置赠送时，建档即赠送预约授权次数（家长可直接用该次数预约）
        grantTrialGiftOnCreate(profile);
        // 建档成功通知：医生/医院侧建档即时生效；家长端建档在审核通过时另行通知
        if (profile.getAuditStatus() != null && profile.getAuditStatus() == 1) {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("childCode", profile.getChildCode());
            payload.put("doctorName", profile.getDoctorName());
            notifyTaskWriter.push(profile.getStoreId(), profile.getId(),
                    NotifyEventTypes.CHILD_CREATED, profile.getId(), payload);
        }
        return profile.getId();
    }

    /** 门店「儿童档案」是否为自动审核（appointment_config 无配置按需要审核处理） */
    private boolean isChildAutoAudit(Long storeId) {
        if (storeId == null) {
            return false;
        }
        Integer mode = childMapper.selectChildAuditMode(storeId);
        return mode != null && mode == 1;
    }

    /**
     * 建档赠送体验服务：门店配置「赠送x次体验服务」时，新建档案自动写入一条预约授权流水
     * （change_type=1，与医生手动授权同口径），并增加档案剩余可约次数。
     * 配置实时读取，医院端保存后对后续建档立即生效；未配置/不赠送不处理。
     */
    private void grantTrialGiftOnCreate(ChildProfile profile) {
        if (profile.getStoreId() == null) {
            return;
        }
        Integer enabled = childMapper.selectTrialGiftEnabled(profile.getStoreId());
        if (enabled == null || enabled != 1) {
            return;
        }
        Integer configured = childMapper.selectTrialGiftCount(profile.getStoreId());
        int count = configured == null || configured < 1 ? 1 : configured;
        ChildServiceRecord record = new ChildServiceRecord();
        record.setChildId(profile.getId());
        record.setStoreId(profile.getStoreId());
        record.setChangeType(1);
        record.setChangeCount(count);
        record.setPaymentAmount(BigDecimal.ZERO);
        record.setPaymentMethod("免费体验");
        record.setDoctorId(profile.getDoctorId());
        record.setDoctorName(profile.getDoctorName());
        record.setOperatorId(UserContext.getCurrentUserId());
        record.setRemark("建档赠送体验服务 " + count + " 次");
        serviceRecordMapper.insertRecord(record);
        serviceRecordMapper.changeRemaining(profile.getId(), count);
    }

    /**
     * 按监护人手机号取家长账号：已存在家长账号直接复用（顺带同步所属医院/代理商/运营中心），否则按默认密码新建。
     * 手机号被非家长账号占用时返回 null（无法建号，档案保持未绑定）。
     */
    private Long ensureParentUser(String phone, String parentName, Long storeId) {
        ParentUser exist = childMapper.selectUserByPhone(phone);
        if (exist != null) {
            if (exist.getUserType() == null || exist.getUserType() != 3) {
                return null;
            }
            syncParentOrg(exist.getId(), storeId);
            return exist.getId();
        }
        ParentUser parent = new ParentUser();
        parent.setUsername(phone);
        parent.setPassword(PASSWORD_ENCODER.encode(DEFAULT_PARENT_PASSWORD));
        parent.setRealName(StringUtils.hasText(parentName) ? parentName : "家长" + phone.substring(7));
        parent.setPhone(phone);
        parent.setUserType(3);
        parent.setStoreId(storeId);
        fillParentOrg(parent);
        childMapper.insertParentUser(parent);
        return parent.getId();
    }

    /** 按所选医院回写家长账号的所属医院/代理商/运营中心（每次建档覆盖旧值） */
    private void syncParentOrg(Long userId, Long storeId) {
        if (userId == null || storeId == null) {
            return;
        }
        StoreOrg org = resolveStoreOrg(storeId);
        childMapper.updateParentOrg(userId, storeId, org.centerId(), org.agentId());
    }

    /** 新建账号落库前带上组织链（门店未挂代理商时 center/agent 留空） */
    private void fillParentOrg(ParentUser parent) {
        StoreOrg org = resolveStoreOrg(parent.getStoreId());
        parent.setCenterId(org.centerId());
        parent.setAgentId(org.agentId());
    }

    private record StoreOrg(Long agentId, Long centerId) {
    }

    private StoreOrg resolveStoreOrg(Long storeId) {
        if (storeId == null) {
            return new StoreOrg(null, null);
        }
        Map<String, Object> row = childMapper.selectStoreOrg(storeId);
        if (row == null) {
            return new StoreOrg(null, null);
        }
        Number agentId = (Number) row.get("agentId");
        Number centerId = (Number) row.get("centerId");
        return new StoreOrg(agentId == null ? null : agentId.longValue(),
                centerId == null ? null : centerId.longValue());
    }
    @Override
    @Transactional
    public void updateProfile(Long id, ChildProfile profile, String aesKey) {
        ChildProfile exist = childMapper.selectById(id);
        if (exist == null) throw new BusinessException(404, "档案不存在");
        if (exist.getAuditStatus() == 0) throw new BusinessException(4001, "档案审核中，不可修改");
        // 姓名/手机号以明文传入，更新前须重新加密与脱敏（原实现把明文直接写进掩码列且密文永不更新，
        // 导致掩码列泄漏明文、监护人手机号变更后精确核验永远命中旧号）
        String name = profile.getNameMask();
        if (StringUtils.hasText(name)) {
            profile.setNameEncrypted(AesUtil.encrypt(name, aesKey));
            profile.setNameMask(MaskUtil.maskName(name));
        }
        String phone = profile.getPhoneMask();
        if (StringUtils.hasText(phone)) {
            profile.setPhoneEncrypted(AesUtil.encrypt(phone, aesKey));
            profile.setPhoneMask(MaskUtil.maskPhone(phone));
        }
        profile.setId(id);
        childMapper.updateById(profile);
    }
    @Override
    @Transactional
    public void auditProfile(Long id, Integer auditStatus, String remark, Long auditorId, Long doctorId, String doctorName) {
        if (auditStatus == null || (auditStatus != 0 && auditStatus != 1 && auditStatus != 2)) {
            throw new BusinessException(400, "审核状态非法（0=待审核 1=通过 2=驳回）");
        }
        if (auditStatus == 1 && doctorId == null) {
            throw new BusinessException(400, "审核通过前请指定主治医生");
        }
        ChildProfile exist = childMapper.selectById(id);
        if (exist == null) {
            throw new BusinessException(404, "档案不存在");
        }
        ChildProfile profile = new ChildProfile();
        profile.setId(id);
        profile.setAuditStatus(auditStatus);
        profile.setAuditRemark(remark);
        profile.setAuditedBy(auditorId);
        profile.setAuditedAt(LocalDateTime.now());
        if (doctorId != null) {
            profile.setDoctorId(doctorId);
            profile.setDoctorName(doctorName);
        }
        childMapper.updateById(profile);
        // 建档成功通知：仅「待审核 → 通过」时推送一次，重复审核通过不重复通知
        if (auditStatus == 1 && exist.getAuditStatus() != null && exist.getAuditStatus() == 0) {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("childCode", exist.getChildCode());
            payload.put("doctorName", doctorName != null ? doctorName : exist.getDoctorName());
            notifyTaskWriter.push(exist.getStoreId(), id, NotifyEventTypes.CHILD_CREATED, id, payload);
        }
    }
    @Override
    public ChildProfile getProfile(Long id, String aesKey) {
        ChildProfile profile = childMapper.selectEnrichedById(id);
        if (profile == null) {
            throw new BusinessException(404, "档案不存在");
        }
        // 家长删除的档案（隐藏）对家长本人不可见，等同不存在
        if (UserContext.getCurrentUserType() != null && UserContext.getCurrentUserType() == 3
                && profile.getStatus() != null && profile.getStatus() == 2) {
            throw new BusinessException(404, "档案不存在");
        }
        checkDetailScope(profile);
        enrich(profile);
        // 编辑场景需要明文：解密真实姓名/手机号，解不出时保留掩码兜底
        String plainName = decryptForDetail(profile.getNameEncrypted(), aesKey);
        if (StringUtils.hasText(plainName)) {
            profile.setName(plainName);
        }
        String plainPhone = decryptForDetail(profile.getPhoneEncrypted(), aesKey);
        if (StringUtils.hasText(plainPhone)) {
            profile.setPhone(plainPhone);
        }
        // 响应不下发密文列
        profile.setNameEncrypted(null);
        profile.setPhoneEncrypted(null);
        return profile;
    }

    /**
     * 详情解密：真实密文用 AES 解密；兼容种子数据的 "ENC:明文" 占位格式
     * （test-data.sql 无法在 SQL 内做 AES，密文列存的是占位串）。两者都不行返回 null，保留掩码。
     */
    private String decryptForDetail(String ciphertext, String aesKey) {
        if (!StringUtils.hasText(ciphertext)) {
            return null;
        }
        try {
            return AesUtil.decrypt(ciphertext, aesKey);
        } catch (Exception e) {
            if (ciphertext.startsWith("ENC:")) {
                return ciphertext.substring(4);
            }
            return null;
        }
    }

    /**
     * 详情接口返回明文 PII，按组织绑定链校验可见范围：
     * 门店用户仅本店、家长仅自己绑定的档案，总部/运营中心/代理商/超管放行
     */
    private void checkDetailScope(ChildProfile profile) {
        if (!DataScopeHelper.isRestricted()) {
            return;
        }
        Integer userType = UserContext.getCurrentUserType();
        if (userType != null && (userType == 4 || userType == 5)) {
            return;
        }
        if (userType != null && userType == 3) {
            Long parentUserId = UserContext.getCurrentUserId();
            if (parentUserId == null || !parentUserId.equals(profile.getParentUserId())) {
                throw new BusinessException(403, "无权查看该档案");
            }
            return;
        }
        Long storeId = UserContext.getCurrentStoreId();
        if (storeId == null || !storeId.equals(profile.getStoreId())) {
            throw new BusinessException(403, "无权查看该档案");
        }
    }
    @Override
    public List<ChildProfile> listProfiles(Long storeId, Integer auditStatus, Long parentUserId, String keyword, boolean includeDisabled, Integer status, List<Integer> statuses, Integer remainingCountMin, String aesKey) {
        // 家长视角不可见已隐藏/已禁用档案，也不允许绕过状态过滤
        Integer userType = UserContext.getCurrentUserType();
        if (userType != null && userType == 3) {
            includeDisabled = false;
            status = null;
            statuses = null;
        }
        List<ChildProfile> list = childMapper.selectEnrichedList(storeId, auditStatus, parentUserId, null, includeDisabled, status, statuses);
        for (ChildProfile profile : list) {
            enrich(profile);
            // 列表姓名展示明文（解密失败回退掩码）；手机号仍脱敏
            String plainName = decryptForDetail(profile.getNameEncrypted(), aesKey);
            if (StringUtils.hasText(plainName)) {
                profile.setName(plainName);
            }
        }
        if (remainingCountMin != null) {
            list = list.stream()
                    .filter(p -> (p.getRemainingCount() == null ? 0 : p.getRemainingCount()) > remainingCountMin)
                    .toList();
        }
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            list = list.stream().filter(p -> {
                String nameMask = p.getNameMask();
                String phoneMask = p.getPhoneMask();
                if (nameMask != null && nameMask.contains(kw)) {
                    return true;
                }
                if (phoneMask != null && phoneMask.contains(kw)) {
                    return true;
                }
                String plainName = decryptForDetail(p.getNameEncrypted(), aesKey);
                String plainPhone = decryptForDetail(p.getPhoneEncrypted(), aesKey);
                if (StringUtils.hasText(plainName) && plainName.contains(kw)) {
                    return true;
                }
                if (StringUtils.hasText(plainPhone) && plainPhone.contains(kw)) {
                    return true;
                }
                return false;
            }).toList();
        }
        return list;
    }
    @Override
    public List<ChildProfile> searchForTv(Long storeId, String keyword) {
        List<ChildProfile> list = childMapper.selectByStoreId(storeId);
        for (ChildProfile profile : list) {
            enrich(profile);
        }
        return list;
    }

    @Override
    public List<ChildProfile> searchByGuardianPhone(Long storeId, String phone, String aesKey) {
        List<ChildProfile> all = childMapper.selectEnrichedList(storeId, null, null, null, false, null, null);
        List<ChildProfile> matched = new ArrayList<>();
        String phoneMask = MaskUtil.maskPhone(phone);
        for (ChildProfile profile : all) {
            boolean hit = false;
            String encrypted = profile.getPhoneEncrypted();
            if (StringUtils.hasText(encrypted)) {
                try {
                    hit = phone.equals(AesUtil.decrypt(encrypted, aesKey));
                } catch (Exception ignored) {
                    // 密文损坏/密钥不匹配时退化为掩码比对
                }
            }
            if (!hit) {
                hit = phoneMask != null && phoneMask.equals(profile.getPhoneMask());
            }
            if (hit) {
                matched.add(profile);
            }
        }
        for (ChildProfile profile : matched) {
            enrich(profile);
            // 响应不下发密文列，姓名/手机号返回明文供预约选人展示
            String plainName = decryptForDetail(profile.getNameEncrypted(), aesKey);
            String plainPhone = decryptForDetail(profile.getPhoneEncrypted(), aesKey);
            profile.setNameEncrypted(null);
            profile.setPhoneEncrypted(null);
            profile.setName(plainName);
            profile.setPhone(StringUtils.hasText(plainPhone) ? plainPhone : phone);
        }
        return matched;
    }

    @Override
    public List<ChildProfile> pickOptions(Long storeId, String keyword, String aesKey) {
        List<ChildProfile> list = childMapper.selectEnrichedList(storeId, 1, null, null, false, 1, null);
        String kw = keyword == null ? "" : keyword.trim();
        List<ChildProfile> result = new ArrayList<>();
        for (ChildProfile profile : list) {
            String plainName = decryptForDetail(profile.getNameEncrypted(), aesKey);
            String plainPhone = decryptForDetail(profile.getPhoneEncrypted(), aesKey);
            if (!kw.isEmpty()) {
                boolean hit = (StringUtils.hasText(plainName) && plainName.contains(kw))
                        || (StringUtils.hasText(plainPhone) && plainPhone.contains(kw));
                if (!hit) {
                    continue;
                }
            }
            profile.setNameEncrypted(null);
            profile.setPhoneEncrypted(null);
            profile.setName(plainName);
            profile.setPhone(plainPhone);
            result.add(profile);
        }
        return result;
    }

    /**
     * 填充派生字段：name/phone 兼容字段 + lastVisionTest 嵌套对象
     */
    private void enrich(ChildProfile profile) {
        if (profile == null) {
            return;
        }
        profile.setName(profile.getNameMask());
        profile.setPhone(profile.getPhoneMask());
        if (profile.getLastLeftEye() != null || profile.getLastRightEye() != null || profile.getLastTestTime() != null) {
            profile.setLastVisionTest(new ChildProfile.LastVisionTest(
                    profile.getLastTestTime(), profile.getLastLeftEye(), profile.getLastRightEye()));
        }
    }
    @Override
    public long countPending(Long storeId, Long parentUserId) {
        return childMapper.countPending(storeId, parentUserId);
    }
    @Override
    @Transactional
    public void hideProfile(Long id) {
        ChildProfile exist = childMapper.selectById(id);
        if (exist == null) throw new BusinessException(404, "档案不存在");
        if (exist.getStatus() != null && exist.getStatus() == 2) {
            throw new BusinessException(400, "档案已删除");
        }
        // 家长仅能删除本人绑定的档案；门店用户限本店；总部/运营/代理放行
        if (UserContext.getCurrentUserType() != null && UserContext.getCurrentUserType() == 3) {
            Long uid = UserContext.getCurrentUserId();
            if (uid == null || !uid.equals(exist.getParentUserId())) {
                throw new BusinessException(403, "无权删除该档案");
            }
        } else if (DataScopeHelper.isRestricted()) {
            Long storeId = UserContext.getCurrentStoreId();
            if (storeId == null || !storeId.equals(exist.getStoreId())) {
                throw new BusinessException(403, "无权删除该档案");
            }
        }
        if (childMapper.countUnfinishedReserves(id) > 0) {
            throw new BusinessException(400, "该儿童有尚未完成的预约，暂不能删除档案");
        }
        ChildProfile update = new ChildProfile();
        update.setId(id);
        update.setStatus(2);
        childMapper.updateById(update);
    }

    @Override
    @Transactional
    public void restoreProfile(Long id) {
        if (UserContext.getCurrentUserType() != null && UserContext.getCurrentUserType() == 3) {
            throw new BusinessException(403, "无权操作该档案");
        }
        ChildProfile exist = childMapper.selectById(id);
        if (exist == null) throw new BusinessException(404, "档案不存在");
        if (exist.getStatus() == null || exist.getStatus() != 2) {
            throw new BusinessException(400, "该档案未处于已隐藏状态");
        }
        checkDetailScope(exist);
        ChildProfile update = new ChildProfile();
        update.setId(id);
        update.setStatus(1);
        childMapper.updateById(update);
    }

    @Override
    @Transactional
    public Map<String, Object> claimByPhone(String aesKey) {
        Integer userType = UserContext.getCurrentUserType();
        Long uid = UserContext.getCurrentUserId();
        if (userType == null || userType != 3 || uid == null) {
            throw new BusinessException(403, "仅家长账号可执行档案认领");
        }
        Map<String, Object> result = new HashMap<>();
        result.put("claimedCount", 0);
        result.put("parentName", null);
        String phone = childMapper.selectUserPhone(uid);
        if (!StringUtils.hasText(phone)) {
            return result;
        }
        String mask = MaskUtil.maskPhone(phone);
        if (!StringUtils.hasText(mask)) {
            return result;
        }
        int claimed = 0;
        String parentName = null;
        for (ChildProfile profile : childMapper.selectUnboundByPhoneMask(mask)) {
            // 掩码预筛后再解密精确比对；无密文/占位数据退化为掩码一致即命中
            String plain = decryptForDetail(profile.getPhoneEncrypted(), aesKey);
            boolean hit = StringUtils.hasText(plain) ? phone.equals(plain) : mask.equals(profile.getPhoneMask());
            if (!hit) {
                continue;
            }
            ChildProfile update = new ChildProfile();
            update.setId(profile.getId());
            update.setParentUserId(uid);
            childMapper.updateById(update);
            claimed++;
            if (parentName == null && StringUtils.hasText(profile.getParentName())) {
                parentName = profile.getParentName();
            }
        }
        result.put("claimedCount", claimed);
        result.put("parentName", parentName);
        return result;
    }

    @Override
    @Transactional
    public void updateStatus(Long id, Integer status, Long operatorId) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException(400, "状态值非法（仅允许 0=禁用 / 1=启用）");
        }
        ChildProfile exist = childMapper.selectById(id);
        if (exist == null) throw new BusinessException(404, "档案不存在");
        ChildProfile update = new ChildProfile();
        update.setId(id);
        update.setStatus(status);
        childMapper.updateById(update);
    }

    @Override
    @Transactional
    public Long grantServiceRecord(Long childId, Integer count, BigDecimal paymentAmount,
                                   String paymentMethod, Long doctorId, String doctorName,
                                   String remark, Long operatorId) {
        if (count == null || count <= 0) {
            throw new BusinessException(400, "授予次数必须大于 0");
        }
        if (paymentAmount == null || paymentAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException(400, "请填写缴费金额");
        }
        if (paymentMethod == null || !ALLOWED_PAYMENT_METHODS.contains(paymentMethod)) {
            throw new BusinessException(400, "缴费方式仅允许：自费支付/医保-个人余额/医保-统筹支付/免费体验/其它");
        }
        if (doctorId == null) {
            throw new BusinessException(400, "请选择开单医生");
        }
        ChildProfile child = childMapper.selectById(childId);
        if (child == null) {
            throw new BusinessException(404, "档案不存在");
        }
        ChildServiceRecord record = new ChildServiceRecord();
        record.setChildId(childId);
        record.setStoreId(child.getStoreId());
        record.setChangeType(1);
        record.setChangeCount(count);
        record.setPaymentAmount(paymentAmount);
        record.setPaymentMethod(paymentMethod);
        record.setDoctorId(doctorId);
        record.setDoctorName(doctorName);
        record.setOperatorId(operatorId);
        record.setRemark(remark);
        serviceRecordMapper.insertRecord(record);
        serviceRecordMapper.changeRemaining(childId, count);
        return record.getId();
    }

    @Override
    @Transactional
    public void cancelAuthorization(Long recordId, Long operatorId, String reason) {
        if (operatorId == null) {
            throw new BusinessException(401, "未获取到操作人信息");
        }
        if (UserContext.getCurrentUserType() != null && UserContext.getCurrentUserType() == 3) {
            throw new BusinessException(403, "无权操作该档案");
        }
        String trimmedReason = reason == null ? "" : reason.trim();
        if (trimmedReason.isEmpty()) {
            throw new BusinessException(400, "请填写取消授权原因");
        }
        if (trimmedReason.length() > 100) {
            throw new BusinessException(400, "取消授权原因不能超过 100 字");
        }
        ChildServiceRecord record = serviceRecordMapper.selectById(recordId);
        if (record == null) {
            throw new BusinessException(404, "授权记录不存在");
        }
        if (record.getChangeType() == null || (record.getChangeType() != 1 && record.getChangeType() != 6)) {
            throw new BusinessException(400, "仅预约授权或体验卡兑换记录支持取消授权");
        }
        if (record.getVoided() != null && record.getVoided() == 1) {
            throw new BusinessException(400, "该授权记录已作废，请勿重复操作");
        }
        int grantCount = record.getChangeCount() == null ? 0 : record.getChangeCount();
        if (grantCount <= 0) {
            throw new BusinessException(400, "该授权记录授予次数无效，不能取消授权");
        }
        ChildProfile child = childMapper.selectById(record.getChildId());
        if (child == null) {
            throw new BusinessException(404, "档案不存在");
        }
        checkDetailScope(child);
        int remaining = child.getRemainingCount() == null ? 0 : child.getRemainingCount();
        if (remaining < grantCount) {
            throw new BusinessException(400,
                    "当前剩余次数不足（剩余 " + remaining + " 次，该记录授予 " + grantCount + " 次），不能取消授权");
        }
        String operatorName = childMapper.selectUserDisplayName(operatorId);
        if (!StringUtils.hasText(operatorName)) {
            operatorName = "操作人#" + operatorId;
        }
        String voidNote = LocalDateTime.now().format(VOID_TIME_FORMATTER)
                + " 被 " + operatorName + " 作废；取消原因：" + trimmedReason;
        String voidRemark = buildVoidRemark(record.getRemark(), voidNote);
        if (serviceRecordMapper.voidRecord(recordId, voidRemark, operatorId) == 0) {
            throw new BusinessException(400, "该授权记录已作废，请勿重复操作");
        }
        if (serviceRecordMapper.decreaseRemaining(record.getChildId(), grantCount) == 0) {
            throw new BusinessException(400, "当前剩余次数不足，不能取消授权");
        }
        ChildServiceRecord offset = new ChildServiceRecord();
        offset.setChildId(record.getChildId());
        offset.setStoreId(record.getStoreId() != null ? record.getStoreId() : child.getStoreId());
        offset.setChangeType(7);
        offset.setChangeCount(-grantCount);
        offset.setOperatorId(operatorId);
        offset.setRemark("作废授权记录 #" + recordId + "，取消原因：" + trimmedReason);
        serviceRecordMapper.insertRecord(offset);
    }

    /** 作废备注：保留原备注（超长截断），追加「时间 被 操作人 作废；取消原因：…」，总长不超过 remark 列宽 */
    private String buildVoidRemark(String originalRemark, String voidNote) {
        String note = voidNote.length() > REMARK_MAX_LENGTH ? voidNote.substring(0, REMARK_MAX_LENGTH) : voidNote;
        String original = originalRemark == null ? "" : originalRemark.trim();
        if (original.isEmpty()) {
            return note;
        }
        int maxOriginal = REMARK_MAX_LENGTH - note.length() - 1;
        if (maxOriginal <= 0) {
            return note;
        }
        String kept = original.length() > maxOriginal ? original.substring(0, maxOriginal) : original;
        return kept + "；" + note;
    }

    @Override
    public List<ChildServiceRecord> listServiceRecords(Long childId) {
        LambdaQueryWrapper<ChildServiceRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ChildServiceRecord::getChildId, childId);
        wrapper.orderByDesc(ChildServiceRecord::getCreatedAt)
                .orderByDesc(ChildServiceRecord::getId);
        List<ChildServiceRecord> records = serviceRecordMapper.selectList(wrapper);
        fillReserveInfo(records);
        // 可用次数回溯：最新一条 = 当前剩余次数，更早一条 = 更新一条的可用次数 − 更新一条的变更次数
        ChildProfile child = childMapper.selectById(childId);
        int remaining = child == null || child.getRemainingCount() == null ? 0 : child.getRemainingCount();
        for (ChildServiceRecord record : records) {
            record.setRemainingAfter(remaining);
            remaining -= record.getChangeCount() == null ? 0 : record.getChangeCount();
        }
        return records;
    }

    /** 回填流水关联预约的日期/时段（取消/扣减/爽约等记录展示"哪次预约"用） */
    private void fillReserveInfo(List<ChildServiceRecord> records) {
        List<Long> appointmentIds = records.stream()
                .map(ChildServiceRecord::getAppointmentId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (appointmentIds.isEmpty()) {
            return;
        }
        Map<Long, Map<String, Object>> reserveMap = new HashMap<>();
        for (Map<String, Object> row : serviceRecordMapper.selectReserveInfoByIds(appointmentIds)) {
            reserveMap.put(((Number) row.get("id")).longValue(), row);
        }
        for (ChildServiceRecord record : records) {
            Map<String, Object> row = record.getAppointmentId() == null ? null : reserveMap.get(record.getAppointmentId());
            if (row == null) {
                continue;
            }
            record.setReserveDate((String) row.get("reserveDate"));
            record.setTimeSlotStart((String) row.get("timeSlotStart"));
            record.setTimeSlotEnd((String) row.get("timeSlotEnd"));
        }
    }
    @Override
    public PageResult<ChildServiceRecord> pageAuthorizationRecords(Long storeId, String childName, String phone,
                                                                   Integer changeType, String doctorName,
                                                                   String startDate, String endDate,
                                                                   int page, int size, String aesKey) {
        // 类型范围：默认 1=预约授权 + 6=体验卡兑换（用户口径），传具体值则只看该类型
        List<Integer> changeTypes;
        if (changeType == null) {
            changeTypes = List.of(1, 6);
        } else if (changeType == 1 || changeType == 6) {
            changeTypes = List.of(changeType);
        } else {
            throw new BusinessException(400, "授权类型仅支持 1=预约授权 / 6=体验卡兑换");
        }

        // 姓名/手机号：掩码包含 + 解密明文包含双模式（与儿童档案搜索口径一致），先解析出匹配儿童；无匹配直接空页
        List<Long> matchedChildIds = null;
        String nameKw = StringUtils.hasText(childName) ? childName.trim() : null;
        String phoneKw = StringUtils.hasText(phone) ? phone.trim() : null;
        if (nameKw != null || phoneKw != null) {
            matchedChildIds = childMapper.selectByCondition(storeId, null, null, null, true).stream()
                    .filter(c -> matchesChild(c, nameKw, phoneKw, aesKey))
                    .map(ChildProfile::getId)
                    .toList();
            if (matchedChildIds.isEmpty()) {
                return PageResult.of(List.of(), page, size, 0);
            }
        }

        LambdaQueryWrapper<ChildServiceRecord> wrapper = new LambdaQueryWrapper<>();
        if (storeId != null) {
            wrapper.eq(ChildServiceRecord::getStoreId, storeId);
        }
        wrapper.in(ChildServiceRecord::getChangeType, changeTypes);
        if (matchedChildIds != null) {
            wrapper.in(ChildServiceRecord::getChildId, matchedChildIds);
        }
        if (StringUtils.hasText(doctorName)) {
            wrapper.like(ChildServiceRecord::getDoctorName, doctorName.trim());
        }
        LocalDate start = parseDate(startDate, "开始日期");
        LocalDate end = parseDate(endDate, "结束日期");
        if (start != null) {
            wrapper.ge(ChildServiceRecord::getCreatedAt, start.atStartOfDay());
        }
        if (end != null) {
            wrapper.le(ChildServiceRecord::getCreatedAt, end.atTime(23, 59, 59));
        }
        wrapper.orderByDesc(ChildServiceRecord::getCreatedAt).orderByDesc(ChildServiceRecord::getId);

        IPage<ChildServiceRecord> p = serviceRecordMapper.selectPage(new Page<>(page, size), wrapper);
        fillChildDisplay(p.getRecords(), aesKey);
        return PageResult.of(p.getRecords(), p.getCurrent(), p.getSize(), p.getTotal());
    }

    @Override
    public List<String> listAuthorizationDoctorNames(Long storeId) {
        return serviceRecordMapper.selectDoctorNames(storeId);
    }

    /** 授权记录筛选：姓名/手机号双模式（掩码包含或解密明文包含），两个条件均填写时为「且」 */
    private boolean matchesChild(ChildProfile c, String nameKw, String phoneKw, String aesKey) {
        if (nameKw != null) {
            boolean hit = c.getNameMask() != null && c.getNameMask().contains(nameKw);
            if (!hit) {
                String plain = decryptForDetail(c.getNameEncrypted(), aesKey);
                hit = StringUtils.hasText(plain) && plain.contains(nameKw);
            }
            if (!hit) {
                return false;
            }
        }
        if (phoneKw != null) {
            boolean hit = c.getPhoneMask() != null && c.getPhoneMask().contains(phoneKw);
            if (!hit) {
                String plain = decryptForDetail(c.getPhoneEncrypted(), aesKey);
                hit = StringUtils.hasText(plain) && plain.contains(phoneKw);
            }
            if (!hit) {
                return false;
            }
        }
        return true;
    }

    /** 授权记录行回填儿童姓名（解密明文优先/掩码兜底）、家长姓名、家长手机（掩码） */
    private void fillChildDisplay(List<ChildServiceRecord> records, String aesKey) {
        List<Long> childIds = records.stream()
                .map(ChildServiceRecord::getChildId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (childIds.isEmpty()) {
            return;
        }
        Map<Long, ChildProfile> childMap = childMapper.selectBatchIds(childIds).stream()
                .collect(Collectors.toMap(ChildProfile::getId, Function.identity()));
        for (ChildServiceRecord record : records) {
            ChildProfile child = childMap.get(record.getChildId());
            if (child == null) {
                continue;
            }
            String plainName = decryptForDetail(child.getNameEncrypted(), aesKey);
            record.setChildName(StringUtils.hasText(plainName) ? plainName : child.getNameMask());
            record.setParentName(child.getParentName());
            record.setPhoneMask(child.getPhoneMask());
            record.setChildRemaining(child.getRemainingCount() == null ? 0 : child.getRemainingCount());
        }
    }

    private LocalDate parseDate(String value, String label) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        try {
            return LocalDate.parse(value.trim());
        } catch (DateTimeParseException e) {
            throw new BusinessException(400, label + "格式错误（要求 yyyy-MM-dd）");
        }
    }

    private String generateChildCode() {
        return "CH" + System.currentTimeMillis();
    }
}
