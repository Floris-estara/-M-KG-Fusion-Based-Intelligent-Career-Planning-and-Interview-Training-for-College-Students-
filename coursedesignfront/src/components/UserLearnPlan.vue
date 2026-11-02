<template>
  <div class="plan-management">
    <!-- 头部区域 -->
    <div class="header-container">
      <div class="header-content">
        <div class="title-section">
          <h1 class="page-title">
            <el-icon style="margin-right: 12px; vertical-align: middle;"><Document /></el-icon>
            学习计划管理
          </h1>
          <p class="page-subtitle">管理系统用户的学习计划和进度跟踪</p>
        </div>
        <div class="header-stats">
          <div class="stat-item">
            <div class="stat-number">{{ total }}</div>
            <div class="stat-label">总计划数</div>
          </div>
          <div class="stat-item">
            <div class="stat-number">{{ activePlans }}</div>
            <div class="stat-label">进行中</div>
          </div>
          <div class="stat-item">
            <div class="stat-number">{{ completedPlans }}</div>
            <div class="stat-label">已完成</div>
          </div>
          <div class="stat-item">
            <div class="stat-number">{{ pendingPlans }}</div>
            <div class="stat-label">待开始</div>
          </div>
        </div>
      </div>
    </div>

    <!-- 搜索区域 -->
    <el-card class="search-card" shadow="never">
      <div class="search-content">
        <el-row :gutter="20" align="middle">
          <el-col :span="18">
            <el-input 
              v-model="name" 
              placeholder="请输入用户姓名搜索学习计划" 
              size="large"
              clearable
              @keyup.enter="searchbyname"
            >
              <template #prefix>
                <el-icon><Search /></el-icon>
              </template>
            </el-input>
          </el-col>
          <el-col :span="6">
            <el-button 
              type="primary" 
              size="large" 
              @click="searchbyname"
              style="width: 100%"
              :icon="Search"
            >
              搜索计划
            </el-button>
          </el-col>
        </el-row>
      </div>
    </el-card>

    <!-- 数据表格 -->
    <el-card class="table-card" shadow="never">
      <template #header>
        <div class="table-header">
          <span class="table-title">学习计划列表</span>
          <div class="table-actions">
            <el-button type="primary" @click="addplan" :icon="Plus" class="add-user-btn">
              新增学习计划
            </el-button>
            <el-tag type="info" size="large" class="user-count-tag">
              共 {{ total }} 条计划
            </el-tag>
          </div>
        </div>
      </template>

      <el-table 
        :data="planlist" 
        style="width: 100%"
        v-loading="loading"
        stripe
        border
        :header-cell-style="{ 
          background: '#f8f9fa', 
          color: '#333', 
          fontWeight: '600',
          fontSize: '14px'
        }"
        :cell-style="{ padding: '12px 8px' }"
      >
        <el-table-column prop="id" label="计划ID" width="80" align="center" />
        <el-table-column prop="user_id" label="用户ID" width="80" align="center" />
        <el-table-column label="用户名" width="100">
          <template #default="scope">
            <span v-if="scope.row.user" class="username">{{ scope.row.user.username }}</span>
            <span v-else class="no-data">-</span>
          </template>
        </el-table-column>
        <el-table-column label="邮箱" min-width="180" show-overflow-tooltip>
          <template #default="scope">
            <div v-if="scope.row.user" class="email-cell">
              <el-icon style="margin-right: 6px; color: #409EFF; font-size: 14px;"><Message /></el-icon>
              <span>{{ scope.row.user.email }}</span>
            </div>
            <span v-else class="no-data">-</span>
          </template>
        </el-table-column>
        <el-table-column label="职业名" width="120" show-overflow-tooltip>
          <template #default="scope">
            <span v-if="scope.row.career" class="career-name">{{ scope.row.career.career_name }}</span>
            <span v-else class="no-data">-</span>
          </template>
        </el-table-column>
        <el-table-column label="所属行业" width="120" show-overflow-tooltip>
          <template #default="scope">
            <span v-if="scope.row.career">{{ scope.row.career.industry }}</span>
            <span v-else class="no-data">-</span>
          </template>
        </el-table-column>
        <el-table-column prop="plan_name" label="计划名称" min-width="150" show-overflow-tooltip />
        <el-table-column label="计划进展" width="120" align="center">
          <template #default="scope">
            <div class="progress-container">
              <el-progress 
                :percentage="scope.row.progress || 0" 
                :color="getProgressColor(scope.row.progress)"
                :show-text="false"
                style="margin-bottom: 4px;"
              />
              <span class="progress-text">{{ scope.row.progress || 0 }}%</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90" align="center">
          <template #default="scope">
            <el-tag :type="getStatusType(scope.row.status)" effect="light" size="small" class="status-tag">
              <el-icon v-if="scope.row.status === 1" style="margin-right: 2px; font-size: 12px;"><Clock /></el-icon>
              <el-icon v-if="scope.row.status === 2" style="margin-right: 2px; font-size: 12px;"><Check /></el-icon>
              <el-icon v-if="scope.row.status === 3" style="margin-right: 2px; font-size: 12px;"><VideoPause /></el-icon>
              {{ getStatusText(scope.row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="开始时间" width="160" align="center">
          <template #default="scope">
            <div v-if="scope.row.start_time" class="time-cell">
              <el-icon style="margin-right: 4px; color: #67c23a; font-size: 12px;"><Calendar /></el-icon>
              <span>{{ formatDisplayDate(scope.row.start_time) }}</span>
            </div>
            <span v-else class="no-data">-</span>
          </template>
        </el-table-column>
        <el-table-column label="结束时间" width="160" align="center">
          <template #default="scope">
            <div v-if="scope.row.end_time" class="time-cell">
              <el-icon style="margin-right: 4px; color: #f56c6c; font-size: 12px;"><Calendar /></el-icon>
              <span>{{ formatDisplayDate(scope.row.end_time) }}</span>
            </div>
            <span v-else class="no-data">-</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right" align="center">
          <template #default="scope">
            <div class="operation-btns">
              <el-button
                size="small"
                type="primary"
                plain
                @click="handleEdit(scope.row)"
                :icon="Edit"
                class="action-btn"
              >
                编辑
              </el-button>
              <el-button
                size="small"
                type="danger"
                plain
                @click="handleDelete(scope.row.id)"
                :icon="Delete"
                class="action-btn"
              >
                删除
              </el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <div class="pagination-container">
        <el-pagination
          background
          layout="total, sizes, prev, pager, next, jumper"
          :total="total"
          :page-size="pageSize"
          :current-page="currentPage"
          :page-sizes="[10, 20, 50, 100]"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
        />
      </div>
    </el-card>

    <!-- 新增/编辑弹窗 -->
    <el-dialog 
      v-model="dialogVisible" 
      :title="dialogTitle" 
      width="600px" 
      :close-on-click-modal="false"
      @close="resetForm"
    >
      <el-form
        ref="planFormRef"
        :model="addform"
        :rules="planRules"
        label-width="100px"
        size="default"
      >
        <el-form-item label="用户ID" prop="user_id">
          <el-input
            v-model="addform.user_id"
            placeholder="请输入用户ID"
            :prefix-icon="User"
            clearable
          />
          <div class="form-tip">请输入要创建学习计划的用户ID</div>
        </el-form-item>

        <el-form-item label="职业ID" prop="career_id">
          <el-input
            v-model="addform.career_id"
            placeholder="请输入职业ID"
            :prefix-icon="Briefcase"
            clearable
          />
          <div class="form-tip">请输入关联的职业ID</div>
        </el-form-item>

        <el-form-item label="计划名称" prop="plan_name">
          <el-input
            v-model="addform.plan_name"
            placeholder="请输入计划名称"
            :prefix-icon="Document"
            clearable
          />
        </el-form-item>

        <el-form-item label="学习进展" prop="progress">
          <div style="display: flex; align-items: center; gap: 12px;">
            <el-slider
              v-model="addform.progress"
              :min="0"
              :max="100"
              :step="10"
              show-input
              style="flex: 1;"
            />
            <div class="progress-preview">
              <div class="progress-circle" :class="getProgressClass(addform.progress)">
                {{ addform.progress || 0 }}%
              </div>
            </div>
          </div>
          <div class="form-tip">进度范围：0-100%</div>
        </el-form-item>

        <el-form-item label="学习状态" prop="status">
          <el-select v-model="addform.status" placeholder="请选择状态" style="width: 100%">
            <el-option label="未开始" :value="0">
              <template #default>
                <div style="display: flex; align-items: center;">
                  <el-icon style="margin-right: 8px;"><Clock /></el-icon>
                  <span>未开始</span>
                </div>
              </template>
            </el-option>
            <el-option label="进行中" :value="1">
              <template #default>
                <div style="display: flex; align-items: center;">
                  <el-icon style="margin-right: 8px;"><Loading /></el-icon>
                  <span>进行中</span>
                </div>
              </template>
            </el-option>
            <el-option label="已完成" :value="2">
              <template #default>
                <div style="display: flex; align-items: center;">
                  <el-icon style="margin-right: 8px;"><Check /></el-icon>
                  <span>已完成</span>
                </div>
              </template>
            </el-option>
            <el-option label="已暂停" :value="3">
              <template #default>
                <div style="display: flex; align-items: center;">
                  <el-icon style="margin-right: 8px;"><VideoPause /></el-icon>
                  <span>已暂停</span>
                </div>
              </template>
            </el-option>
          </el-select>
        </el-form-item>

        <el-form-item label="开始时间" prop="start_time">
          <el-date-picker
            v-model="addform.start_time"
            type="datetime"
            placeholder="请选择开始时间"
            style="width: 100%;"
            value-format="YYYY-MM-DD HH:mm:ss"
          />
        </el-form-item>

        <el-form-item label="结束时间" prop="end_time">
          <el-date-picker
            v-model="addform.end_time"
            type="datetime"
            placeholder="请选择结束时间"
            style="width: 100%;"
            :disabled="!addform.start_time"
            :disabled-date="(date) => {
              if (!addform.start_time) return false;
              return date < new Date(addform.start_time);
            }"
            value-format="YYYY-MM-DD HH:mm:ss"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <span class="dialog-footer">
          <el-button @click="dialogVisible = false">取消</el-button>
          <el-button type="primary" @click="updatelearnplan" :loading="submitting">
            {{ dialogTitle === '新增学习计划' ? '创建' : '更新' }}
          </el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import axios from 'axios';
import { ref, onMounted, reactive, computed } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import {
  Search, Plus, Edit, Delete, Document,
  Message, User, Briefcase, Calendar,
  Clock, Check, VideoPause, Loading
} from '@element-plus/icons-vue';

const BASE_URL = 'http://127.0.0.1:8080';

const loading = ref(false);
const submitting = ref(false);
const planlist = ref([])
const total = ref(0)
const pageSize = ref(10)
const currentPage = ref(1)
const name = ref('')

// 统计数据
const activePlans = ref(0)
const completedPlans = ref(0)
const pendingPlans = ref(0)

const dialogVisible = ref(false)
const dialogTitle = ref('新增学习计划')
const planFormRef = ref(null)

const addform = reactive({
  id: '',
  user_id: '',
  career_id: '',
  plan_name: '',
  progress: 0,
  status: 0,
  start_time: null,
  end_time: null
});

// 表单验证规则
const planRules = {
  user_id: [
    { required: true, message: '请输入用户ID', trigger: 'blur' },
    { pattern: /^\d+$/, message: '用户ID必须为数字', trigger: 'blur' }
  ],
  career_id: [
    { required: true, message: '请输入职业ID', trigger: 'blur' },
    { pattern: /^\d+$/, message: '职业ID必须为数字', trigger: 'blur' }
  ],
  plan_name: [
    { required: true, message: '请输入计划名称', trigger: 'blur' },
    { min: 2, max: 50, message: '计划名称长度为2-50个字符', trigger: 'blur' }
  ],
  progress: [
    { required: true, message: '请输入进度', trigger: 'blur' },
    { type: 'number', min: 0, max: 100, message: '进度必须在0-100之间', trigger: 'blur' }
  ],
  start_time: [
    { required: true, message: '请选择开始时间', trigger: 'change' }
  ],
  end_time: [
    { required: true, message: '请选择结束时间', trigger: 'change' }
  ]
};

onMounted(() => {
  getdata()
})

function getdata() {
  loading.value = true;
  axios({
    method: 'get',
    url: `${BASE_URL}/planlistbypage`,
    params: {
      pageNum: currentPage.value,
      pageSize: pageSize.value
    }
  }).then(res => {
    planlist.value = res.data.data.list || []
    total.value = res.data.data.total || 0
    // 更新统计数据
    updateStatistics(planlist.value)
  }).catch(err => {
    console.error('获取数据失败:', err)
    ElMessage.error('获取学习计划数据失败')
  }).finally(() => {
    loading.value = false;
  })
}

function searchbyname() {
  loading.value = true;
  axios({
    method: 'get',
    url: `${BASE_URL}/planlistbyname`,
    params: {
      name: name.value
    }
  }).then(res => {
    planlist.value = res.data.data || []
    total.value = planlist.value.length
    updateStatistics(planlist.value)
    ElMessage.success(`搜索到 ${planlist.value.length} 条记录`)
  }).catch(err => {
    console.error('获取数据失败:', err)
    ElMessage.error('搜索失败')
  }).finally(() => {
    loading.value = false;
  })
}

/**
 * 更新统计数据
 */
function updateStatistics(plans) {
  activePlans.value = plans.filter(plan => plan.status === 1).length
  completedPlans.value = plans.filter(plan => plan.status === 2).length
  pendingPlans.value = plans.filter(plan => plan.status === 0).length
}

function handleCurrentChange(page) {
  currentPage.value = page
  getdata()
}

function handleSizeChange(size) {
  pageSize.value = size
  currentPage.value = 1
  getdata()
}

function handleDelete(id) {
  ElMessageBox.confirm('确定要删除这个学习计划吗？', '删除确认', {
    confirmButtonText: '确定删除',
    cancelButtonText: '取消',
    type: 'warning',
    confirmButtonClass: 'el-button--danger',
    center: true
  }).then(() => {
    axios({
      method: 'get',
      url: `${BASE_URL}/deleteuserplan`,
      params: { id: id }
    }).then(res => {
      ElMessage.success('删除成功')
      getdata()
    }).catch(err => {
      console.error('删除失败:', err)
      ElMessage.error('删除失败')
    })
  }).catch(() => {
    // 用户取消删除
  })
}

function handleEdit(row) {
  dialogTitle.value = '编辑学习计划'
  dialogVisible.value = true
  
  // 重置表单验证
  if (planFormRef.value) {
    planFormRef.value.clearValidate()
  }
  
  // 填充表单数据
  addform.id = row.id;
  addform.user_id = row.user_id;
  addform.career_id = row.career_id;
  addform.plan_name = row.plan_name;
  addform.progress = row.progress || 0;
  addform.status = row.status || 0;
  addform.start_time = row.start_time;
  addform.end_time = row.end_time;
}

function addplan() {
  dialogTitle.value = '新增学习计划'
  dialogVisible.value = true
  resetForm()
}

function resetForm() {
  addform.id = ''
  addform.user_id = ''
  addform.career_id = ''
  addform.plan_name = ''
  addform.progress = 0
  addform.status = 0
  addform.start_time = null
  addform.end_time = null
  
  if (planFormRef.value) {
    planFormRef.value.clearValidate()
  }
}

function updatelearnplan() {
  planFormRef.value?.validate((valid) => {
    if (!valid) {
      ElMessage.error('请填写完整的计划信息')
      return
    }

    submitting.value = true

    const params = {
      user_id: Number(addform.user_id),
      career_id: Number(addform.career_id),
      plan_name: addform.plan_name.trim(),
      progress: Number(addform.progress),
      status: Number(addform.status),
      start_time: addform.start_time,
      end_time: addform.end_time
    };

    let url, successMessage, errorMessage
    
    if (dialogTitle.value === '新增学习计划') {
      url = `${BASE_URL}/adduserplan`
      successMessage = '新增成功'
      errorMessage = '新增失败'
    } else {
      params.id = Number(addform.id)
      url = `${BASE_URL}/updateuserplan`
      successMessage = '修改成功'
      errorMessage = '修改失败'
    }

    axios({
      method: 'get',
      url: url,
      params: params
    }).then(res => {
      const response = res.data
      if (response.code === 0 || response.msg === '添加成功' || response.msg === '修改成功') {
        ElMessage.success(successMessage)
        getdata()
        dialogVisible.value = false
        resetForm()
      } else {
        ElMessage.error(`${errorMessage}：${response.msg || '未知错误'}`)
      }
    }).catch(err => {
      console.error(errorMessage + ':', err)
      ElMessage.error(errorMessage)
    }).finally(() => {
      submitting.value = false
    })
  })
}

// 美化相关函数
function getProgressColor(progress) {
  if (progress >= 80) return '#409EFF';  // 蓝色
  if (progress >= 50) return '#e6a23c';  // 橙色
  return '#f56c6c';  // 红色
}

function getProgressClass(progress) {
  if (progress >= 80) return 'progress-high'
  if (progress >= 50) return 'progress-medium'
  return 'progress-low'
}

function getStatusType(status) {
  const typeMap = {
    0: 'info',    // 未开始
    1: 'primary', // 进行中
    2: 'success', // 已完成
    3: 'warning'  // 已暂停
  };
  return typeMap[status] || 'info';
}

function getStatusText(status) {
  const textMap = {
    0: '未开始',
    1: '进行中',
    2: '已完成',
    3: '已暂停'
  };
  return textMap[status] || '未知';
}

function formatDisplayDate(dateString) {
  if (!dateString) return ''
  const date = new Date(dateString)
  return date.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    hour12: false
  }).replace(/\//g, '-')
}
</script>

<style scoped>
.plan-management {
  padding: 20px;
  background: #f5f7fa;
  min-height: 100vh;
}

/* 头部区域样式 */
.header-container {
  background: linear-gradient(135deg, #36D1DC 0%, #5B86E5 100%);
  border-radius: 16px;
  padding: 32px;
  margin-bottom: 24px;
  color: white;
  box-shadow: 0 8px 32px rgba(102, 126, 234, 0.3);
}

.header-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.title-section .page-title {
  font-size: 32px;
  font-weight: 700;
  margin: 0 0 8px 0;
  color: white;
}

.title-section .page-subtitle {
  font-size: 16px;
  opacity: 0.9;
  margin: 0;
  color: rgba(255, 255, 255, 0.9);
}

/* 统计数据样式 */
.header-stats {
  display: flex;
  gap: 24px;
}

.stat-item {
  text-align: center;
  background: rgba(255, 255, 255, 0.1);
  padding: 16px 24px;
  border-radius: 12px;
  backdrop-filter: blur(10px);
  border: 1px solid rgba(255, 255, 255, 0.2);
  transition: all 0.3s ease;
}

.stat-item:hover {
  background: rgba(255, 255, 255, 0.15);
  transform: translateY(-2px);
}

.stat-number {
  font-size: 28px;
  font-weight: 700;
  color: white;
  margin-bottom: 4px;
}

.stat-label {
  font-size: 14px;
  color: rgba(255, 255, 255, 0.8);
  font-weight: 500;
}

/* 搜索区域样式 */
.search-card {
  margin-bottom: 20px;
  border-radius: 8px;
  border: 1px solid #e4e7ed;
}

.search-content {
  padding: 20px;
}

/* 表格区域样式 */
.table-card {
  border-radius: 8px;
  border: 1px solid #e4e7ed;
}

.table-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 20px;
  border-bottom: 1px solid #e4e7ed;
}

.table-title {
  font-size: 18px;
  font-weight: 600;
  color: #303133;
}

.add-user-btn {
  border-radius: 8px;
  padding: 10px 20px;
  font-weight: 600;
  transition: all 0.3s ease;
}

.add-user-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(64, 158, 255, 0.4);
}

