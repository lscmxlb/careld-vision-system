<template>
  <div class="store-list-page">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>医院管理</span>
          <el-button type="primary" @click="handleAdd" v-permission="'store:list:create'">
            <el-icon><Plus /></el-icon>新增医院
          </el-button>
        </div>
      </template>

      <!-- 搜索栏 -->
      <el-form :model="queryForm" inline class="search-form">
        <el-form-item label="运营中心" v-if="isHqUser">
          <el-select v-model="queryForm.centerId" placeholder="选择运营中心" clearable @change="onCenterChange">
            <el-option v-for="item in centerOptions" :key="item.id" :label="item.centerName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="代理商" v-if="isHqUser">
          <el-select v-model="queryForm.agentId" placeholder="选择代理商" clearable @change="handleSearch">
            <el-option v-for="item in agentOptions" :key="item.id" :label="item.agentName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="queryForm.status" placeholder="选择状态">
            <el-option label="启用" :value="1" />
            <el-option label="禁用" :value="0" />
            <el-option label="全部" :value="undefined" />
          </el-select>
        </el-form-item>
        <el-form-item label="机构性质">
          <el-select v-model="queryForm.institutionType" placeholder="全部" clearable @change="handleSearch">
            <el-option label="公立医疗机构" :value="1" />
            <el-option label="民营医疗机构" :value="2" />
            <el-option label="其他" :value="3" />
          </el-select>
        </el-form-item>
        <el-form-item label="医院类型">
          <el-select v-model="queryForm.storeType" placeholder="全部" clearable @change="handleSearch">
            <el-option label="社区卫生服务中心" :value="1" />
            <el-option label="乡镇卫生院" :value="2" />
            <el-option label="妇幼保健院" :value="3" />
            <el-option label="医院/专科医院/中医院" :value="4" />
            <el-option label="其它医疗机构" :value="5" />
          </el-select>
        </el-form-item>
        <el-form-item label="关键词">
          <el-input v-model="queryForm.keyword" placeholder="医院名称/编码" clearable @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch"><el-icon><Search /></el-icon>搜索</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>

      <!-- 数据表格 -->
      <el-table :data="tableData" v-loading="loading" stripe>
        <el-table-column prop="storeCode" label="医院编码" width="100" />
        <el-table-column prop="storeName" label="医院名称" min-width="240" />
        <el-table-column label="省/市/区" width="250">
          <template #default="{ row }">{{ [row.provinceName, row.cityName, row.districtName].filter(Boolean).join(' / ') || '-' }}</template>
        </el-table-column>
        <el-table-column label="机构性质" width="120">
          <template #default="{ row }">
            <el-tag :type="institutionTypeTag(row.institutionType)">{{ institutionTypeLabel(row.institutionType) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="医院类型" width="170">
          <template #default="{ row }">{{ storeTypeLabel(row.storeType) }}</template>
        </el-table-column>
        <el-table-column label="运营中心" width="140">
          <template #default="{ row }">
            <span v-if="row.centerName">{{ row.centerName }}</span>
            <el-tag v-else type="danger" size="small">未设置</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="代理商" width="140">
          <template #default="{ row }">
            <span v-if="row.agentName">{{ row.agentName }}</span>
            <el-tag v-else type="danger" size="small">未设置</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="业务负责人" width="100">
          <template #default="{ row }">{{ getAgentContactName(row.agentId) }}</template>
        </el-table-column>
        <el-table-column label="可用余额" width="110" align="right">
          <template #default="{ row }">
            <span :class="{ 'balance-low': Number(row.balance ?? 0) < 1 }">￥{{ formatBalance(row.balance) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="joinDate" label="加盟时间" width="110" />
        <el-table-column prop="bedCount" label="床位数" width="70" />
        <el-table-column prop="deviceCount" label="设备数" width="70" />
        <el-table-column prop="staffCount" label="员工数" width="70" />
        <el-table-column prop="status" label="状态" width="70">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'">{{ row.status === 1 ? '启用' : '禁用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="300" fixed="right">
          <template #default="{ row }">
            <div class="action-buttons">
              <el-button type="primary" size="small" @click="handleEdit(row)" v-permission="'store:list:update'">编辑</el-button>
              <el-button type="success" size="small" @click="openTrialGrant(row)" v-permission="'settings:view'">短信试用</el-button>
              <el-button type="warning" size="small" @click="handleViewStatistics(row)">数据统计</el-button>
              <el-button :type="row.status === 1 ? 'danger' : 'success'" size="small" @click="handleToggleStatus(row)" v-permission="'store:list:update'">
                {{ row.status === 1 ? '禁用' : '启用' }}
              </el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <div class="pagination-wrapper">
        <el-pagination v-model:current-page="pagination.page" v-model:page-size="pagination.size"
          :page-sizes="[10, 20, 50, 100]" :total="pagination.total"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="handleSizeChange" @current-change="handleCurrentChange" />
      </div>
    </el-card>

    <!-- 新增/编辑弹窗 -->
    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="650px" destroy-on-close>
      <el-form ref="formRef" :model="formData" :rules="formRules" label-width="120px">
        <el-form-item label="机构性质" prop="institutionType">
          <el-radio-group v-model="formData.institutionType">
            <el-radio :label="1">公立医疗机构</el-radio>
            <el-radio :label="2">民营医疗机构</el-radio>
            <el-radio :label="3">其他</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="医院编码" prop="storeCode">
          <el-input v-model="formData.storeCode" placeholder="请输入医院编码" />
        </el-form-item>
        <el-form-item label="所属运营中心" prop="centerId">
          <el-select v-model="formData.centerId" placeholder="选择运营中心" @change="onFormCenterChange">
            <el-option v-for="item in centerOptions" :key="item.id" :label="item.centerName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="所属代理商" prop="agentId">
          <el-select v-model="formData.agentId" placeholder="选择代理商" filterable>
            <el-option v-for="item in formAgentOptions" :key="item.id" :label="item.agentName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="医院类型" prop="storeType">
          <el-select v-model="formData.storeType" placeholder="请选择医院类型">
            <el-option label="社区卫生服务中心" :value="1" />
            <el-option label="乡镇卫生院" :value="2" />
            <el-option label="妇幼保健院" :value="3" />
            <el-option label="医院/专科医院/中医院" :value="4" />
            <el-option label="其它医疗机构" :value="5" />
          </el-select>
        </el-form-item>
        <el-form-item label="医院名称" prop="storeName">
          <el-input v-model="formData.storeName" placeholder="请输入医院名称" />
        </el-form-item>
        <el-form-item label="所在地区" prop="regionCodes">
          <el-cascader
            v-model="formData.regionCodes"
            :options="regionData"
            placeholder="选择省/市/区"
            clearable
            style="width: 100%"
            @change="onRegionChange"
          />
        </el-form-item>
        <el-form-item label="详细地址" prop="address">
          <el-input v-model="formData.address" placeholder="请输入详细地址" />
        </el-form-item>
        <!-- 以下三项为科室数据（与医院端基础信息同源），仅编辑已有科室的医院时可维护 -->
        <el-form-item v-if="isEdit" label="服务电话">
          <el-input
            v-model="deptDialogForm.servicePhone"
            :placeholder="deptDialogForm.id ? '请输入服务电话' : '该医院暂未创建科室，请先在医院端基础信息中维护'"
            :disabled="!deptDialogForm.id"
            maxlength="32"
          />
        </el-form-item>
        <el-form-item label="加盟时间" prop="joinDate">
          <el-date-picker v-model="formData.joinDate" type="date" value-format="YYYY-MM-DD" placeholder="选择加盟时间" />
        </el-form-item>
        <el-form-item v-if="isEdit" label="科室类型">
          <el-select
            v-model="deptDialogForm.deptType"
            :placeholder="deptDialogForm.id ? '请选择科室类型' : '该医院暂未创建科室'"
            :disabled="!deptDialogForm.id"
          >
            <el-option label="儿童保健科" :value="1" />
            <el-option label="妇幼保健科" :value="2" />
            <el-option label="中医科" :value="3" />
            <el-option label="眼科" :value="4" />
            <el-option label="其它科室" :value="5" />
          </el-select>
        </el-form-item>
        <el-form-item label="床位数量" prop="bedCount">
          <el-input-number v-model="formData.bedCount" :min="0" placeholder="请输入床位数量" />
        </el-form-item>
        <el-form-item v-if="isEdit" label="收费标准">
          <el-input-number
            v-model="deptDialogForm.chargeStandard"
            :min="0"
            :precision="2"
            :step="10"
            :disabled="!deptDialogForm.id"
            placeholder="0.00"
            style="width: 160px;"
          />
          <span class="charge-unit">元/次</span>
        </el-form-item>
        <el-form-item label="联系人" prop="contactName">
          <el-input v-model="formData.contactName" placeholder="请输入联系人姓名" />
        </el-form-item>
        <el-form-item label="联系电话" prop="contactPhone">
          <el-input v-model="formData.contactPhone" placeholder="请输入联系电话" />
        </el-form-item>
        <!-- 新建模式：一体化创建店长登录账号 -->
        <template v-if="!isEdit">
          <el-divider content-position="left">店长登录账号（医院端）</el-divider>
          <el-form-item>
            <el-checkbox v-model="formData.createManagerAccount">同时创建店长登录账号，用于登录医院端</el-checkbox>
          </el-form-item>
          <template v-if="formData.createManagerAccount">
            <el-form-item label="登录账号" prop="managerUsername">
              <el-input v-model="formData.managerUsername" placeholder="请输入登录账号（用户名）" />
            </el-form-item>
            <el-form-item label="真实姓名" prop="managerRealName">
              <el-input v-model="formData.managerRealName" placeholder="请输入店长真实姓名" />
            </el-form-item>
            <el-form-item label="手机号" prop="managerPhone">
              <el-input v-model="formData.managerPhone" placeholder="选填，手机号也可用于登录" />
            </el-form-item>
            <el-form-item label="初始密码" prop="managerPassword">
              <el-input v-model="formData.managerPassword" type="password" show-password placeholder="请输入初始密码（至少6位）" />
            </el-form-item>
          </template>
        </template>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitLoading" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>

    <!-- 短信试用赠送弹窗 -->
    <el-dialog v-model="trialDialogVisible" width="480px" destroy-on-close>
      <template #header="{ titleId, titleClass }">
        <span :id="titleId" :class="titleClass"><StoreLogo :store-type="trialStoreType" />{{ trialStoreName }} - 短信试用</span>
      </template>
      <el-form label-width="130px">
        <el-form-item label="医院名称">
          <StoreLogo :store-type="trialStoreType" />
          <span>{{ trialStoreName }}</span>
        </el-form-item>
        <el-form-item label="当前可用余额">
          <span :class="{ 'balance-low': trialBalance < 1 }">￥{{ trialBalance.toFixed(2) }}</span>
        </el-form-item>
        <el-form-item label="赠送金额（元）">
          <el-input v-model="trialAmount" placeholder="请输入赠送金额（1 ~ 10000）" clearable />
          <div class="trial-tip">
            赠送金额直接计入该医院短信账户余额，并在「医院管理 → 充值记录」中生成一条备注为「试用赠送」的充值记录。
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="trialDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="trialSubmitting" @click="handleTrialSubmit">确认赠送</el-button>
      </template>
    </el-dialog>

    <!-- 数据统计弹窗 -->
    <el-dialog v-model="statDialogVisible" width="720px" destroy-on-close :close-on-click-modal="false">
      <template #header="{ titleId, titleClass }">
        <span :id="titleId" :class="titleClass"><StoreLogo :store-type="statStoreType" />{{ statStoreName }} - 数据统计</span>
      </template>
      <div v-loading="statLoading">
        <template v-if="statData">
          <el-descriptions title="医院基本信息" :column="2" border size="small">
            <el-descriptions-item label="医院编码">{{ statData.storeCode || '-' }}</el-descriptions-item>
            <el-descriptions-item label="机构性质">{{ institutionTypeLabel(statData.institutionType) }}</el-descriptions-item>
            <el-descriptions-item label="医院名称">
              <StoreLogo v-if="statData.storeName" :store-type="statData.storeType" />
              <span>{{ statData.storeName || '-' }}</span>
            </el-descriptions-item>
            <el-descriptions-item label="医院状态">
              <el-tag :type="statData.status === 1 ? 'success' : 'danger'">{{ statData.status === 1 ? '启用' : '禁用' }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="所在地区">
              {{ [statData.provinceName, statData.cityName, statData.districtName].filter(Boolean).join(' / ') || '-' }}
            </el-descriptions-item>
            <el-descriptions-item label="详细地址">{{ statData.address || '-' }}</el-descriptions-item>
            <el-descriptions-item label="联系人">{{ statData.contactName || '-' }}</el-descriptions-item>
            <el-descriptions-item label="联系电话">{{ statData.contactPhone || '-' }}</el-descriptions-item>
            <el-descriptions-item label="加盟时间">{{ statData.joinDate || '-' }}</el-descriptions-item>
            <el-descriptions-item label="床位数量">{{ statData.bedCount ?? '-' }}</el-descriptions-item>
            <el-descriptions-item label="运营中心">{{ statData.centerName || '-' }}</el-descriptions-item>
            <el-descriptions-item label="代理商">{{ statData.agentName || '-' }}</el-descriptions-item>
          </el-descriptions>

          <div class="stat-section-title">动态统计数据</div>
          <div class="stat-boxes">
            <div class="stat-box">
              <div class="stat-value">{{ statData.childCount }}</div>
              <div class="stat-label">儿童档案数量</div>
            </div>
            <div class="stat-box">
              <div class="stat-value">{{ statData.careCount }}</div>
              <div class="stat-label">养护服务次数</div>
            </div>
            <div class="stat-box">
              <div class="stat-value">{{ statData.totalReserveCount }}</div>
              <div class="stat-label">总预约数量</div>
            </div>
            <div class="stat-box">
              <div class="stat-value">{{ statData.lastActiveDate || '-' }}</div>
              <div class="stat-label">最后活跃日期</div>
            </div>
          </div>

          <div class="stat-section-title">按时间段统计</div>
          <div class="period-filter">
            <el-date-picker
              v-model="periodRange"
              type="daterange"
              value-format="YYYY-MM-DD"
              format="YYYY-MM-DD"
              range-separator="至"
              start-placeholder="开始日期"
              end-placeholder="结束日期"
              :clearable="false"
              unlink-panels
            />
            <el-button type="primary" :loading="periodLoading" @click="fetchPeriodStats">查询</el-button>
          </div>
          <div v-loading="periodLoading" class="period-result">
            <template v-if="periodStats">
              <div class="stat-boxes stat-boxes-period">
                <div class="stat-box">
                  <div class="stat-value">{{ periodStats.newChildCount }}</div>
                  <div class="stat-label">新增儿童档案数量</div>
                </div>
                <div class="stat-box">
                  <div class="stat-value">{{ periodStats.grantTimes }}/{{ periodStats.grantCount }}</div>
                  <div class="stat-label">授权记录数量/授权次数</div>
                </div>
                <div class="stat-box">
                  <div class="stat-value">{{ periodStats.reserveCount }}</div>
                  <div class="stat-label">预约次数</div>
                </div>
                <div class="stat-box">
                  <div class="stat-value">{{ periodStats.careCount }}</div>
                  <div class="stat-label">养护次数</div>
                </div>
              </div>
            </template>
            <el-empty v-else-if="!periodLoading" description="请选择时间段后点击查询" :image-size="60" />
          </div>
        </template>
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
defineOptions({ name: 'AdminStoreList' })
import { ref, reactive, onMounted, computed, nextTick, h } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search } from '@element-plus/icons-vue'
import { storeApi, orgApi, userApi, roleApi, statisticsApi, departmentApi, payApi } from '@/api'
import StoreLogo from '@/components/StoreLogo.vue'
import { useUserStore } from '@/stores/user'
import type { Store, StoreQuery, OpsCenter, Agent, User, StoreOverview, StorePeriodStats } from '@/types'
import type { FormInstance, FormRules } from 'element-plus'
import { regionData } from 'element-china-area-data'

const loading = ref(false)
const userStore = useUserStore()
const isHqUser = computed(() => userStore.userInfo?.userType === 1)
const tableData = ref<Store[]>([])
const centerOptions = ref<OpsCenter[]>([])
const agentOptions = ref<Agent[]>([])
const allAgents = ref<Agent[]>([])
const formAgentOptions = ref<Agent[]>([])
const pagination = reactive({ page: 1, size: 10, total: 0 })

const queryForm = reactive<StoreQuery & { centerId?: number }>({
  page: 1,
  size: 10,
  status: 1,
  agentId: undefined,
  centerId: undefined,
  institutionType: undefined,
  storeType: undefined,
  keyword: ''
})

const dialogVisible = ref(false)
const dialogTitle = ref('新增医院')
const formRef = ref<FormInstance>()
const submitLoading = ref(false)
const isEdit = ref(false)
const currentId = ref<number | null>(null)

const formData = reactive<Partial<Store> & {
  regionCodes?: string[]
  centerId?: number
  createManagerAccount?: boolean
  managerUsername?: string
  managerRealName?: string
  managerPhone?: string
  managerPassword?: string
}>({
  storeCode: '',
  centerId: undefined,
  storeName: '',
  agentId: undefined,
  provinceCode: '',
  provinceName: '',
  cityCode: '',
  cityName: '',
  districtCode: '',
  districtName: '',
  address: '',
  contactName: '',
  contactPhone: '',
  joinDate: '',
  bedCount: 0,
  institutionType: undefined,
  storeType: 1,
  regionCodes: [],
  createManagerAccount: true,
  managerUsername: '',
  managerRealName: '',
  managerPhone: '',
  managerPassword: ''
})

const formRules: FormRules = {
  storeCode: [{ required: true, message: '请输入医院编码', trigger: 'blur' }],
  centerId: [{ required: true, message: '请选择运营中心', trigger: 'change' }],
  storeName: [{ required: true, message: '请输入医院名称', trigger: 'blur' }],
  regionCodes: [{ required: true, message: '请选择所在地区', trigger: 'change' }],
  agentId: [{ required: true, message: '请选择代理商', trigger: 'change' }],
  address: [{ required: true, message: '请输入详细地址', trigger: 'blur' }],
  contactName: [{ required: true, message: '请输入联系人姓名', trigger: 'blur' }],
  contactPhone: [
    { required: true, message: '请输入联系电话', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '请输入正确的手机号', trigger: 'blur' }
  ],
  institutionType: [{ required: true, message: '请选择机构性质', trigger: 'change' }],
  storeType: [{ required: true, message: '请选择医院类型', trigger: 'change' }],
  managerUsername: [{ required: true, message: '请输入店长登录账号', trigger: 'blur' }],
  managerRealName: [{ required: true, message: '请输入店长真实姓名', trigger: 'blur' }],
  managerPhone: [{ pattern: /^1[3-9]\d{9}$/, message: '请输入正确的手机号', trigger: 'blur' }],
  managerPassword: [
    { required: true, message: '请输入初始密码', trigger: 'blur' },
    { min: 6, message: '密码长度不能少于6位', trigger: 'blur' }
  ]
}

const institutionTypeLabel = (type?: number) => {
  const map: Record<number, string> = { 1: '公立医疗机构', 2: '民营医疗机构', 3: '其他' }
  return map[type ?? 0] || '未设置'
}

const storeTypeLabel = (type?: number) => {
  const map: Record<number, string> = { 1: '社区卫生服务中心', 2: '乡镇卫生院', 3: '妇幼保健院', 4: '医院/专科医院/中医院', 5: '其它医疗机构' }
  return map[type ?? 0] || '未设置'
}

// 科室数据（科室类型/服务电话/收费标准）：存于科室记录，与医院端基础信息同源
const deptDialogForm = reactive({
  id: null as number | null,
  deptType: undefined as number | undefined,
  servicePhone: '',
  chargeStandard: undefined as number | undefined
})

const resetDeptDialogForm = () => {
  deptDialogForm.id = null
  deptDialogForm.deptType = undefined
  deptDialogForm.servicePhone = ''
  deptDialogForm.chargeStandard = undefined
}

/** 取该医院第一个科室（医院端基础信息维护的即此条） */
const loadStoreDepartment = async (storeId: number) => {
  resetDeptDialogForm()
  try {
    const res = await departmentApi.getDepartmentList({ storeId, page: 1, size: 20 })
    const current = res.list?.[0]
    if (!current) return
    deptDialogForm.id = current.id
    deptDialogForm.deptType = current.deptType
    deptDialogForm.servicePhone = current.servicePhone || ''
    deptDialogForm.chargeStandard = current.chargeStandard ?? undefined
  } catch (error) {
    console.error('获取医院科室信息失败', error)
  }
}

const institutionTypeTag = (type?: number) => {
  const map: Record<number, string> = { 1: 'success', 2: 'warning', 3: 'info' }
  return map[type ?? 0] || 'danger'
}

const onRegionChange = (codes: string[] | undefined) => {
  if (codes && codes.length === 3) {
    formData.provinceCode = codes[0]
    formData.cityCode = codes[1]
    formData.districtCode = codes[2]
    // 从 regionData 中查找名称
    const province = regionData.find(p => p.value === codes[0])
    formData.provinceName = province?.label || ''
    const city = province?.children?.find((c: any) => c.value === codes[1])
    formData.cityName = city?.label || ''
    const district = city?.children?.find((d: any) => d.value === codes[2])
    formData.districtName = district?.label || ''
  } else {
    formData.provinceCode = ''
    formData.provinceName = ''
    formData.cityCode = ''
    formData.cityName = ''
    formData.districtCode = ''
    formData.districtName = ''
  }
}

// 短信试用赠送
const trialDialogVisible = ref(false)
const trialSubmitting = ref(false)
const trialStoreId = ref<number>()
const trialStoreName = ref('')
const trialStoreType = ref<number>()
const trialBalance = ref(0)
const trialAmount = ref('')

// 数据统计
const statDialogVisible = ref(false)
const statLoading = ref(false)
const statData = ref<StoreOverview | null>(null)
const statStoreName = ref('')
const statStoreType = ref<number>()
const statStoreId = ref<number>()
const periodRange = ref<string[]>([])
const periodLoading = ref(false)
const periodStats = ref<StorePeriodStats | null>(null)

const formatLocalDate = (d: Date) => {
  const y = d.getFullYear()
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${y}-${m}-${day}`
}

const defaultPeriodRange = (): [string, string] => {
  const now = new Date()
  return [formatLocalDate(new Date(now.getFullYear(), now.getMonth(), 1)), formatLocalDate(now)]
}

const fetchPeriodStats = async () => {
  if (!statStoreId.value) return
  const range = periodRange.value
  if (!range || range.length !== 2 || !range[0] || !range[1]) {
    ElMessage.warning('请选择开始日期和结束日期')
    return
  }
  periodLoading.value = true
  try {
    periodStats.value = await statisticsApi.getStorePeriodStats({
      storeId: statStoreId.value,
      startDate: range[0],
      endDate: range[1]
    })
  } catch (error) {
    console.error('获取时间段统计数据失败', error)
  } finally {
    periodLoading.value = false
  }
}

const getAgentName = (agentId?: number) => {
  const agent = allAgents.value.find(a => a.id === agentId)
  return agent?.agentName || '-'
}

const getAgentContactName = (agentId?: number) => {
  const agent = allAgents.value.find(a => a.id === agentId)
  return agent?.contactName || '-'
}

/** 短信服务可用余额（元），无账户记录按 0 展示 */
const formatBalance = (balance?: number) => Number(balance ?? 0).toFixed(2)

const fetchCenters = async () => {
  try { centerOptions.value = await orgApi.getAllCenters() } catch (e) { console.error('获取运营中心失败', e) }
}

const fetchAllAgents = async () => {
  try { allAgents.value = await orgApi.getAllAgents() } catch (e) { console.error('获取代理商失败', e) }
}

const onCenterChange = async (val: number | undefined) => {
  queryForm.agentId = undefined
  if (val) {
    agentOptions.value = await orgApi.getAllAgents(val)
  } else {
    agentOptions.value = []
  }
  handleSearch()
}

const fetchData = async () => {
  loading.value = true
  try {
    const res = await storeApi.getStoreList({
      ...queryForm,
      page: pagination.page,
      size: pagination.size
    })
    tableData.value = res.list
    pagination.total = res.pagination.total
  } catch (error) {
    console.error('获取医院列表失败', error)
  } finally {
    loading.value = false
  }
}

const handleSearch = () => { pagination.page = 1; fetchData() }
const handleReset = () => {
  queryForm.status = 1
  queryForm.agentId = undefined
  queryForm.centerId = undefined
  queryForm.institutionType = undefined
  queryForm.storeType = undefined
  queryForm.keyword = ''
  agentOptions.value = []
  pagination.page = 1
  fetchData()
}
const handleSizeChange = (val: number) => { pagination.size = val; fetchData() }
const handleCurrentChange = (val: number) => { pagination.page = val; fetchData() }

const onFormCenterChange = async (val: number | undefined) => {
  formData.agentId = undefined
  if (val) {
    formAgentOptions.value = await orgApi.getAllAgents(val)
  } else {
    formAgentOptions.value = []
  }
}

const handleAdd = () => {
  isEdit.value = false
  dialogTitle.value = '新增医院'
  Object.assign(formData, { storeCode: '', centerId: undefined, storeName: '', agentId: undefined, provinceCode: '', provinceName: '', cityCode: '', cityName: '', districtCode: '', districtName: '', address: '', contactName: '', contactPhone: '', joinDate: '', bedCount: 0, institutionType: undefined, storeType: 1, regionCodes: [], createManagerAccount: true, managerUsername: '', managerRealName: '', managerPhone: '', managerPassword: '' })
  formAgentOptions.value = []
  currentId.value = null
  resetDeptDialogForm()
  dialogVisible.value = true
}

/**
 * 根据存储的省市区信息从 regionData 中查找匹配的级联编码
 * 兼容多种编码格式：2位/4位/6位混合，以及名称不完全匹配的情况
 */
const findRegionCodes = (row: Store): string[] => {
  // 策略1：名称匹配（处理直辖市"市辖区"问题）
  if (row.provinceName) {
    const province = regionData.find(p => p.label === row.provinceName)
    if (province) {
      // 尝试精确匹配城市名
      let city = province.children?.find((c: any) => c.label === row.cityName)
      // 直辖市处理：城市名与省名相同但cascader用的是"市辖区"
      if (!city && row.cityName === row.provinceName) {
        city = province.children?.find((c: any) => c.label === '市辖区')
      }
      if (city) {
        const district = city.children?.find((d: any) => d.label === row.districtName)
        if (district) return [province.value, city.value, district.value]
        return [province.value, city.value]
      }
      return [province.value]
    }
  }

  // 策略2：编码截断匹配
  // cascader格式：省=2位, 市=4位, 区=6位
  const truncCode = (code: string, len: number) => {
    if (!code) return ''
    const s = String(code)
    return s.length > len ? s.substring(0, len) : s
  }
  const pCode = truncCode(String(row.provinceCode || ''), 2)
  const cCode = truncCode(String(row.cityCode || ''), 4)
  const dCode = truncCode(String(row.districtCode || ''), 6)

  if (pCode) {
    const province = regionData.find(p => p.value === pCode)
    if (province && cCode) {
      const city = province.children?.find((c: any) => c.value === cCode)
      if (city) {
        const district = city.children?.find((d: any) => d.value === dCode)
        if (district) return [province.value, city.value, district.value]
        return [province.value, city.value]
      }
      return [province.value]
    }
  }

  return []
}

const handleEdit = async (row: Store) => {
  isEdit.value = true
  dialogTitle.value = '编辑医院'
  currentId.value = row.id
  Object.assign(formData, row)
  // 保存原始值
  const savedCenterId = row.centerId ? Number(row.centerId) : undefined
  const savedAgentId = row.agentId
  // 根据运营中心加载代理商列表
  if (savedCenterId) {
    formAgentOptions.value = await orgApi.getAllAgents(savedCenterId)
  } else {
    formAgentOptions.value = []
  }
  formData.centerId = savedCenterId
  formData.agentId = savedAgentId
  await loadStoreDepartment(row.id)
  // 先清空再设置，确保级联选择器正确回显
  formData.regionCodes = []
  dialogVisible.value = true
  nextTick(() => {
    formData.regionCodes = findRegionCodes(row)
  })
}

const openTrialGrant = (row: Store) => {
  trialStoreId.value = row.id
  trialStoreName.value = row.storeName
  trialStoreType.value = row.storeType
  trialBalance.value = Number(row.balance ?? 0)
  trialAmount.value = ''
  trialDialogVisible.value = true
}

const handleTrialSubmit = async () => {
  if (!trialStoreId.value) return
  const amount = Number(trialAmount.value)
  if (!trialAmount.value || Number.isNaN(amount) || amount < 1 || amount > 10000) {
    ElMessage.warning('赠送金额需在 1 ~ 10000 元之间')
    return
  }
  trialSubmitting.value = true
  try {
    const res = await payApi.grantTrial({ storeId: trialStoreId.value, amount })
    ElMessage.success(`已为「${trialStoreName.value}」赠送 ￥${Number(res.amount ?? amount).toFixed(2)}，已计入短信账户余额`)
    trialDialogVisible.value = false
    fetchData()
  } catch (error) {
    console.error('短信试用赠送失败', error)
  } finally {
    trialSubmitting.value = false
  }
}

const handleViewStatistics = async (row: Store) => {
  statStoreId.value = row.id
  statStoreName.value = row.storeName
  statStoreType.value = row.storeType
  statData.value = null
  periodRange.value = defaultPeriodRange()
  periodStats.value = null
  statDialogVisible.value = true
  statLoading.value = true
  fetchPeriodStats()
  try {
    statData.value = await statisticsApi.getStoreOverview(row.id)
  } catch (error) {
    console.error('获取数据统计失败', error)
  } finally {
    statLoading.value = false
  }
}

const handleToggleStatus = async (row: Store) => {
  try {
    await ElMessageBox.confirm(`确定要${row.status === 1 ? '禁用' : '启用'}医院"${row.storeName}"吗？`, '提示', { type: 'warning' })
    await storeApi.updateStoreStatus(row.id, row.status === 1 ? 0 : 1)
    ElMessage.success('操作成功')
    fetchData()
  } catch { /* 取消 */ }
}

const handleSubmit = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (valid) {
      submitLoading.value = true
      try {
        if (isEdit.value && currentId.value) {
          await storeApi.updateStore(currentId.value, formData)
          // 科室类型/服务电话/收费标准 存于科室记录（与医院端基础信息同源）
          if (deptDialogForm.id) {
            await departmentApi.updateDepartment(deptDialogForm.id, {
              deptType: deptDialogForm.deptType,
              servicePhone: deptDialogForm.servicePhone.trim() || null,
              chargeStandard: deptDialogForm.chargeStandard ?? null
            })
          }
          ElMessage.success('更新成功')
        } else {
          const newStoreId = await storeApi.createStore(formData)
          // 一体化创建店长登录账号（医院端），失败不回滚建店
          if (formData.createManagerAccount) {
            let accountCreated = false
            try {
              const newUserId = await userApi.createUser({
                username: formData.managerUsername,
                password: formData.managerPassword,
                realName: formData.managerRealName,
                phone: formData.managerPhone || undefined,
                userType: 2,
                centerId: formData.centerId,
                agentId: formData.agentId,
                storeId: newStoreId
              } as Partial<User>)
              // 自动绑定医院管理员角色
              try {
                const roles = await roleApi.getRoleList()
                const adminRole = roles.find(r => r.roleCode === 'hospital_admin')
                if (adminRole) {
                  await roleApi.assignUserRoles(newUserId, [adminRole.id])
                } else {
                  ElMessage.warning('未找到医院管理员角色，请到用户管理中手动分配角色')
                }
              } catch (e) {
                console.error('绑定角色失败', e)
                ElMessage.warning('店长账号已创建，但角色绑定失败，请到用户管理中手动分配角色')
              }
              accountCreated = true
            } catch (e) {
              console.error('创建店长账号失败', e)
              ElMessage.warning('医院已创建，但店长账号创建失败，请到用户管理中手动创建')
            }
            if (accountCreated) {
              ElMessageBox.alert(
                h('div', { style: 'line-height: 1.8' }, [
                  h('div', null, '医院创建成功！'),
                  h('div', null, `店长登录账号：${formData.managerUsername}`),
                  h('div', null, `初始密码：${formData.managerPassword}`),
                  h('div', null, '请使用该账号登录医院端，并在医院端维护医务人员名册。')
                ]),
                '创建成功',
                { confirmButtonText: '知道了', type: 'success' }
              ).catch(() => {})
            } else {
              ElMessage.success('创建成功')
            }
          } else {
            ElMessage.success('创建成功')
          }
        }
        dialogVisible.value = false
        fetchData()
      } catch (error) {
        console.error('提交失败', error)
      } finally {
        submitLoading.value = false
      }
    }
  })
}

onMounted(() => {
  fetchCenters()
  fetchAllAgents()
  fetchData()
})
</script>

<style scoped lang="scss">
.store-list-page {
  .card-header { display: flex; justify-content: space-between; align-items: center; }
  .search-form {
    margin-bottom: 20px;
    display: flex;
    flex-wrap: nowrap;

    :deep(.el-form-item) {
      margin-right: 12px;
      margin-bottom: 0;
      flex: 1 1 0;
      min-width: 0;
    }

    :deep(.el-form-item:last-child) {
      flex: 0 0 auto;
      margin-right: 0;
    }

    :deep(.el-form-item__label) {
      width: 68px;
      white-space: nowrap;
    }

    :deep(.el-form-item__content) {
      flex: 1 1 auto;
      min-width: 0;
    }

    :deep(.el-select),
    :deep(.el-input) {
      width: 100%;
      min-width: 64px;
    }
  }
  .charge-unit { margin-left: 8px; color: #606266; font-size: 14px; }
  .trial-tip { margin-top: 6px; color: #909399; font-size: 12px; line-height: 1.6; }
  .balance-low { color: #f56c6c; }
  .pagination-wrapper { margin-top: 20px; display: flex; justify-content: flex-end; }
  .action-buttons {
    display: flex;
    flex-wrap: nowrap;
    gap: 8px;
    justify-content: flex-start;
    align-items: center;
    white-space: nowrap;
    :deep(.el-button + .el-button) { margin-left: 0; }
  }
  .stat-section-title {
    margin: 18px 0 12px;
    font-size: 15px;
    font-weight: 600;
    color: #303133;
  }
  .stat-boxes {
    display: grid;
    grid-template-columns: repeat(4, 1fr);
    gap: 12px;
  }
  .stat-box {
    padding: 16px 8px;
    text-align: center;
    background: #f5f7fa;
    border-radius: 6px;
  }
  .stat-value {
    font-size: 22px;
    font-weight: 600;
    color: #409eff;
    line-height: 30px;
  }
  .stat-label {
    margin-top: 4px;
    font-size: 13px;
    color: #909399;
  }
  .period-filter {
    display: flex;
    align-items: center;
    gap: 12px;
    margin-bottom: 12px;
  }
  .period-result {
    min-height: 84px;
  }
  .stat-boxes-period {
    grid-template-columns: repeat(4, 1fr);
    gap: 10px;
    .stat-box { padding: 14px 4px; }
    .stat-value { font-size: 20px; }
    .stat-label { font-size: 12px; }
  }
}
</style>
