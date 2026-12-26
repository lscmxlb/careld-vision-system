package com.careld.child.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.careld.child.entity.ChildProfile;
import com.careld.child.entity.ParentUser;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import java.util.List;
import java.util.Map;
@Mapper
public interface ChildMapper extends BaseMapper<ChildProfile> {
    @Select("<script>SELECT * FROM child_profile WHERE deleted_at IS NULL " +
            "<if test='storeId != null'>AND store_id = #{storeId} </if>" +
            "<if test='auditStatus != null'>AND audit_status = #{auditStatus} </if>" +
            "<if test='parentUserId != null'>AND parent_user_id = #{parentUserId} </if>" +
            "<if test='keyword != null'>AND (name_mask LIKE CONCAT('%',#{keyword},'%') OR phone_mask LIKE CONCAT('%',#{keyword},'%')) </if>" +
            "<if test='includeDisabled == null || includeDisabled == false'>AND status = 1 </if>" +
            "ORDER BY created_at DESC</script>")
    List<ChildProfile> selectByCondition(@Param("storeId") Long storeId,
                                          @Param("auditStatus") Integer auditStatus,
                                          @Param("parentUserId") Long parentUserId,
                                          @Param("keyword") String keyword,
                                          @Param("includeDisabled") Boolean includeDisabled);
    @Select("SELECT * FROM child_profile WHERE store_id = #{storeId} AND deleted_at IS NULL AND status = 1")
    List<ChildProfile> selectByStoreId(Long storeId);

    /** 门店「儿童档案」审核方式（appointment_config.child_audit_mode）：无配置返回 null，按需要审核处理 */
    @Select("SELECT child_audit_mode FROM appointment_config WHERE store_id = #{storeId} LIMIT 1")
    Integer selectChildAuditMode(@Param("storeId") Long storeId);

    /** 门店「儿童档案-体验服务」建档赠送开关（appointment_config.trial_gift_enabled）：无配置返回 null，按不赠送处理 */
    @Select("SELECT trial_gift_enabled FROM appointment_config WHERE store_id = #{storeId} LIMIT 1")
    Integer selectTrialGiftEnabled(@Param("storeId") Long storeId);

    /** 门店「儿童档案-体验服务」赠送次数（appointment_config.trial_gift_count）：无配置返回 null，按 1 次处理 */
    @Select("SELECT trial_gift_count FROM appointment_config WHERE store_id = #{storeId} LIMIT 1")
    Integer selectTrialGiftCount(@Param("storeId") Long storeId);

    @Select("<script>SELECT COUNT(*) FROM child_profile WHERE deleted_at IS NULL " +
            "<if test='storeId != null'>AND store_id = #{storeId} </if>" +
            "<if test='parentUserId != null'>AND parent_user_id = #{parentUserId} </if>" +
            "AND audit_status = 0 AND status = 1</script>")
    long countPending(@Param("storeId") Long storeId, @Param("parentUserId") Long parentUserId);

    /**
     * 聚合查询：JOIN store_info 取门店名、计算年龄、JOIN vision_test_record 取最近视力
     */
    String ENRICHED_COLUMNS =
            "c.id, c.child_code, c.store_id, c.name_encrypted, c.name_mask, c.phone_encrypted, c.phone_mask, " +
            "c.birth_date, c.gender, c.parent_name, c.relation, " +
            "c.home_address, c.school, c.delivery_type, c.bedtime, c.wake_time, " +
            "c.eye_condition, c.naked_vision_both, c.naked_vision_left, c.naked_vision_right, " +
            "c.medical_history, c.allergy_info, c.family_history, " +
            "c.audit_status, c.audit_remark, c.audited_by, c.audited_at, c.parent_user_id, " +
            "c.doctor_id, c.doctor_name, c.source_type, c.source_user_id, c.status, c.remaining_count, " +
            "c.created_by, c.updated_by, c.created_at, c.updated_at, c.deleted_at, " +
            "s.store_name AS store_name, s.store_type AS store_type, " +
            // 门店服务电话：取基础信息页维护的那条科室（该页取科室列表第一条：ORDER BY sort_order, id）
            "(SELECT d.service_phone FROM store_department d " +
            " WHERE d.store_id = c.store_id AND d.deleted_at IS NULL " +
            " ORDER BY d.sort_order ASC, d.id ASC LIMIT 1) AS store_service_phone, " +
            "TIMESTAMPDIFF(YEAR, c.birth_date, CURDATE()) AS age, " +
            // 养护次数（含养护中：status 1=养护中 2=已完成）
            "(SELECT COUNT(*) FROM care_record cr WHERE cr.child_id = c.id AND cr.status IN (1, 2) AND cr.deleted_at IS NULL) AS care_count, " +
            "vl.vision_level AS last_left_eye, " +
            "vr.vision_level AS last_right_eye, " +
            "COALESCE(vl.created_at, vr.created_at) AS last_test_time ";

    String ENRICHED_JOINS =
            "LEFT JOIN store_info s ON s.id = c.store_id AND s.deleted_at IS NULL " +
            // 最近视力检测：按 id 倒序取第一条，避免同一时间多条记录导致 JOIN 出重复行
            "LEFT JOIN vision_test_record vl ON vl.eye_type = 1 AND vl.id = " +
            "  (SELECT id FROM vision_test_record WHERE child_id = c.id AND eye_type = 1 ORDER BY created_at DESC, id DESC LIMIT 1) " +
            "LEFT JOIN vision_test_record vr ON vr.eye_type = 2 AND vr.id = " +
            "  (SELECT id FROM vision_test_record WHERE child_id = c.id AND eye_type = 2 ORDER BY created_at DESC, id DESC LIMIT 1) ";

