/**
 * Careld Vision System - 类型定义
 * 运营中心Web端
 */

// ==================== 用户相关 ====================
export interface User {
  id: number
  username: string
  realName: string
  phone: string
  userType: number
  storeId?: number
  storeName?: string
  storeType?: number
  hqId?: number
  centerId?: number
  centerName?: string
  agentId?: number
  agentName?: string
  status: number
  childCount?: number
  roles: string[]
  permissions: string[]
  lastLoginTime?: string
  createdAt: string
  password?: string
}

export interface LoginRequest {
  username: string
  password: string
  captcha?: string
  captchaKey?: string
  loginType: number
  client?: string
}

export interface LoginResponse {
  accessToken: string
  refreshToken: string
  expiresIn: number
  tokenType: string
  user: User
}

// ==================== 医院相关 ====================
export interface Store {
  id: number
  storeCode: string
  agentId?: number
  centerId?: number | string
  storeName: string
  provinceCode: string
  provinceName: string
  cityCode: string
  cityName: string
  districtCode: string
  districtName: string
  address: string
  longitude?: number
  latitude?: number
  contactName: string
  contactPhone: string
  businessHours: string
  networkType: number
  status: number
  deviceCount: number
  staffCount: number
  openTime?: string
  joinDate?: string
  bedCount?: number
  institutionType?: number // 1=公立医疗机构 2=民营医疗机构 3=其他
  storeType?: number // 1=社区卫生服务中心 2=卫生院 3=妇幼保健院 4=医院 5=其它
  agentName?: string
  centerName?: string
  balance?: number
  createdAt: string
}

export interface StoreQuery {
  page?: number
  size?: number
  status?: number
  agentId?: number
  institutionType?: number
  storeType?: number
  provinceCode?: string
  keyword?: string
}

// ==================== 儿童档案相关 ====================
export interface Child {
  id: number
  childCode: string
  storeId: number
  storeName: string
  storeType?: number
  name: string
  phone: string
  birthDate: string
  age: number
  gender: number
  eyeCondition: string
  medicalHistory?: string
  allergyInfo?: string
  familyHistory?: string
  auditStatus: number
  auditRemark?: string
  auditedBy?: string
  auditedAt?: string
  parentUserId?: number
  lastVisionTest?: {
    testTime: string
    leftEye: string
    rightEye: string
  }
  createdAt: string
}

export interface ChildQuery {
  page?: number
  size?: number
  storeId?: number
  auditStatus?: number
  keyword?: string
  startDate?: string
  endDate?: string
}

export interface CreateChildRequest {
  name: string
  phone: string
  birthDate: string
  gender: number
  eyeCondition: string
  medicalHistory?: string
  allergyInfo?: string
  familyHistory?: string
}

export interface AuditRequest {
  auditStatus: number
  auditRemark: string
}

// ==================== 排班预约相关 ====================
export interface Schedule {
  id: number
  scheduleDate: string
  timeSlotStart: string
  timeSlotEnd: string
  technicianId: number
  technicianName: string
  maxCapacity: number
  reservedCount: number
  availableCount: number
  status: number
  storeName?: string
}

export interface Reserve {
  id: number
  orderNo: string
  childId: number
  childName: string
  storeId?: number
  storeName?: string
  scheduleId: number
  scheduleDate: string
  timeSlotStart: string
  timeSlotEnd: string
  technicianName: string
  reserveType: number // 1=视力检测 2=养护 3=复查
  parentName: string
  parentPhone: string
  source?: number // 1=小程序 2=医院 3=电话
  remark?: string
  cancelReason?: string
  status: number // 1=待到店 2=已到店 3=服务中 4=已完成 5=已取消
  arriveTime?: string
  createdAt: string
}

export interface ReserveQuery {
  storeId?: number
  scheduleId?: number
  status?: number
  date?: string
  startDate?: string
  endDate?: string
  keyword?: string
  page?: number
  size?: number
}

export interface BatchScheduleRequest {
  startDate: string
  endDate: string
  technicianId: number
  timeSlots: Array<{
    start: string
    end: string
    capacity: number
  }>
  weekDays: number[]
}

