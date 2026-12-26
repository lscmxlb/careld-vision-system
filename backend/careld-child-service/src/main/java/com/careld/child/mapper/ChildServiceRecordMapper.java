package com.careld.child.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.careld.child.entity.ChildServiceRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;

@Mapper
public interface ChildServiceRecordMapper extends BaseMapper<ChildServiceRecord> {

    /**
     * 剩余次数增减（由调用方保证事务与先后校验）
     */
    @Update("UPDATE child_profile SET remaining_count = remaining_count + #{delta} WHERE id = #{childId}")
    int changeRemaining(@Param("childId") Long childId, @Param("delta") int delta);

    /**
     * 扣减可用次数（剩余不足时不更新，返回 0 由调用方回滚）
     */
    @Update("UPDATE child_profile SET remaining_count = remaining_count - #{count} "
            + "WHERE id = #{childId} AND remaining_count >= #{count}")
    int decreaseRemaining(@Param("childId") Long childId, @Param("count") int count);

    /**
     * 标记授权记录已作废并写入作废备注（仅未作废记录可更新；返回 0 表示已作废/不存在）
     */
    @Update("UPDATE child_service_record SET voided = 1, remark = #{remark}, updated_by = #{operatorId} "
            + "WHERE id = #{id} AND deleted_at IS NULL AND voided = 0")
    int voidRecord(@Param("id") Long id, @Param("remark") String remark, @Param("operatorId") Long operatorId);

    /**
     * 写入次数变更流水
     */
    @Insert("INSERT INTO child_service_record (child_id, store_id, change_type, change_count, appointment_id, payment_amount, payment_method, doctor_id, doctor_name, operator_id, remark, created_at, updated_at) "
            + "VALUES (#{r.childId}, #{r.storeId}, #{r.changeType}, #{r.changeCount}, #{r.appointmentId}, #{r.paymentAmount}, #{r.paymentMethod}, #{r.doctorId}, #{r.doctorName}, #{r.operatorId}, #{r.remark}, NOW(), NOW())")
    int insertRecord(@Param("r") ChildServiceRecord record);

    /**
     * 批量查询流水关联预约的日期/时段（展示用）
     */
    @Select("<script>SELECT id, DATE_FORMAT(reserve_date, '%Y-%m-%d') AS reserveDate, "
            + "DATE_FORMAT(reserve_time_start, '%H:%i') AS timeSlotStart, DATE_FORMAT(reserve_time_end, '%H:%i') AS timeSlotEnd "
            + "FROM reserve_order WHERE deleted_at IS NULL AND id IN "
            + "<foreach item='id' collection='ids' open='(' separator=',' close=')'>#{id}</foreach></script>")
    List<Map<String, Object>> selectReserveInfoByIds(@Param("ids") List<Long> ids);

    /** 授权记录开单医生姓名去重（筛选下拉选项，覆盖历史快照/非在职人员） */
    @Select("<script>SELECT DISTINCT doctor_name FROM child_service_record "
            + "WHERE deleted_at IS NULL AND change_type IN (1, 6) "
            + "AND doctor_name IS NOT NULL AND doctor_name != '' "
            + "<if test='storeId != null'>AND store_id = #{storeId}</if> "
            + "ORDER BY doctor_name</script>")
    List<String> selectDoctorNames(@Param("storeId") Long storeId);
}
