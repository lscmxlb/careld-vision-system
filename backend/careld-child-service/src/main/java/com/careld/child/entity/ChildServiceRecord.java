package com.careld.child.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.careld.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 儿童养护服务次数记录
 * change_type: 1=授予 2=预约扣减 3=取消退还 4=爽约退还 5=爽约不退还 6=体验卡兑换 7=授权作废
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("child_service_record")
public class ChildServiceRecord extends BaseEntity {
    private Long childId;
    private Long storeId;
    private Integer changeType;
    private Integer changeCount;
    private Long appointmentId;
    /** 缴费金额（元），授予时必填 */
    private BigDecimal paymentAmount;
    /** 缴费方式：自费/医保/其他，授予时必填 */
    private String paymentMethod;
    /** 开单医生（medical_staff.id），授予时必填 */
    private Long doctorId;
    /** 开单医生姓名快照（展示用） */
    private String doctorName;
    private Long operatorId;
    private String remark;
    /** 是否已作废 0=否 1=是（授权记录取消授权后置 1） */
    private Integer voided;
    /** 该次变更后的可用次数（非落库字段，列表接口回溯计算） */
    @TableField(exist = false)
    private Integer remainingAfter;
    /** 儿童当前可用次数（非落库字段，授权记录列表回填，供前端判断是否可取消授权） */
    @TableField(exist = false)
    private Integer childRemaining;
    /** 关联预约的日期/时段（非落库字段，列表接口按 appointment_id 回填，供家长端展示预约明细） */
    @TableField(exist = false)
    private String reserveDate;
    @TableField(exist = false)
    private String timeSlotStart;
    @TableField(exist = false)
    private String timeSlotEnd;
    /** 儿童姓名（非落库字段，授权记录列表回填，解密明文优先、掩码兜底） */
    @TableField(exist = false)
    private String childName;
    /** 家长姓名（非落库字段，授权记录列表回填） */
    @TableField(exist = false)
    private String parentName;
    /** 家长手机（非落库字段，授权记录列表回填，脱敏） */
    @TableField(exist = false)
    private String phoneMask;
}