// ==================== 科室相关 ====================
export interface Department {
  id: number
  storeId: number
  storeName?: string
  deptCode: string
  deptName: string
  deptType: number // 1=儿童保健科 2=妇幼保健科 3=中医科 4=眼科 5=其它科室
  /** 服务电话：医院端基础信息录入 */
  servicePhone?: string | null
  /** 收费标准(元/次)：预约授权自动计费用；null 表示未配置 */
  chargeStandard?: number | null
  sortOrder: number
  status: number // 1=启用 0=禁用
  remark?: string
  createdAt: string
  updatedAt?: string
}

export interface DepartmentQuery {
  storeId?: number
  status?: number
  keyword?: string
  page?: number
  size?: number
}

// ==================== 视力检测相关 ====================
export interface VisionRecord {
  id: number
  recordCode: string
  childId: number
  childName: string
  storeId?: number
  storeName?: string
  storeType?: number
  reserveId?: number
  testType: number // 1=检测前 2=检测后
  eyeType: number // 1=左眼 2=右眼 3=双眼
  visionLevel: string
  visionDecimal?: number
  testerName: string
  testTime: string
  remark?: string
  createdAt: string
}

export interface VisionRecordQuery {
  childId?: number
  storeId?: number
  keyword?: string
  testType?: number
  eyeType?: number
  startDate?: string
  endDate?: string
  page?: number
  size?: number
}

export interface VisionCompare {
  childId: number
  childName: string
  reserveId: number
  reserveDate: string
  beforeTest: {
    testTime: string
    leftEye: string
    rightEye: string
    testerName: string
  }
  afterTest: {
    testTime: string
    leftEye: string
    rightEye: string
    testerName: string
  }
  improvement: {
    leftEye: string
    rightEye: string
  }
}

// ==================== 组织架构相关 ====================
export interface BrandHq {
  id: number
  brandName: string
  contactName: string
  contactPhone: string
  contactEmail?: string
  address?: string
  status: number
  createdAt: string
}

export interface OpsCenter {
  id: number
  centerCode: string
  centerName: string
  hqId: number
  contactName: string
  contactPhone: string
  contactEmail?: string
  region?: string
  status: number
  agentCount?: number
  storeCount?: number
  createdAt: string
}

export interface Agent {
  id: number
  agentCode: string
  agentName: string
  centerId: number
  centerName?: string
  contactName: string
  contactPhone: string
  contactEmail?: string
  region?: string
  storeCount?: number
  status: number
  createdAt: string
}

// ==================== 设备类型相关 ====================
export interface DeviceType {
  id: number
  typeCode: string
  typeName: string
  description?: string
  defaultServiceLife: number
  status: number
  createdAt: string
}

// ==================== TV设备相关 ====================
export interface Device {
  id: number
  deviceCode: string
  deviceTypeId?: number
  deviceTypeName?: string
  deviceSn?: string
  deviceName: string
  storeId: number
  storeName: string
  storeType?: number
  status: number
  maintenanceDate?: string
  installDate?: string
  expireDate?: string
  warningDays?: number
  expireStatus?: number // 0正常 1即将到期 2已到期
  calibrationStatus: number
  calibrationData?: {
    pixelPerMm: number
    screenWidthMm: number
    screenHeightMm: number
    calibrationTime: string
    calibratedBy: string
  }
  lastSyncTime?: string
  createdAt: string
}

export interface DeviceBindRequest {
  storeId: number
  deviceCode: string
  deviceName: string
}

// ==================== 统计相关 ====================
export interface StoreTraffic {
  summary: {
    totalVisits: number
    avgDaily: number
    maxDaily: number
    growthRate: string
  }
  details: Array<{
    date: string
    visitCount: number
    newChildren: number
    returnChildren: number
  }>
}

export interface VisionImprovement {
  storeId: number
  storeName: string
  storeType?: number
  totalTests: number
  improvedCount: number
  improvementRate: string
  avgImprovement: string
}

