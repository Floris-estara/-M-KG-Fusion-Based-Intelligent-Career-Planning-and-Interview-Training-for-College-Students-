<template>
  <div class="user-management">
    <!-- 头部区域 -->
    <div class="header-container">
      <div class="header-content">
        <div class="title-section">
          <h1 class="page-title">
            <el-icon style="margin-right: 12px; vertical-align: middle;"><User /></el-icon>
            用户管理
          </h1>
          <p class="page-subtitle">管理系统所有用户账号、基本信息和详细资料</p>
        </div>
        <div class="header-stats">
          <div class="stat-item">
            <div class="stat-number">{{ total }}</div>
            <div class="stat-label">总用户数</div>
          </div>
          <div class="stat-item">
            <div class="stat-number">{{ completedUsers }}</div>
            <div class="stat-label">已完善资料</div>
          </div>
          <div class="stat-item">
            <div class="stat-number">{{ pendingUsers }}</div>
            <div class="stat-label">待完善资料</div>
          </div>
          <div class="stat-item">
            <div class="stat-number">{{ disabledUsers }}</div>
            <div class="stat-label">已禁用用户</div>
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
              placeholder="请输入用户姓名进行搜索" 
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
          <span class="table-title">用户账号列表</span>
          <div class="table-actions">
            <el-button type="primary" @click="handleAdd" :icon="Plus" class="add-user-btn">
              新增用户
            </el-button>
            <el-tag type="info" size="large" class="user-count-tag">
              共 {{ total }} 个用户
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
        <el-table-column prop="user_id" label="用户ID" width="80" align="center" />
        <el-table-column label="头像" width="80" align="center">
          <template #default="scope">
            <el-avatar
              :size="32"
              :src="getUserAvatar(scope.row.avatar)"
              class="table-avatar"
              @error="handleAvatarError"
            >
              <el-icon><User /></el-icon>
            </el-avatar>
          </template>
        </el-table-column>
        <el-table-column prop="username" label="用户名" width="100">
          <template #default="scope">
            <span class="username">{{ scope.row.username }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="email" label="邮箱" min-width="250" show-overflow-tooltip>
          <template #default="scope">
            <div class="email-cell">
              <el-icon style="margin-right: 6px; color: #409EFF; font-size: 14px;"><Message /></el-icon>
              <span>{{ scope.row.email }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="role" label="角色" width="80" align="center">
          <template #default="scope">
            <el-tag v-if="scope.row.role && scope.row.role !== '普通用户'" type="primary" effect="light" size="small">
              {{ scope.row.role }}
            </el-tag>
            <el-tag v-else type="info" effect="light" size="small">
              普通
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="用户状态" width="100" align="center">
          <template #default="scope">
            <el-tag v-if="scope.row.status === 'disabled' || scope.row.status === 0" type="danger" effect="light" class="status-tag" size="small">
              <el-icon style="margin-right: 2px; font-size: 12px;"><Lock /></el-icon>
              已禁用
            </el-tag>
            <el-tag v-else type="success" effect="light" class="status-tag" size="small">
              <el-icon style="margin-right: 2px; font-size: 12px;"><Unlock /></el-icon>
              正常
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="资料状态" width="100" align="center">
          <template #default="scope">
            <el-tag v-if="scope.row.detail" type="success" effect="light" size="small">
              <el-icon style="margin-right: 2px; font-size: 12px;"><Check /></el-icon>
              已完善
            </el-tag>
            <el-tag v-else type="warning" effect="light" size="small">
              <el-icon style="margin-right: 2px; font-size: 12px;"><Clock /></el-icon>
              待完善
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="260" fixed="right" align="center">
          <template #default="scope">
            <div class="operation-btns">
              <el-button
                size="small"
                type="info"
                plain
                @click="handleViewDetail(scope.row)"
                :icon="View"
                class="action-btn"
              >
                详情
              </el-button>
              <el-button
                size="small"
                :type="scope.row.status === 'disabled' || scope.row.status === 0 ? 'success' : 'warning'"
                plain
                @click="handleToggleUser(scope.row)"
                :icon="scope.row.status === 'disabled' || scope.row.status === 0 ? 'Unlock' : 'Lock'"
                class="action-btn"
              >
                {{ scope.row.status === 'disabled' || scope.row.status === 0 ? '启用' : '禁用' }}
              </el-button>
              <el-button
                size="small"
                type="danger"
                plain
                @click="handleDelete(scope.row.user_id)"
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

  
    <!-- 用户详情弹窗 -->
    <el-dialog
      v-model="detailDialogVisible"
      title="用户详细信息"
      width="80%"
      :close-on-click-modal="false"
    >
      <div v-if="selectedUserDetail" class="user-detail-container">
        <!-- 用户头像和基本信息 -->
        <div class="user-header">
          <el-avatar
            :size="80"
            :src="getUserAvatar(selectedUserDetail.avatar)"
            class="detail-avatar"
            @error="handleAvatarError"
          >
            <el-icon style="font-size: 40px;"><User /></el-icon>
          </el-avatar>
          <div class="user-basic-info">
            <h3>{{ selectedUserDetail.username }}</h3>
            <p>{{ selectedUserDetail.email }}</p>
            <el-tag :type="selectedUserDetail.role ? 'primary' : 'info'" size="small">
              {{ selectedUserDetail.role || '普通用户' }}
            </el-tag>
          </div>
        </div>

        <!-- 详细信息 -->
        <el-descriptions title="基本信息" :column="2" border style="margin-top: 20px;">
          <el-descriptions-item label="用户ID">{{ selectedUserDetail.user_id }}</el-descriptions-item>
          <el-descriptions-item label="年龄">{{ selectedUserDetail.age || '-' }}</el-descriptions-item>
          <el-descriptions-item label="角色">{{ selectedUserDetail.role || '普通用户' }}</el-descriptions-item>
          <el-descriptions-item label="注册时间">{{ selectedUserDetail.create_time || '-' }}</el-descriptions-item>
        </el-descriptions>

        <!-- 详细信息（如果有） -->
        <el-descriptions v-if="selectedUserDetail.detail" title="详细信息" :column="2" border style="margin-top: 20px;">
          <el-descriptions-item label="角色类型">{{ selectedUserDetail.detail.role_type || '-' }}</el-descriptions-item>
          <el-descriptions-item label="教育背景">{{ selectedUserDetail.detail.education_background || '-' }}</el-descriptions-item>
          <el-descriptions-item label="实习经历">{{ selectedUserDetail.detail.internship_experience || '-' }}</el-descriptions-item>
          <el-descriptions-item label="专业证书">{{ selectedUserDetail.detail.professional_cert || '-' }}</el-descriptions-item>
          <el-descriptions-item label="行业偏好" :span="2">{{ selectedUserDetail.detail.industry_preference || '-' }}</el-descriptions-item>
        </el-descriptions>

        <!-- 用户画像（如果有） -->
        <el-descriptions v-if="selectedUserDetail.portrait" title="用户画像" :column="1" border style="margin-top: 20px;">
          <el-descriptions-item label="能力评分">
            <el-rate :model-value="Math.floor(selectedUserDetail.portrait.ability_score / 20)" disabled show-score :score-template="`${selectedUserDetail.portrait.ability_score}分`" />
          </el-descriptions-item>
          <el-descriptions-item label="性格特质">{{ selectedUserDetail.portrait.personality_trait || '-' }}</el-descriptions-item>
          <el-descriptions-item label="发展建议">{{ selectedUserDetail.portrait.development_suggestion || '-' }}</el-descriptions-item>
          <el-descriptions-item label="综合分析">{{ selectedUserDetail.portrait.comprehensive_analysis || '-' }}</el-descriptions-item>
        </el-descriptions>
      </div>
    </el-dialog>

    <!-- 新增用户弹窗 -->
    <el-dialog
      v-model="addUserDialogVisible"
      title="新增用户"
      width="500px"
      :close-on-click-modal="false"
      @close="resetUserForm"
    >
      <el-form
        ref="userFormRef"
        :model="userForm"
        :rules="userRules"
        label-width="80px"
        size="default"
      >
        <el-form-item label="用户名" prop="username">
          <el-input
            v-model="userForm.username"
            placeholder="请输入用户名"
            :prefix-icon="User"
            clearable
          />
        </el-form-item>

        <el-form-item label="密码" prop="password">
          <el-input
            v-model="userForm.password"
            type="password"
            placeholder="请输入密码"
            show-password
            clearable
          />
        </el-form-item>

        <el-form-item label="确认密码" prop="confirmPassword">
          <el-input
            v-model="userForm.confirmPassword"
            type="password"
            placeholder="请再次输入密码"
            show-password
            clearable
          />
        </el-form-item>

        <el-form-item label="邮箱" prop="email">
          <el-input
            v-model="userForm.email"
            placeholder="请输入邮箱地址"
            :prefix-icon="Message"
            clearable
          />
        </el-form-item>

        <el-form-item label="年龄" prop="age">
          <el-input-number
            v-model="userForm.age"
            :min="1"
            :max="120"
            placeholder="请输入年龄"
            style="width: 100%"
          />
        </el-form-item>

        <el-form-item label="角色" prop="role">
          <el-select
            v-model="userForm.role"
            placeholder="请选择用户角色"
            style="width: 100%"
          >
            <el-option label="普通用户" value="普通用户" />
            <el-option label="管理员" value="管理员" />
          </el-select>
        </el-form-item>

        <el-form-item label="头像">
          <el-input
            v-model="userForm.avatar"
            placeholder="请输入头像URL（可选）"
            clearable
          >
            <template #append>
              <el-button @click="previewAvatar" :disabled="!userForm.avatar">
                预览
              </el-button>
            </template>
          </el-input>
          <div v-if="userForm.avatar" style="margin-top: 10px;">
            <el-avatar
              :size="60"
              :src="getUserAvatar(userForm.avatar)"
              @error="handleAvatarError"
            />
          </div>
        </el-form-item>
      </el-form>

      <template #footer>
        <span class="dialog-footer">
          <el-button @click="addUserDialogVisible = false">取消</el-button>
          <el-button
            type="primary"
            :loading="addUserLoading"
            @click="submitUserForm"
          >
            确认添加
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
  Search, Edit, Delete, Plus, View, User, Message, Check, Clock, Lock, Unlock
} from '@element-plus/icons-vue';

const loading = ref(false);
const completedUsers = ref(0);
const pendingUsers = ref(0);
const disabledUsers = ref(0);

onMounted(() => {
  getdata()
})
const planlist = ref([])
const total = ref(0)
const pageSize = ref(10)
const currentPage = ref(1)

const name = ref('')

function searchbyname() {
  loading.value = true;
  axios({
    method: 'get',
    url: 'http://127.0.0.1:8080/selectDetailbyname',
    params: {
      name: name.value
    }
  }).then(res => {
    planlist.value = res.data.data || []
    total.value = planlist.value.length
    ElMessage.success(`搜索到 ${planlist.value.length} 条记录`)
  }).catch(err => {
    console.error('获取数据失败:', err)
    ElMessage.error('搜索失败')
  }).finally(() => {
    loading.value = false;
  })
}

const BASE_URL = 'http://127.0.0.1:8080'

function getdata() {
  loading.value = true;
  axios({
    method: 'get',
    url: `${BASE_URL}/getUserList`,
    params: {
      pageNum: currentPage.value,
      pageSize: pageSize.value
    }
  }).then(res => {
    planlist.value = res.data.data.list || []
    total.value = res.data.data.total || 0

    // 计算统计数据
    updateStatistics()
  }).catch(err => {
    console.error('获取数据失败:', err)
    ElMessage.error('获取用户数据失败')
  }).finally(() => {
    loading.value = false;
  })
}

/**
 * 更新统计数据
 */
function updateStatistics() {
  completedUsers.value = planlist.value.filter(user => user.detail).length
  pendingUsers.value = planlist.value.filter(user => !user.detail).length
  disabledUsers.value = planlist.value.filter(user => user.status === 'disabled' || user.status === 0).length
}

/**
 * 获取用户头像URL
 */
function getUserAvatar(avatar) {
  if (!avatar) {
    return null
  }
  // 如果是完整URL，直接返回；否则拼接基础URL
  if (avatar.startsWith('http://') || avatar.startsWith('https://')) {
    return avatar
  }
  return `${BASE_URL}${avatar}`
}

/**
 * 处理头像加载失败
 */
function handleAvatarError(e) {
  // 当头像加载失败时，显示默认的用户图标
  e.target.style.display = 'none'
}

/**
 * 验证密码确认
 */
function validateConfirmPassword(rule, value, callback) {
  if (value !== userForm.password) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

/**
 * 提交新增用户表单
 */
function submitUserForm() {
  userFormRef.value.validate((valid) => {
    if (valid) {
      addUserLoading.value = true

      const userData = {
        username: userForm.username.trim(),
        password: userForm.password,
        email: userForm.email.trim(),
        age: userForm.age,
        role: userForm.role,
        avatar: userForm.avatar || `/avatars/default.png`
      }

      axios({
        method: 'post',
        url: `${BASE_URL}/addUser`,
        data: userData,
        headers: {
          'Content-Type': 'application/json'
        }
      }).then(res => {
        const responseBody = res.data
        if (responseBody.code === 0) {
          ElMessage.success('用户添加成功')
          addUserDialogVisible.value = false
          getdata() // 刷新用户列表
          // 重置表单
          resetUserForm()
        } else {
          ElMessage.error('添加失败：' + (responseBody.msg || ''))
        }
      }).catch(err => {
        console.error('添加用户失败:', err)
        ElMessage.error('添加失败，请检查网络连接')
      }).finally(() => {
        addUserLoading.value = false
      })
    } else {
      ElMessage.error('请填写完整的用户信息')
    }
  })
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

function handleDelete(userId) {
  ElMessageBox.confirm('确定要删除这个用户吗？此操作将同时删除该用户的所有相关数据，包括用户画像、测评记录、学习记录等，且不可恢复。', '删除确认', {
    confirmButtonText: '确定删除',
    cancelButtonText: '取消',
    type: 'warning',
    confirmButtonClass: 'el-button--danger',
    center: true
  }).then(() => {
    axios({
      method: 'post',
      url: `${BASE_URL}/deleteUser`,
      data: {
        user_id: userId
      },
      headers: {
        'Content-Type': 'application/json'
      }
    }).then(res => {
      const responseBody = res.data
      if (responseBody.code === 0) {
        ElMessage.success('用户删除成功')
        getdata()
      } else {
        ElMessage.error('删除失败：' + (responseBody.msg || ''))
      }
    }).catch(err => {
      console.error('删除失败:', err)
      ElMessage.error('删除失败')
    })
  }).catch(() => {
    // 用户取消删除
  })
}

/**
 * 查看用户详情
 */
function handleViewDetail(user) {
  axios({
    method: 'get',
    url: `${BASE_URL}/getUserById`,
    params: {
      user_id: user.user_id
    }
  }).then(res => {
    const responseBody = res.data
    if (responseBody.code === 0) {
      selectedUserDetail.value = responseBody.data
      detailDialogVisible.value = true
    } else {
      ElMessage.error('获取用户详情失败：' + (responseBody.msg || ''))
    }
  }).catch(err => {
    console.error('获取用户详情失败:', err)
    ElMessage.error('获取用户详情失败')
  })
}

/**
 * 新增用户
 */
function handleAdd() {
  userForm.username = ''
  userForm.password = ''
  userForm.confirmPassword = ''
  userForm.email = ''
  userForm.age = null
  userForm.role = '普通用户'
  userForm.avatar = ''
  addUserDialogVisible.value = true
}

/**
 * 禁用/启用用户
 */
function handleToggleUser(user) {
  const isDisabled = user.status === 'disabled' || user.status === 0
  const action = isDisabled ? '启用' : '禁用'
  const confirmMessage = `确定要${action}用户 "${user.username}" 吗？${action === '禁用' ? '禁用后该用户将无法登录系统。' : '启用后该用户可以正常登录系统。'}`

  ElMessageBox.confirm(confirmMessage, `${action}用户`, {
    confirmButtonText: `确定${action}`,
    cancelButtonText: '取消',
    type: isDisabled ? 'success' : 'warning',
    center: true
  }).then(() => {
    // 这里调用后端接口更新用户状态
    axios({
      method: 'post',
      url: `${BASE_URL}/toggleUserStatus`,
      data: {
        user_id: user.user_id,
        status: isDisabled ? 1 : 0 // 1启用，0禁用
      },
      headers: {
        'Content-Type': 'application/json'
      }
    }).then(res => {
      const responseBody = res.data
      if (responseBody.code === 0) {
        ElMessage.success(`用户${action}成功`)
        getdata() // 刷新列表
      } else {
        ElMessage.error(`${action}失败：` + (responseBody.msg || ''))
      }
    }).catch(err => {
      console.error(`${action}用户失败:`, err)
      ElMessage.error(`${action}用户失败`)
    })
  }).catch(() => {
    // 用户取消操作
  })
}

const detailDialogVisible = ref(false)
const selectedUserDetail = ref(null)
const addUserDialogVisible = ref(false)
const submitting = ref(false)
const addUserLoading = ref(false)
const userFormRef = ref(null)

// 新增用户表单数据
const userForm = reactive({
  username: '',
  password: '',
  confirmPassword: '',
  email: '',
  age: null,
  role: '普通用户',
  avatar: ''
})

// 表单验证规则
const userRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 2, max: 20, message: '用户名长度应为2-20个字符', trigger: 'blur' },
    { pattern: /^[\u4e00-\u9fa5a-zA-Z0-9_]+$/, message: '用户名可以包含中文、字母、数字和下划线', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度应为6-20个字符', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认密码', trigger: 'blur' },
    { validator: validateConfirmPassword, trigger: 'blur' }
  ],
  email: [
    { required: true, message: '请输入邮箱地址', trigger: 'blur' },
    { type: 'email', message: '请输入有效的邮箱地址', trigger: 'blur' }
  ],
  age: [
    { required: true, message: '请输入年龄', trigger: 'blur' },
    { type: 'number', min: 1, max: 120, message: '年龄应在1-120之间', trigger: 'blur' }
  ],
  role: [
    { required: true, message: '请选择用户角色', trigger: 'change' }
  ]
}

