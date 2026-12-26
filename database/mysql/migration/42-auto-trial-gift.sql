-- 基础信息-儿童档案新增「体验服务」建档赠送配置：
-- trial_gift_enabled 0=不赠送（默认） 1=赠送；trial_gift_count 赠送次数（默认 1）
-- child-service 在新建儿童档案时实时读取该配置，保存后对后续建档立即生效
ALTER TABLE appointment_config
    ADD COLUMN trial_gift_enabled TINYINT NOT NULL DEFAULT 0 COMMENT '建档赠送体验服务 0=不赠送 1=赠送',
    ADD COLUMN trial_gift_count INT NOT NULL DEFAULT 1 COMMENT '建档赠送体验服务次数（默认1）';