export interface NationalSummary {
  storeCount: number
  totalChildren: number
  monthlyVisits: number
  avgImprovement: string
  topStores: Array<{
    storeId: number
    storeName: string
    storeType?: number
    visitCount: number
    improvementRate: string
  }>
}

// 医院数据统计（基本信息 + 动态统计）
export interface StoreOverview {
  storeId: number
  storeCode: string
  storeName: string
  storeType?: number
  institutionType?: number
  status: number
  provinceName?: string
  cityName?: string
  districtName?: string
  address?: string
  contactName?: string
  contactPhone?: string
  businessHours?: string
  joinDate?: string
  bedCount?: number
  agentName?: string
  centerName?: string
  childCount: number
  careCount: number
  totalReserveCount: number
  lastActiveDate?: string
}

// 医院数据统计-按时间段统计
export interface StorePeriodStats {
  storeId: number
  startDate: string
  endDate: string
  /** 期间新增儿童档案数量 */
  newChildCount: number
  /** 期间授权次数（有效授权/兑换记录条数） */
  grantTimes: number
  /** 期间授权数量（授予次数合计） */
  grantCount: number
  /** 期间预约次数 */
  reserveCount: number
  /** 期间养护次数 */
  careCount: number
}

// ==================== 操作日志相关 ====================
export interface OperationLog {
  id: number
  logType: number // 1=操作日志 2=登录日志 3=异常日志
  userId?: number
  userName?: string
  storeId?: number
  storeName?: string
  storeType?: number
  module: string
  action: string
  description?: string
  requestMethod: string
  requestUrl: string
  requestParams?: string
  responseData?: string
  ipAddress: string
  executeTime: number // 毫秒
  status: number // 1=成功 0=失败
  errorMsg?: string
  createdAt: string
}

export interface OperationLogQuery {
  storeId?: number
  logType?: number
  module?: string
  action?: string
  userName?: string
  keyword?: string
  startDate?: string
  endDate?: string
  page?: number
  size?: number
}

// ==================== 菜单相关 ====================
export interface MenuItem {
  id: number
  parentId: number
  menuName: string
  menuType: number // 1=目录 2=菜单 3=按钮
  menuPath?: string
  menuIcon?: string
  permissionKey?: string
  sortOrder: number
  visible: number
  status: number
  children?: MenuItem[]
}

export interface MenuRequest {
  parentId: number
  menuName: string
  menuType: number
  menuPath?: string
  menuIcon?: string
  permissionKey?: string
  sortOrder: number
  visible: number
  status: number
}

// ==================== 角色相关 ====================
export interface Role {
  id: number
  roleCode: string
  roleName: string
  roleDesc?: string
  userType: number
  dataScope: number
  sortOrder: number
  status: number
  createdAt?: string
}

export interface RoleRequest {
  roleCode: string
  roleName: string
  roleDesc?: string
  userType: number
  dataScope: number
  sortOrder: number
  status: number
}

export interface RoleMenu {
  id: number
  roleId: number
  menuId: number
  actions: string // JSON array string
  menuName?: string
  menuType?: number
  permissionKey?: string
}

export interface RolePermissionRequest {
  roleMenus: Array<{
    menuId: number
    actions: string[]
  }>
}

// ==================== 通用分页 ====================
export interface Pagination {
  page: number
  size: number
  total: number
  pages: number
}

export interface ApiResponse<T> {
  code: number
  message: string
  data: T
  timestamp: number
  traceId?: string
}

export interface PageResponse<T> {
  list: T[]
  pagination: Pagination
}

// ==================== 医务人员 ====================
export interface MedicalStaff {
  id?: number
  storeId?: number
  storeName?: string
  name: string
  /** 手机号即登录账号 */
  phone: string
  /** 0未知 1男 2女 */
  gender: number
  /** 1=医生 2=医生助理 */
  staffRole: number
  loginPassword?: string
  status: number
  createdAt?: string
}

export interface MedicalStaffQuery {
  storeId?: number
  keyword?: string
  staffRole?: number
  status?: number
  page: number
  size: number
}
