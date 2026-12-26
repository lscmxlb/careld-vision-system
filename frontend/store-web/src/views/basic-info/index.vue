<template>
  <div class="basic-info-page">
    <!-- 基础信息：科室管理 + 预约规则设置，共用保存配置 -->
    <el-card v-loading="deptLoading || configLoading">
      <!-- 第一组：科室管理 -->
      <div class="section">
        <div class="section-title">科室管理</div>
        <el-form ref="deptFormRef" :model="deptForm" :rules="deptRules" label-width="120px" style="max-width: 560px;">
          <el-form-item label="医院名称" prop="storeName">
            <el-input v-model="deptForm.storeName" placeholder="请输入医院名称" />
          </el-form-item>
          <el-form-item label="科室类型" prop="deptType">
            <el-select v-model="deptForm.deptType" placeholder="请选择科室类型">
              <el-option label="儿童保健科" :value="1" />
              <el-option label="妇幼保健科" :value="2" />
              <el-option label="中医科" :value="3" />
              <el-option label="眼科" :value="4" />
              <el-option label="其它科室" :value="5" />
            </el-select>
          </el-form-item>
          <el-form-item label="诊疗项目" prop="deptName">
            <el-input v-model="deptForm.deptName" placeholder="请输入诊疗项目" />
          </el-form-item>
          <el-form-item label="服务电话" prop="servicePhone">
            <el-input v-model="deptForm.servicePhone" placeholder="请输入服务电话" maxlength="32" />
          </el-form-item>
          <el-form-item label="收费标准">
            <el-input-number
              v-model="deptForm.chargeStandard"
              :min="0"
              :precision="2"
              :step="10"
              placeholder="0.00"
              style="width: 160px;"
            />
            <span class="charge-unit">元/次</span>
          </el-form-item>
        </el-form>
      </div>

      <!-- 第二组：预约规则设置 -->
      <div class="section">
        <div class="section-title">预约规则设置</div>

        <el-alert
          type="info"
          :closable="false"
          show-icon
          title="配置家长/医生取消预约的时间窗与爽约、自动完成规则，保存后立即生效。"
          style="margin-bottom: 20px;"
        />

        <el-form ref="configFormRef" :model="configForm" :rules="configRules" label-width="200px" class="rule-form" style="max-width: 1140px;">
          <el-form-item label="家长可取消的提前小时数" prop="parentCancelHours">
            <el-input-number v-model="configForm.parentCancelHours" :min="0" :max="72" />
            <div class="form-tip">预约开始前不足该时长，家长端将无法取消预约</div>
          </el-form-item>
          <el-form-item label="医生可取消的提前小时数" prop="doctorCancelHours">
            <el-input-number v-model="configForm.doctorCancelHours" :min="0" :max="72" />
            <div class="form-tip">预约开始前不足该时长，医院端将无法取消预约</div>
          </el-form-item>
          <el-form-item label="爽约判定缓冲（分钟）" prop="noShowBufferMinutes">
            <el-input-number v-model="configForm.noShowBufferMinutes" :min="0" :max="240" />
            <div class="form-tip">预约开始超过该时长仍未开始养护，可标记爽约</div>
          </el-form-item>
          <el-form-item label="爽约自动标记时长（小时）" prop="autoNoShowHours">
            <el-input-number v-model="configForm.autoNoShowHours" :min="1" :max="72" />
            <div class="form-tip">预约时段结束后超过该时长仍未处理，系统自动标记为爽约（次数是否退还见下方设置）</div>
          </el-form-item>
          <el-form-item label="爽约次数是否返还" prop="noShowRefund">
            <el-radio-group v-model="configForm.noShowRefund">
              <el-radio :value="1">是</el-radio>
              <el-radio :value="0">否</el-radio>
            </el-radio-group>
            <div class="form-tip">是：家长爽约视为自动取消，不扣相应次数；否：爽约按现在的规则自动扣除次数（不退还）</div>
          </el-form-item>
          <el-form-item label="养护自动完成时长（小时）" prop="autoCompleteHours">
            <el-input-number v-model="configForm.autoCompleteHours" :min="0.5" :max="8" :step="0.5" />
            <div class="form-tip">开始养护超过该时长后，系统自动完成并按养护后视力为空处理</div>
          </el-form-item>
          <el-form-item label="预约记录默认显示选择" prop="defaultShowStatuses">
            <el-checkbox-group v-model="configForm.defaultShowStatuses">
              <el-checkbox value="1">已预约</el-checkbox>
              <el-checkbox value="2">养护中</el-checkbox>
              <el-checkbox value="3">已完成</el-checkbox>
              <el-checkbox value="4">已取消</el-checkbox>
              <el-checkbox value="5">已爽约</el-checkbox>
            </el-checkbox-group>
            <div class="form-tip">医院端「预约记录」页进入时，默认只显示勾选状态的记录（至少勾选一项）</div>
          </el-form-item>
        </el-form>
      </div>

      <!-- 第三组：儿童档案 -->
      <div class="section">
        <div class="section-title">儿童档案</div>

        <el-form ref="archiveFormRef" :model="configForm" :rules="configRules" label-width="200px" style="max-width: 640px;">
          <el-form-item label="儿童档案" prop="childAuditMode">
            <el-radio-group v-model="configForm.childAuditMode">
              <el-radio :value="0">需要审核</el-radio>
              <el-radio :value="1">自动审核</el-radio>
            </el-radio-group>
            <div class="form-tip">需要审核：家长建档提交后，需医院审核通过才能正常使用；自动审核：家长提交后系统自动审核通过，无需医院操作</div>
          </el-form-item>
          <el-form-item label="体验服务" prop="trialGiftEnabled">
            <el-radio-group v-model="configForm.trialGiftEnabled">
              <el-radio :value="0">不赠送体验服务</el-radio>
              <el-radio :value="1">赠送</el-radio>
            </el-radio-group>
            <template v-if="configForm.trialGiftEnabled === 1">
              <el-input-number
                v-model="configForm.trialGiftCount"
                :min="1"
                :max="99"
                :step="1"
                :precision="0"
                controls-position="right"
                class="trial-gift-count"
              />
              <span class="trial-gift-unit">次体验服务</span>
            </template>
            <div class="form-tip">选择赠送后，医生或家长新增儿童档案时自动赠送对应次数的预约授权，家长可直接使用该次数预约服务；保存后立即生效</div>
          </el-form-item>
        </el-form>
      </div>

      <div class="footer-actions">
        <el-button type="primary" :loading="submitLoading" @click="handleSubmit">保存配置</el-button>
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
defineOptions({ name: 'StoreBasicInfo' })
import { ref, reactive, computed, onMounted } from 'vue'
import { onBeforeRouteLeave } from 'vue-router'
import { ElMessage, ElMessageBox, type FormInstance } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { departmentApi, appointmentConfigApi, storeApi } from '@/api'

