<template>
  <div class="assessment-management">
    <!-- 头部区域 -->
    <div class="header-container">
      <div class="header-content">
        <div class="title-section">
          <h1 class="page-title">
            <el-icon style="margin-right: 12px; vertical-align: middle;"><Document /></el-icon>
            用户测评管理
          </h1>
          <p class="page-subtitle">管理系统用户的测评记录和设备信息</p>
        </div>
        <div class="header-stats">
          <div class="stat-item">
            <div class="stat-number">{{ total }}</div>
            <div class="stat-label">总记录数</div>
          </div>
          <div class="stat-item">
            <div class="stat-number">{{ completedAssessments }}</div>
            <div class="stat-label">已完成</div>
          </div>
          <div class="stat-item">
            <div class="stat-number">{{ processingAssessments }}</div>
            <div class="stat-label">进行中</div>
          </div>
          <div class="stat-item">
            <div class="stat-number">{{ pendingAssessments }}</div>
            <div class="stat-label">待评估</div>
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
              placeholder="请输入用户姓名搜索测评记录" 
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
              搜索用户
            </el-button>
          </el-col>
        </el-row>
      </div>
    </el-card>

    <!-- 数据表格 -->
    <el-card class="table-card" shadow="never">
      <template #header>
        <div class="table-header">
          <span class="table-title">用户测评列表</span>
          <div class="table-actions">
            <el-button type="primary" @click="addassess" :icon="Plus" class="add-user-btn">
              新增测评
            </el-button>
            <el-tag type="info" size="large" class="user-count-tag">
              共 {{ total }} 条记录
            </el-tag>
          </div>
        </div>
      </template>

      <el-table
        :data="assesslist"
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
        <el-table-column prop="id" label="测评ID" width="90" align="center">
          <template #default="scope">
            <span class="assessment-id">{{ scope.row.assessment_id || scope.row.id }}</span>
          </template>
        </el-table-column>
        
        <el-table-column label="用户头像" width="80" align="center">
          <template #default="scope">
            <div class="avatar-container">
              <el-avatar 
                :src="getAvatarUrl(scope.row.user?.avatar)" 
                :size="36"
                class="table-avatar"
                @error="handleAvatarError"
              >
                <span v-if="scope.row.user?.username" class="avatar-text">
                  {{ scope.row.user.username.charAt(0).toUpperCase() }}
                </span>
                <el-icon v-else><User /></el-icon>
              </el-avatar>
            </div>
          </template>
        </el-table-column>
        
        <el-table-column label="用户信息" min-width="180">
          <template #default="scope">
            <div class="user-info-cell">
              <div class="username">{{ scope.row.user?.username || '-' }}</div>
              <div class="email" title="点击复制">
                <el-icon style="margin-right: 4px; font-size: 12px;"><Message /></el-icon>
                {{ scope.row.user?.email || '-' }}
              </div>
              <div class="age" v-if="scope.row.user?.age">
                <el-icon><UserFilled /></el-icon>
                <span>{{ scope.row.user.age }}岁</span>
              </div>
            </div>
          </template>
        </el-table-column>
        
        <el-table-column prop="assessment_type" label="评估类型" width="120" align="center">
          <template #default="scope">
            <el-tag v-if="scope.row.assessment_type" type="primary" effect="light" size="small">
              {{ scope.row.assessment_type }}
            </el-tag>
            <span v-else class="no-data">-</span>
          </template>
        </el-table-column>
        
        <el-table-column label="设备信息" width="140" align="center">
          <template #default="scope">
            <div class="device-info">
              <el-tag v-if="scope.row.device_type" type="info" effect="light" size="small" class="device-tag">
                {{ scope.row.device_type }}
              </el-tag>
              <div v-if="scope.row.ip_address" class="ip-address" title="IP地址">
                <small>{{ scope.row.ip_address }}</small>
              </div>
              <span v-else-if="!scope.row.device_type" class="no-data">-</span>
            </div>
          </template>
        </el-table-column>
        
        <el-table-column label="评估状态" width="100" align="center">
          <template #default="scope">
            <el-tag 
              :type="getStatusType(scope.row.assessment_status)" 
              effect="light"
              class="status-tag"
              size="small"
            >
              <el-icon v-if="getStatusLabel(scope.row.assessment_status) === '已完成'" style="margin-right: 2px; font-size: 12px;"><CircleCheck /></el-icon>
              <el-icon v-else-if="getStatusLabel(scope.row.assessment_status) === '进行中'" style="margin-right: 2px; font-size: 12px;"><Loading /></el-icon>
              <el-icon v-else style="margin-right: 2px; font-size: 12px;"><Clock /></el-icon>
              {{ getStatusLabel(scope.row.assessment_status) }}
            </el-tag>
          </template>
        </el-table-column>
        
        <el-table-column prop="create_time" label="创建时间" width="160" align="center">
          <template #default="scope">
            <span v-if="scope.row.create_time" class="create-time">
              {{ formatDateTime(scope.row.create_time) }}
            </span>
            <span v-else class="no-data">-</span>
          </template>
        </el-table-column>
        
        <el-table-column label="操作" width="220" align="center" fixed="right">
          <template #default="scope">
            <div class="operation-btns">
              <el-button
                size="small"
                type="primary"
                plain
                @click="handleView(scope.row)"
                :icon="View"
                class="action-btn"
              >
                详情
              </el-button>
              <el-button
                size="small"
                type="warning"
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
                @click="handleDelete(scope.row.assessment_id || scope.row.id)"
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

    <!-- 测评详情弹窗 -->
    <el-dialog
      v-model="detailDialogVisible"
      title="测评详细信息"
      width="70%"
      :close-on-click-modal="false"
    >
      <div v-if="selectedAssessment" class="assessment-detail-container">
        <!-- 测评头部信息 -->
        <div class="assessment-header">
          <div class="assessment-icon">
            <el-icon><Document /></el-icon>
          </div>
          <div class="assessment-basic-info">
            <h3>测评记录 #{{ selectedAssessment.assessment_id || selectedAssessment.id }}</h3>
            <p>创建时间：{{ formatDateTime(selectedAssessment.create_time) || '-' }}</p>
          </div>
        </div>

        <!-- 用户信息 -->
        <el-descriptions title="用户信息" :column="2" border style="margin-top: 20px;">
          <el-descriptions-item label="用户ID">{{ selectedAssessment.user_id || '-' }}</el-descriptions-item>
          <el-descriptions-item label="用户名">{{ selectedAssessment.user?.username || '-' }}</el-descriptions-item>
          <el-descriptions-item label="邮箱">{{ selectedAssessment.user?.email || '-' }}</el-descriptions-item>
          <el-descriptions-item label="年龄">{{ selectedAssessment.user?.age || '-' }}</el-descriptions-item>
        </el-descriptions>

        <!-- 测评信息 -->
        <el-descriptions title="测评信息" :column="2" border style="margin-top: 20px;">
          <el-descriptions-item label="测评类型">{{ selectedAssessment.assessment_type || '-' }}</el-descriptions-item>
          <el-descriptions-item label="测评状态">
            <el-tag :type="getStatusType(selectedAssessment.assessment_status)" size="small">
              {{ getStatusLabel(selectedAssessment.assessment_status) }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="设备类型">{{ selectedAssessment.device_type || '-' }}</el-descriptions-item>
          <el-descriptions-item label="IP地址">{{ selectedAssessment.ip_address || '-' }}</el-descriptions-item>
        </el-descriptions>
      </div>
    </el-dialog>

    <!-- 新增/编辑弹窗 -->
    <el-dialog
      v-model="dialogVisible"
      :title="isadd ? '新增用户测评' : '编辑用户测评'"
      width="500px"
      :close-on-click-modal="false"
      @close="resetForm"
    >
      <el-form
        ref="formRef"
        :model="addform"
        :rules="formRules"
        label-width="100px"
        size="default"
        style="max-width: 400px"
      >
        <el-form-item label="测评ID" v-if="!isadd">
          <el-input v-model="addform.id" disabled />
        </el-form-item>
        
        <el-form-item label="用户ID" prop="user_id">
          <el-input 
            v-model="addform.user_id" 
            placeholder="请输入用户ID"
            clearable
          />
        </el-form-item>

        <el-form-item label="测评类型" prop="assessment_type">
          <el-select
            v-model="addform.assessment_type"
            placeholder="请选择测评类型"
            style="width: 100%"
          >
            <el-option label="能力测评" value="能力测评" />
            <el-option label="性格测试" value="性格测试" />
            <el-option label="职业兴趣" value="职业兴趣" />
            <el-option label="技能评估" value="技能评估" />
          </el-select>
        </el-form-item>

        <el-form-item label="设备类型">
          <el-select
            v-model="addform.device_type"
            placeholder="请选择设备类型"
            style="width: 100%"
          >
            <el-option label="手机" value="手机" />
            <el-option label="平板" value="平板" />
            <el-option label="电脑" value="电脑" />
            <el-option label="智能穿戴" value="智能穿戴" />
          </el-select>
        </el-form-item>

        <el-form-item label="IP地址">
          <el-input 
            v-model="addform.ip_address" 
            placeholder="请输入IP地址"
            clearable
          />
        </el-form-item>

        <el-form-item label="评估状态">
          <el-select
            v-model="addform.assessment_status"
            placeholder="请选择评估状态"
            style="width: 100%"
          >
            <el-option label="待评估" value="待评估" />
            <el-option label="进行中" value="进行中" />
            <el-option label="已完成" value="已完成" />
            <el-option label="已取消" value="已取消" />
          </el-select>
        </el-form-item>
      </el-form>

      <template #footer>
        <span class="dialog-footer">
          <el-button @click="dialogVisible = false">取消</el-button>
          <el-button
            type="primary"
            @click="updateassess"
            :loading="submitting"
          >
            {{ isadd ? '确认添加' : '确认修改' }}
          </el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import axios from 'axios';
import { ref, onMounted, reactive } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import {
  Search, Plus, Edit, Delete, View, Document,
  User, UserFilled, CircleCheck, Loading, Clock, Message
} from '@element-plus/icons-vue';

const loading = ref(false);
const completedAssessments = ref(0);
const processingAssessments = ref(0);
const pendingAssessments = ref(0);
const submitting = ref(false);

onMounted(() => {
  getdata();
});

const assesslist = ref([]);
const total = ref(0);
const pageSize = ref(10);
const currentPage = ref(1);
const name = ref('');

const BASE_URL = 'http://127.0.0.1:8080';

function getdata() {
  loading.value = true;
  axios({
    method: 'get',
    url: `${BASE_URL}/assessmentbypage`,
    params: {
      pageNum: currentPage.value,
      pageSize: pageSize.value
    }
  }).then(res => {
    console.log('获取测评数据:', res.data); // 调试日志
    const data = res.data.data || {};
    assesslist.value = data.list || [];
    total.value = data.total || 0;
    
    updateStatistics();
  }).catch(err => {
    console.error('获取数据失败:', err);
    ElMessage.error('获取测评数据失败');
  }).finally(() => {
    loading.value = false;
  });
}

function updateStatistics() {
  completedAssessments.value = assesslist.value.filter(item => 
    item.assessment_status === '已完成' || item.assessment_status === 'COMPLETED'
  ).length;
  
  processingAssessments.value = assesslist.value.filter(item => 
    item.assessment_status === '进行中' || item.assessment_status === 'IN_PROGRESS'
  ).length;
  
  pendingAssessments.value = assesslist.value.filter(item => 
    item.assessment_status === '待评估' || item.assessment_status === 'UNFINISHED' || !item.assessment_status
  ).length;
}

function searchbyname() {
  if (!name.value.trim()) {
    getdata();
    return;
  }
  
  loading.value = true;
  axios({
    method: 'get',
    url: `${BASE_URL}/assessmentlistbyname`,
    params: {
      name: name.value.trim()
    }
  }).then(res => {
    console.log('搜索测评数据:', res.data); // 调试日志
    assesslist.value = res.data.data || [];
    total.value = assesslist.value.length;
    updateStatistics();
    ElMessage.success(`搜索到 ${assesslist.value.length} 条记录`);
  }).catch(err => {
    console.error('搜索失败:', err);
    ElMessage.error('搜索失败');
  }).finally(() => {
    loading.value = false;
  });
}

// 格式化时间显示
function formatDateTime(dateTime) {
  if (!dateTime) return '-';

  try {
    const date = new Date(dateTime);
    if (isNaN(date.getTime())) return String(dateTime);

    // 统一按本地时区展示，避免出现“今天变明天”的错位
    const y = date.getFullYear();
    const m = String(date.getMonth() + 1).padStart(2, '0');
    const d = String(date.getDate()).padStart(2, '0');
    const hh = String(date.getHours()).padStart(2, '0');
    const mm = String(date.getMinutes()).padStart(2, '0');
    const ss = String(date.getSeconds()).padStart(2, '0');
    return `${y}/${m}/${d} ${hh}:${mm}:${ss}`;
  } catch (error) {
    console.error('时间格式化错误:', error, dateTime);
    return String(dateTime);
  }
}

function getAvatarUrl(avatar) {
  if (!avatar) {
    return null;
  }
  return `${BASE_URL}${avatar}`;
}

function handleAvatarError(e) {
  e.target.style.display = 'none';
}

function getStatusLabel(status) {
  if (!status) return '待评估';
  const s = String(status).toUpperCase();
  if (s === 'COMPLETED' || status === '已完成') return '已完成';
  if (s === 'IN_PROGRESS' || status === '进行中') return '进行中';
  if (s === 'UNFINISHED' || s === 'PENDING' || status === '待评估') return '待评估';
  if (s === 'CANCELLED' || status === '已取消') return '已取消';
  return String(status);
}

function getStatusType(status) {
  const label = getStatusLabel(status);
  const statusMap = {
    '已完成': 'success',
    '进行中': 'warning',
    '待评估': 'primary',
    '已取消': 'danger'
  };
  return statusMap[label] || 'info';
}

function handleCurrentChange(page) {
  currentPage.value = page;
  getdata();
}

function handleSizeChange(size) {
  pageSize.value = size;
  currentPage.value = 1;
  getdata();
}

function handleDelete(assessmentId) {
  if (!assessmentId) return ElMessage.error('测评ID无效');

  ElMessageBox.confirm(
    '确定要删除这个测评记录吗？此操作将永久删除测评数据，且不可恢复。',
    '删除确认',
    {
      confirmButtonText: '确定删除',
      cancelButtonText: '取消',
      type: 'warning',
      confirmButtonClass: 'el-button--danger',
      center: true
    }
  ).then(() => {
    axios({
      method: 'get',
      url: `${BASE_URL}/deleteassessmentbyid`,
      params: {
        id: assessmentId
      }
    }).then(res => {
      const responseBody = res.data;
      if (responseBody.code === 0 || responseBody.success) {
        ElMessage.success('删除成功');
        getdata();
      } else {
        ElMessage.error('删除失败：' + (responseBody.msg || ''));
      }
    }).catch(err => {
      console.error('删除失败:', err);
      console.error('删除失败详情:', err.response?.data);
      ElMessage.error(`删除失败: ${err.response?.data?.msg || err.message}`);
    });
  }).catch(() => {
    // 用户取消删除
  });
}

const detailDialogVisible = ref(false);
const selectedAssessment = ref(null);

function handleView(row) {
  selectedAssessment.value = row;
  detailDialogVisible.value = true;
}

const dialogVisible = ref(false);
const addform = reactive({
  id: '',
  user_id: '',
  assessment_type: '',
  device_type: '',
  ip_address: '',
  assessment_status: '待评估'
});
const isadd = ref(false);
const formRef = ref(null);

// 表单验证规则
const formRules = {
  user_id: [
    { required: true, message: '请输入用户ID', trigger: 'blur' },
    { pattern: /^\d+$/, message: '用户ID必须为数字', trigger: 'blur' }
  ],
  assessment_type: [
    { required: true, message: '请选择测评类型', trigger: 'change' }
  ]
};

function handleEdit(row) {
  console.log('编辑行数据:', row); // 调试日志
  isadd.value = false;
  dialogVisible.value = true;
  
  // 填充数据
  addform.id = row.assessment_id || row.id || '';
  addform.user_id = row.user_id || '';
  addform.assessment_type = row.assessment_type || '';
  addform.device_type = row.device_type || '';
  addform.ip_address = row.ip_address || '';
  addform.assessment_status = row.assessment_status || '待评估';
  
  // 清除验证
  if (formRef.value) {
    formRef.value.clearValidate();
  }
}

function addassess() {
  isadd.value = true;
  dialogVisible.value = true;
  
  // 重置表单
  resetForm();
  addform.assessment_status = '待评估';
  
  // 清除验证
  if (formRef.value) {
    formRef.value.clearValidate();
  }
}

function resetForm() {
  if (isadd.value) {
    addform.id = '';
    addform.user_id = '';
    addform.assessment_type = '';
    addform.device_type = '';
    addform.ip_address = '';
    addform.assessment_status = '待评估';
  }
  
  if (formRef.value) {
    formRef.value.clearValidate();
  }
}

function updateassess() {
  formRef.value.validate((valid) => {
    if (!valid) {
      ElMessage.error('请填写完整信息');
      return;
    }
    
    submitting.value = true;
    
    const params = {
      user_id: addform.user_id,
      assessment_type: addform.assessment_type,
      device_type: addform.device_type,
      ip_address: addform.ip_address,
      assessment_status: addform.assessment_status
    };
    
    if (!isadd.value) {
      params.id = addform.id;
    }
    
    const url = isadd.value ? 'addassessment' : 'updateassessment';
    const method = 'get';
    
    console.log('提交数据:', params); // 调试日志
    
    axios({
      method: method,
      url: `${BASE_URL}/${url}`,
      params: params
    }).then(res => {
      console.log('提交响应:', res.data); // 调试日志
      const responseBody = res.data;
      if (responseBody.code === 0 || responseBody.success) {
        ElMessage.success(isadd.value ? '新增成功' : '修改成功');
        dialogVisible.value = false;
        getdata();
        resetForm();
      } else {
        ElMessage.error('操作失败：' + (responseBody.msg || ''));
      }
    }).catch(err => {
      console.error('提交失败:', err);
      ElMessage.error('提交失败');
    }).finally(() => {
      submitting.value = false;
    });
  });
}
</script>

<style scoped>
.assessment-management {
  padding: 20px;
  background: #f5f7fa;
  min-height: 100vh;
  overflow-x: auto; /* 添加水平滚动 */
}

/* 头部区域样式 - 与用户管理页面保持一致 */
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
  display: flex;
  align-items: center;
}