/**
 * 重置用户表单
 */
function resetUserForm() {
  userForm.username = ''
  userForm.password = ''
  userForm.confirmPassword = ''
  userForm.email = ''
  userForm.age = null
  userForm.role = '普通用户'
  userForm.avatar = ''
  // 清除表单验证
  if (userFormRef.value) {
    userFormRef.value.clearValidate()
  }
}

/**
 * 预览头像
 */
function previewAvatar() {
  if (!userForm.avatar) {
    ElMessage.warning('请先输入头像URL')
    return
  }

  // 创建一个新窗口预览头像
  window.open(getUserAvatar(userForm.avatar), '_blank')
}

</script>

<style scoped>
.user-management {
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
  display: flex;
  align-items: center;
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

/* 用户信息样式 */
.user-info {
  display: flex;
  align-items: center;
}

.username {
  font-weight: 600;
  color: #303133;
}

/* 头像样式 */
.user-info :deep(.el-avatar) {
  border: 2px solid #fff;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  transition: all 0.3s ease;
}

.user-info :deep(.el-avatar:hover) {
  transform: scale(1.1);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
}

/* 表格头像样式 */
.table-avatar {
  border: 2px solid #fff;
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.1);
  transition: all 0.3s ease;
}

.table-avatar:hover {
  transform: scale(1.1);
  box-shadow: 0 4px 10px rgba(0, 0, 0, 0.15);
}