const userStore = useUserStore()

// ---------- 科室管理 ----------
const deptFormRef = ref<FormInstance>()
const deptLoading = ref(false)

const deptForm = reactive({
  id: null as number | null,
  storeName: '',
  /** 科室编码不对外展示：编辑时随记录带回，新建时由后端随机生成 */
  deptCode: '',
  deptName: '',
  deptType: 1,
  servicePhone: '',
  chargeStandard: undefined as number | undefined,
  sortOrder: 0
})

const deptRules = {
  storeName: [{ required: true, message: '请输入医院名称', trigger: 'blur' }],
  deptName: [{ required: true, message: '请输入诊疗项目', trigger: 'blur' }],
  deptType: [{ required: true, message: '请选择科室类型', trigger: 'change' }]
}

/** 医院名称加载时的快照，用于判断是否需要调用门店名称更新接口 */
const loadedStoreName = ref('')

const loadStoreName = async () => {
  try {
    const store = await storeApi.getCurrentStore()
    deptForm.storeName = store?.storeName || ''
    loadedStoreName.value = deptForm.storeName
  } catch {
    // 错误已在拦截器处理
  }
}

const loadDepartment = async () => {
  if (!userStore.storeId) return
  deptLoading.value = true
  try {
    const list = await departmentApi.getDepartmentList(userStore.storeId)
    const current = list[0]
    if (!current) return
    Object.assign(deptForm, {
      id: current.id,
      deptCode: current.deptCode,
      deptName: current.deptName,
      deptType: current.deptType,
      servicePhone: current.servicePhone || '',
      chargeStandard: current.chargeStandard ?? undefined,
      sortOrder: current.sortOrder
    })
  } catch {
    // 错误已在拦截器处理
  } finally {
    deptLoading.value = false
  }
}

