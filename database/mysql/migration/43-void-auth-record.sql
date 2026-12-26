-- 授权记录「取消授权」：作废标记（作废后原记录备注注明作废时间/操作人/原因，并写入 change_type=7 冲销流水）
ALTER TABLE child_service_record
    ADD COLUMN voided TINYINT NOT NULL DEFAULT 0 COMMENT '是否已作废 0=否 1=是' AFTER remark;