.user-count-tag {
  border-radius: 20px;
  padding: 6px 16px;
  font-weight: 600;
  background: linear-gradient(135deg, #f0f9ff 0%, #e0f2fe 100%);
  border: 1px solid #bae6fd;
  color: #0369a1;
}

/* 表格样式 */
.username {
  font-weight: 600;
  color: #303133;
}

.email-cell {
  display: flex;
  align-items: center;
}

.career-name {
  font-weight: 500;
  color: #409EFF;
}

.progress-container {
  display: flex;
  flex-direction: column;
  align-items: center;
}

.progress-text {
  font-size: 12px;
  color: #606266;
  font-weight: 500;
}

.status-tag {
  display: inline-flex;
  align-items: center;
  font-weight: 500;
}

.time-cell {
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  color: #606266;
}

.no-data {
  color: #999;
  font-style: italic;
}

/* 进度圆圈样式 */
.progress-preview {
  margin-left: 10px;
}

.progress-circle {
  width: 50px;
  height: 50px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  font-weight: 700;
  font-size: 14px;
}

.progress-high {
  background: linear-gradient(135deg, #36D1DC 0%, #5B86E5 100%);
}

.progress-medium {
  background: linear-gradient(135deg, #e6a23c 0%, #d97706 100%);
}

.progress-low {
  background: linear-gradient(135deg, #f56c6c 0%, #dc2626 100%);
}

/* 操作按钮样式 */
.operation-btns {
  display: flex;
  justify-content: center;
  gap: 8px;
}

.action-btn {
  border-radius: 6px;
  font-weight: 500;
  transition: all 0.3s ease;
}

.action-btn:hover {
  transform: translateY(-1px);
}

/* 分页样式 */
.pagination-container {
  margin-top: 20px;
  display: flex;
  justify-content: center;
}

/* 弹窗样式 */
.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}

.form-tip {
  font-size: 12px;
  color: #999;
  margin-top: 4px;
  line-height: 1.4;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .header-content {
    flex-direction: column;
    gap: 20px;
    text-align: center;
  }

  .header-stats {
    width: 100%;
    flex-wrap: wrap;
    justify-content: center;
    gap: 12px;
  }

  .stat-item {
    padding: 12px 16px;
    min-width: 120px;
  }

  .stat-number {
    font-size: 24px;
  }

  .title-section .page-title {
    font-size: 28px;
  }

  .table-header {
    flex-direction: column;
    gap: 12px;
    align-items: stretch;
  }

  .operation-btns {
    flex-direction: column;
    gap: 4px;
  }

  .action-btn {
    width: 100%;
  }
}
</style>