/** 科室信息是否已填写（门店无科室记录时据此决定是否新建，避免信息静默丢失） */
const hasDeptInput = computed(
  () => !!(deptForm.deptName || deptForm.servicePhone || deptForm.chargeStandard != null)
)

/** 医院名称是否被修改 */
const isStoreNameDirty = computed(() => deptForm.storeName.trim() !== loadedStoreName.value)

// ---------- 预约规则 ----------
const configFormRef = ref<FormInstance>()
const configLoading = ref(false)

const configForm = reactive({
  parentCancelHours: 2,
  doctorCancelHours: 1,
  noShowBufferMinutes: 15,
  autoNoShowHours: 12,
  autoCompleteHours: 1.5,
  defaultShowStatuses: ['1', '2', '3', '4', '5'] as string[],
  childAuditMode: 0,
  noShowRefund: 0,
  trialGiftEnabled: 0,
  trialGiftCount: 1
})

const configRules = {
  parentCancelHours: [{ required: true, message: '请输入提前小时数', trigger: 'change' }],
  doctorCancelHours: [{ required: true, message: '请输入提前小时数', trigger: 'change' }],
  noShowBufferMinutes: [{ required: true, message: '请输入缓冲分钟数', trigger: 'change' }],
  autoNoShowHours: [{ required: true, message: '请输入自动标记时长', trigger: 'change' }],
  autoCompleteHours: [{ required: true, message: '请输入自动完成时长', trigger: 'change' }],
  defaultShowStatuses: [
    {
      validator: (_rule: unknown, value: string[], callback: (error?: Error) => void) => {
        if (!value || value.length === 0) {
          callback(new Error('至少勾选一项'))
        } else {
          callback()
        }
      },
      trigger: 'change'
    }
  ],
  childAuditMode: [{ required: true, message: '请选择审核方式', trigger: 'change' }],
  noShowRefund: [{ required: true, message: '请选择爽约次数是否返还', trigger: 'change' }],
  trialGiftEnabled: [{ required: true, message: '请选择是否赠送体验服务', trigger: 'change' }]
}

// ---------- 儿童档案 ----------
const archiveFormRef = ref<FormInstance>()

const loadConfig = async () => {
  configLoading.value = true
  try {
    const config = await appointmentConfigApi.getConfig()
    Object.assign(configForm, {
      parentCancelHours: config.parentCancelHours,
      doctorCancelHours: config.doctorCancelHours,
      noShowBufferMinutes: config.noShowBufferMinutes,
      autoNoShowHours: config.autoNoShowHours ?? 12,
      autoCompleteHours: Number(config.autoCompleteHours),
      defaultShowStatuses: (config.defaultShowStatuses || '1,2,3,4,5').split(',').filter(Boolean),
      childAuditMode: config.childAuditMode ?? 0,
      noShowRefund: config.noShowRefund ?? 0,
      trialGiftEnabled: config.trialGiftEnabled ?? 0,
      trialGiftCount: config.trialGiftCount ?? 1
    })
  } catch {
    // 错误已在拦截器处理
  } finally {
    configLoading.value = false
  }
}

// ---------- 统一保存与未保存提醒 ----------
const submitLoading = ref(false)
const baseline = ref('')

/** 两组表单的可比较快照（勾选组排序归一，避免点击顺序造成误判） */
const takeSnapshot = () =>
  JSON.stringify({
    storeName: deptForm.storeName,
    deptCode: deptForm.deptCode,
    deptName: deptForm.deptName,
    deptType: deptForm.deptType,
    servicePhone: deptForm.servicePhone,
    chargeStandard: deptForm.chargeStandard ?? null,
    parentCancelHours: configForm.parentCancelHours,
    doctorCancelHours: configForm.doctorCancelHours,
    noShowBufferMinutes: configForm.noShowBufferMinutes,
    autoNoShowHours: configForm.autoNoShowHours,
    autoCompleteHours: configForm.autoCompleteHours,
    defaultShowStatuses: [...configForm.defaultShowStatuses].sort().join(','),
    childAuditMode: configForm.childAuditMode,
    noShowRefund: configForm.noShowRefund,
    trialGiftEnabled: configForm.trialGiftEnabled,
    trialGiftCount: configForm.trialGiftCount
  })

