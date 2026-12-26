package com.careld.schedule.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.careld.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 预约规则配置（每医院单行，默认值见建表语句）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("appointment_config")
public class AppointmentConfig extends BaseEntity {
    private Long storeId;
    /** 家长可取消的提前小时数 */
    private Integer parentCancelHours;
    /** 医生可取消的提前小时数 */
    private Integer doctorCancelHours;
    /** 预约开始后超过该分钟数未开始视为可标记爽约 */
    private Integer noShowBufferMinutes;
    /** 开始养护后自动完成小时数 */
    private BigDecimal autoCompleteHours;
    /** 预约时段结束后超过该小时数仍未处理，自动标记爽约 */
    private Integer autoNoShowHours;
    /** 预约记录默认显示的状态，逗号分隔（1已预约2养护中3已完成4已取消5已爽约） */
    private String defaultShowStatuses;
    /** 儿童档案审核方式 0=需要审核（默认） 1=自动审核 */
    private Integer childAuditMode;
    /** 爽约次数是否返还 0=否（默认，按现规则扣除） 1=是（视为自动取消，不扣次数） */
    private Integer noShowRefund;
    /** 建档赠送体验服务 0=不赠送（默认） 1=赠送 */
    private Integer trialGiftEnabled;
    /** 建档赠送体验服务次数（默认1） */
    private Integer trialGiftCount;
}