.email-cell {
  display: flex;
  align-items: center;
}

/* 状态标签样式 */
.status-tag {
  display: inline-flex;
  align-items: center;
  font-weight: 500;
}

/* 新增用户按钮样式 */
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

/* 用户计数标签样式 */
.user-count-tag {
  border-radius: 20px;
  padding: 6px 16px;
  font-weight: 600;
  background: linear-gradient(135deg, #f0f9ff 0%, #e0f2fe 100%);
  border: 1px solid #bae6fd;
  color: #0369a1;
}

/* 分页样式 */
.pagination-container {
  margin-top: 20px;
  display: flex;
  justify-content: center;
}

/* 密码显示样式 */
.password-text {
  color: #909399;
  font-family: monospace;
}

/* 无数据样式 */
.no-data {
  color: #909399;
  font-style: italic;
}

/* 弹窗样式 */
.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}

/* 用户详情样式 */
.user-detail-container {
  padding: 10px 0;
}

.user-detail-container :deep(.el-descriptions__title) {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 16px;
}

/* 用户详情头部样式 */
.user-header {
  display: flex;
  align-items: center;
  gap: 20px;
  padding: 20px;
  background: linear-gradient(135deg, #f8fafc 0%, #f1f5f9 100%);
  border-radius: 12px;
  margin-bottom: 20px;
}

.detail-avatar {
  border: 3px solid #fff;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.1);
  transition: all 0.3s ease;
}

.detail-avatar:hover {
  transform: scale(1.05);
  box-shadow: 0 6px 20px rgba(0, 0, 0, 0.15);
}

.user-basic-info {
  flex: 1;
}

.user-basic-info h3 {
  margin: 0 0 8px 0;
  font-size: 24px;
  font-weight: 700;
  color: #1f2937;
}

.user-basic-info p {
  margin: 0 0 12px 0;
  font-size: 16px;
  color: #6b7280;
}

.user-basic-info .el-tag {
  font-weight: 500;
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

  .operation-btns {
    flex-direction: column;
    gap: 4px;
  }

  .action-btn {
    width: 100%;
  }

  .user-header {
    flex-direction: column;
    text-align: center;
    gap: 16px;
  }

  .detail-avatar {
    align-self: center;
  }

  .user-basic-info h3 {
    font-size: 20px;
  }
}
</style>