    @Select("<script>SELECT " + ENRICHED_COLUMNS +
            "FROM child_profile c " + ENRICHED_JOINS +
            "WHERE c.deleted_at IS NULL " +
            "<if test='storeId != null'>AND c.store_id = #{storeId} </if>" +
            "<if test='auditStatus != null'>AND c.audit_status = #{auditStatus} </if>" +
            "<if test='parentUserId != null'>AND c.parent_user_id = #{parentUserId} </if>" +
            "<if test='keyword != null'>AND (c.name_mask LIKE CONCAT('%',#{keyword},'%') OR c.phone_mask LIKE CONCAT('%',#{keyword},'%')) </if>" +
            "<if test='statuses != null and statuses.size() > 0'>AND c.status IN " +
            "<foreach collection='statuses' item='st' open='(' separator=',' close=')'>#{st}</foreach> </if>" +
            "<if test='status != null'>AND c.status = #{status} </if>" +
            "<if test='(statuses == null or statuses.size() == 0) and status == null and (includeDisabled == null or includeDisabled == false)'>AND c.status = 1 </if>" +
            "ORDER BY c.created_at DESC</script>")
    List<ChildProfile> selectEnrichedList(@Param("storeId") Long storeId,
                                          @Param("auditStatus") Integer auditStatus,
                                          @Param("parentUserId") Long parentUserId,
                                          @Param("keyword") String keyword,
                                          @Param("includeDisabled") Boolean includeDisabled,
                                          @Param("status") Integer status,
                                          @Param("statuses") List<Integer> statuses);

    /** 当前登录用户的手机号（认领匹配用，与档案同库） */
    @Select("SELECT phone FROM sys_user WHERE id = #{userId} AND deleted_at IS NULL")
    String selectUserPhone(@Param("userId") Long userId);

    /** 操作人显示名（优先真实姓名，其次用户名；取消授权作废备注用） */
    @Select("SELECT COALESCE(NULLIF(real_name, ''), username) FROM sys_user WHERE id = #{userId} AND deleted_at IS NULL")
    String selectUserDisplayName(@Param("userId") Long userId);

    /** 按手机号查账号（建档同步家长账号用：仅家长类型可复用，其余占用返回后由服务层忽略） */
    @Select("SELECT id, user_type, store_id FROM sys_user WHERE phone = #{phone} AND deleted_at IS NULL LIMIT 1")
    ParentUser selectUserByPhone(@Param("phone") String phone);

    /** 新建家长账号（username/phone 均为手机号，与 auth-service 短信自动注册口径一致） */
    @Insert("INSERT INTO sys_user (username, password, real_name, phone, user_type, store_id, center_id, agent_id, status) " +
            "VALUES (#{username}, #{password}, #{realName}, #{phone}, #{userType}, #{storeId}, #{centerId}, #{agentId}, 1)")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertParentUser(ParentUser user);

    /** 门店→代理商→运营中心 组织链（建档同步家长账号组织信息用） */
    @Select("SELECT s.agent_id AS agentId, a.center_id AS centerId FROM store_info s " +
            "LEFT JOIN agent a ON a.id = s.agent_id AND a.deleted_at IS NULL " +
            "WHERE s.id = #{storeId} AND s.deleted_at IS NULL")
    Map<String, Object> selectStoreOrg(@Param("storeId") Long storeId);

    /** 建档时按所选医院回写家长账号组织信息（每次覆盖，口径：以最近一次建档所选医院为准） */
    @Update("UPDATE sys_user SET store_id = #{storeId}, center_id = #{centerId}, agent_id = #{agentId} " +
            "WHERE id = #{id} AND deleted_at IS NULL")
    int updateParentOrg(@Param("id") Long id, @Param("storeId") Long storeId,
                        @Param("centerId") Long centerId, @Param("agentId") Long agentId);

    /** 监护人脱敏手机号一致且尚未绑定家长、未隐藏的档案（认领候选，再由服务层解密精确比对） */
    @Select("SELECT " + ENRICHED_COLUMNS +
            "FROM child_profile c " + ENRICHED_JOINS +
            "WHERE c.deleted_at IS NULL AND c.parent_user_id IS NULL AND c.status <> 2 " +
            "AND c.phone_mask = #{phoneMask} " +
            "ORDER BY c.created_at DESC")
    List<ChildProfile> selectUnboundByPhoneMask(@Param("phoneMask") String phoneMask);

    /** 该儿童是否有未完成的预约（已预约=1 / 养护中=2），用于删除档案前置校验 */
    @Select("SELECT COUNT(*) FROM reserve_order WHERE child_id = #{childId} AND status IN (1, 2) AND deleted_at IS NULL")
    long countUnfinishedReserves(@Param("childId") Long childId);

    @Select("SELECT " + ENRICHED_COLUMNS +
            "FROM child_profile c " + ENRICHED_JOINS +
            "WHERE c.id = #{id} AND c.deleted_at IS NULL")
    ChildProfile selectEnrichedById(@Param("id") Long id);
}