const isDirty = computed(() => baseline.value !== '' && takeSnapshot() !== baseline.value)

const handleSubmit = async () => {
  if (!deptFormRef.value || !configFormRef.value || !archiveFormRef.value) return
  // 无科室记录且未填写科室信息时不校验科室组，配置仍可保存；医院名称有修改时需校验（名称必填）
  const validations: Promise<unknown>[] = [configFormRef.value.validate(), archiveFormRef.value.validate()]
  if (deptForm.id || hasDeptInput.value || isStoreNameDirty.value) {
    validations.push(deptFormRef.value.validate())
  }
  try {
    await Promise.all(validations)
  } catch {
    return
  }
  submitLoading.value = true
  try {
    const storeName = deptForm.storeName.trim()
    // 1. 医院名称有修改时更新门店记录
    if (isStoreNameDirty.value) {
      await storeApi.updateCurrentStoreName(storeName)
      loadedStoreName.value = storeName
      // 同步导航栏展示，避免刷新前仍显示旧名称
      if (userStore.userInfo) {
        userStore.userInfo.storeName = storeName
      }
    }
    // 2. 科室信息（编码由后端随机生成；chargeStandard/servicePhone 显式传 null：允许清空）
    const deptPayload = {
      storeId: userStore.storeId,
      deptCode: deptForm.deptCode,
      deptName: deptForm.deptName,
      deptType: deptForm.deptType,
      servicePhone: deptForm.servicePhone.trim() || null,
      chargeStandard: deptForm.chargeStandard ?? null,
      sortOrder: deptForm.sortOrder
    }
    if (deptForm.id) {
      await departmentApi.updateDepartment(deptForm.id, deptPayload)
    } else if (hasDeptInput.value) {
      // 门店尚无科室记录：首次保存时创建，否则科室信息不会落库
      deptForm.id = await departmentApi.createDepartment(deptPayload)
    }
    await appointmentConfigApi.saveConfig({
      ...configForm,
      defaultShowStatuses: configForm.defaultShowStatuses.join(',')
    })
    ElMessage.success('保存成功')
    baseline.value = takeSnapshot()
  } catch {
    // 错误已在拦截器处理
  } finally {
    submitLoading.value = false
  }
}

onBeforeRouteLeave(async () => {
  if (!isDirty.value) return true
  try {
    await ElMessageBox.confirm('有未保存的修改，确认放弃吗？', '提示', {
      confirmButtonText: '放弃修改',
      cancelButtonText: '继续编辑',
      type: 'warning'
    })
    return true
  } catch {
    return false
  }
})

onMounted(async () => {
  await Promise.all([loadStoreName(), loadDepartment(), loadConfig()])
  baseline.value = takeSnapshot()
})
</script>

<style scoped lang="scss">
.basic-info-page {
  .section + .section {
    margin-top: 28px;
  }

  .section-title {
    padding-left: 8px;
    border-left: 3px solid var(--el-color-primary);
    font-size: 15px;
    font-weight: 600;
    line-height: 1.2;
    color: #303133;
    margin-bottom: 16px;
  }

  .footer-actions {
    margin-top: 4px;
  }

  .form-tip {
    color: #999;
    font-size: 12px;
    line-height: 1.5;
    margin-top: 4px;
  }

  .rule-form .form-tip {
    margin-top: 0;
    margin-left: 12px;
  }

  .charge-unit {
    margin-left: 8px;
    color: #606266;
    font-size: 14px;
  }

  .trial-gift-count {
    width: 120px;
    margin-left: 12px;
  }

  .trial-gift-unit {
    margin-left: 8px;
    color: #606266;
    font-size: 14px;
  }
}
</style>