.title-section .page-subtitle {
  font-size: 16px;
  opacity: 0.9;
  margin: 0;
  color: rgba(255, 255, 255, 0.9);
}

/* 统计数据样式 - 与用户管理页面保持一致 */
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

/* 搜索区域样式 - 与用户管理页面保持一致 */
.search-card {
  margin-bottom: 20px;
  border-radius: 8px;
  border: 1px solid #e4e7ed;
}

.search-content {
  padding: 20px;
}

/* 表格区域样式 - 与用户管理页面保持一致 */
.table-card {
  border-radius: 8px;
  border: 1px solid #e4e7ed;
  min-width: 1200px; /* 设置最小宽度防止内容挤压 */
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

.table-actions {
  display: flex;
  align-items: center;
  gap: 16px;
}

/* 操作按钮样式 - 与用户管理页面保持一致 */
.operation-btns {
  display: flex;
  justify-content: center;
  gap: 8px;
  flex-wrap: nowrap; /* 防止换行 */
  min-width: 200px; /* 确保操作列有足够宽度 */
}

.action-btn {
  border-radius: 6px;
  font-weight: 500;
  transition: all 0.3s ease;
  padding: 5px 10px;
  font-size: 12px;
  white-space: nowrap; /* 防止文字换行 */
}

.action-btn:hover {
  transform: translateY(-1px);
}

/* 新增按钮样式 */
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

/* 计数标签样式 */
.user-count-tag {
  border-radius: 20px;
  padding: 6px 16px;
  font-weight: 600;
  background: linear-gradient(135deg, #f0f9ff 0%, #e0f2fe 100%);
  border: 1px solid #bae6fd;
  color: #0369a1;
}

/* 用户信息单元格样式 */
.user-info-cell {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 150px;
}

.username {
  font-weight: 600;
  color: #303133;
  font-size: 14px;
}

.email {
  font-size: 12px;
  color: #909399;
  display: flex;
  align-items: center;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.age {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: #606266;
  margin-top: 2px;
}

.age .el-icon {
  font-size: 12px;
}

/* 设备信息样式 */
.device-info {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  min-width: 120px;
}

.device-tag {
  font-weight: 500;
  white-space: nowrap;
}

.ip-address {
  font-size: 11px;
  color: #909399;
  white-space: nowrap;
}

/* 头像样式 */
.avatar-container {
  display: flex;
  justify-content: center;
  align-items: center;
}

.table-avatar {
  border: 2px solid #fff;
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.1);
  transition: all 0.3s ease;
  background: linear-gradient(135deg, #36D1DC 0%, #5B86E5 100%);
  color: white;
  font-weight: 600;
  display: flex;
  align-items: center;
  justify-content: center;
}

.avatar-text {
  font-size: 16px;
  font-weight: 600;
}

.table-avatar:hover {
  transform: scale(1.05);
  box-shadow: 0 4px 10px rgba(0, 0, 0, 0.15);
}

/* 状态标签样式 */
.status-tag {
  display: inline-flex;
  align-items: center;
  font-weight: 500;
  white-space: nowrap;
}

/* 创建时间样式 */
.create-time {
  font-size: 12px;
  color: #606266;
  white-space: nowrap;
}

/* 测评ID样式 */
.assessment-id {
  font-weight: 600;
  color: #303133;
}

/* 无数据样式 */
.no-data {
  color: #909399;
  font-style: italic;
  font-size: 12px;
}

/* 分页样式 */
.pagination-container {
  margin-top: 20px;
  display: flex;
  justify-content: center;
  padding: 20px 0;
}

/* 弹窗样式 */
.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}

/* 测评详情样式 */
.assessment-detail-container {
  padding: 10px 0;
}

.assessment-header {
  display: flex;
  align-items: center;
  gap: 20px;
  padding: 20px;
  background: linear-gradient(135deg, #f8fafc 0%, #f1f5f9 100%);
  border-radius: 12px;
  margin-bottom: 20px;
}

.assessment-icon {
  width: 60px;
  height: 60px;
  border-radius: 12px;
  background: linear-gradient(135deg, #36D1DC 0%, #5B86E5 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  font-size: 28px;
}

.assessment-basic-info {
  flex: 1;
}

.assessment-basic-info h3 {
  margin: 0 0 8px 0;
  font-size: 24px;
  font-weight: 700;
  color: #1f2937;
}

.assessment-basic-info p {
  margin: 0;
  font-size: 16px;
  color: #6b7280;
}

.assessment-detail-container :deep(.el-descriptions__title) {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 16px;
}

/* 响应式设计 */
@media (max-width: 1200px) {
  .assessment-management {
    overflow-x: auto;
  }
  
  .table-card {
    min-width: 1100px;
  }
}

@media (max-width: 768px) {
  .header-content {
    flex-direction: column;
    gap: 20px;
    text-align: center;
  }

  .header-stats {
    width: 100%;
    justify-content: space-around;
    gap: 12px;
  }

  .stat-item {
    padding: 12px 16px;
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

  .table-actions {
    flex-direction: column;
    align-items: stretch;
  }

  .operation-btns {
    flex-direction: column;
    gap: 4px;
  }

  .action-btn {
    width: 100%;
  }

  .assessment-header {
    flex-direction: column;
    text-align: center;
    gap: 16px;
  }

  .assessment-icon {
    align-self: center;
  }

  .assessment-basic-info h3 {
    font-size: 20px;
  }
}

@media (max-width: 480px) {
  .header-stats {
    flex-direction: column;
    gap: 8px;
  }

  .stat-item {
    width: 100%;
  }
}
</style>