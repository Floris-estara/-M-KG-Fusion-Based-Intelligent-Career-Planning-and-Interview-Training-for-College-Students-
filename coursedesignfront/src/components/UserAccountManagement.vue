<template>
  <div class="user-account-management">
    <!-- 头部区域美化 -->
    <div class="header-container">
      <div class="header-content">
        <div class="title-section">
          <h1 class="page-title">前端用户账号管理</h1>
          <p class="page-subtitle">管理注册/登录端用户：账号状态、角色、资料与批量维护（需管理员登录）</p>
        </div>
        <el-button type="primary" size="large" @click="addUser" class="add-btn">
          <el-icon style="margin-right: 8px;"><Plus /></el-icon>
          新增用户账号
        </el-button>
      </div>
    </div>

    <!-- 搜索区域美化 -->
    <el-card class="search-card" shadow="never">
      <div class="search-content">
        <div class="search-fields">
          <el-input
            v-model="searchName"
            placeholder="请输入用户名搜索"
            prefix-icon="Search"
            style="width: 320px;"
            clearable
          />
          <el-select
            v-model="searchRole"
            placeholder="请选择角色筛选"
            style="width: 180px; margin-left: 10px;"
            clearable
          >
            <el-option label="全部" value="" />
            <el-option label="普通用户" value="普通用户" />
            <el-option label="管理员" value="管理员" />
            <el-option label="超级管理员" value="超级管理员" />
          </el-select>
          <el-select
            v-model="searchStatus"
            placeholder="账号状态"
            style="width: 150px; margin-left: 10px;"
            clearable
          >
            <el-option label="全部状态" value="" />
            <el-option label="正常" value="1" />
            <el-option label="已禁用" value="0" />
          </el-select>
        </div>
        <div class="search-actions">
          <el-button type="primary" @click="searchUsers" class="search-btn">
            <el-icon style="margin-right: 6px;"><Search /></el-icon>
            搜索
          </el-button>
          <el-button @click="resetSearch" class="reset-btn">
            <el-icon style="margin-right: 6px;"><Refresh /></el-icon>
            重置
          </el-button>
        </div>
      </div>
    </el-card>

    <!-- 用户列表表格美化 -->
    <el-card class="table-card" shadow="never">
      <template #header>
        <div class="table-header">
          <span class="table-title">前端用户列表</span>
          <div class="table-actions">
            <el-button type="danger" plain :disabled="!selectedUsers.length" @click="batchDeleteUsers">
              批量删除
            </el-button>
            <el-tag type="info" size="large">共 {{ total }} 位用户</el-tag>
          </div>
        </div>
      </template>

      <el-table
        ref="userTableRef"
        :data="userList"
        style="width: 100%;"
        v-loading="loading"
        @selection-change="onSelectionChange"
        :header-cell-style="{
          background: '#f8f9fa',
          color: '#333',
          fontWeight: '600',
          fontSize: '14px'
        }"
        stripe
      >
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column prop="user_id" label="用户ID" width="90" align="center" />
        <el-table-column label="用户头像" width="110" align="center">
          <template #default="scope">
            <div class="avatar-container">
              <el-image
                :src="`${BASE_URL}${scope.row.avatar || '/avatars/default.png'}`"
                class="user-avatar"
                :preview-src-list="[`${BASE_URL}${scope.row.avatar || '/avatars/default.png'}`]"
                fit="cover"
              >
                <template #error>
                  <div class="avatar-placeholder">
                    <el-icon><User /></el-icon>
                  </div>
                </template>
              </el-image>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="username" label="用户名" width="150">
          <template #default="scope">
            <span class="username-text">{{ scope.row.username }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="email" label="邮箱" min-width="200">
          <template #default="scope">
            <div class="email-cell">
              <el-icon style="margin-right: 6px; color: #409EFF;"><Message /></el-icon>
              <span>{{ scope.row.email }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="age" label="年龄" width="90" align="center">
          <template #default="scope">
            <el-tag v-if="scope.row.age" type="info" effect="light">
              {{ scope.row.age }} 岁
            </el-tag>
            <span v-else class="no-data">-</span>
          </template>
        </el-table-column>
        <el-table-column prop="role" label="用户角色" width="120" align="center">
          <template #default="scope">
            <el-tag
              v-if="scope.row.role"
              :type="scope.row.role === '管理员' ? 'warning' : scope.row.role === '超级管理员' ? 'danger' : 'primary'"
              effect="light"
            >
              {{ scope.row.role || '普通用户' }}
            </el-tag>
            <span v-else class="no-data">普通用户</span>
          </template>
        </el-table-column>
        <el-table-column label="账号状态" width="120" align="center">
          <template #default="scope">
            <el-switch
              :model-value="isUserActive(scope.row)"
              :disabled="isAdminUser(scope.row) || statusTogglingId === scope.row.user_id"
              inline-prompt
              active-text="正常"
              inactive-text="禁用"
              @change="(val) => handleToggleStatus(scope.row, val)"
            />
          </template>
        </el-table-column>
        <el-table-column prop="created_at" label="注册时间" width="180" align="center">
          <template #default="scope">
            <div v-if="scope.row.created_at" class="date-cell">
              <el-icon style="margin-right: 6px; color: #909399;"><Calendar /></el-icon>
              {{ formatDate(scope.row.created_at) }}
            </div>
            <span v-else class="no-data">-</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="220" fixed="right" align="center">
          <template #default="scope">
            <div class="operation-btns">
              <el-button
                size="small"
                @click="handleEdit(scope.row)"
                :icon="Edit"
                class="edit-btn"
              >
                编辑
              </el-button>
              <el-button
                size="small"
                type="danger"
                @click="handleDelete(scope.row.user_id)"
                :icon="Delete"
                class="delete-btn"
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
          v-model:current-page="currentPage"
          v-model:page-size="pageSize"
          :page-sizes="[10, 20, 50, 100]"
          :total="total"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
          background
        />
      </div>
    </el-card>

    <!-- 新增/编辑用户弹窗 -->
    <el-dialog
      v-model="dialogVisible"
      :title="form.user_id ? '编辑用户账号' : '新增用户账号'"
      width="600px"
      class="custom-dialog"
    >
      <el-form :model="form" label-width="120px" style="max-width: 500px; margin: 0 auto;">
        <el-form-item label="用户名" required>
          <el-input
            v-model="form.username"
            placeholder="请输入用户名"
            clearable
            prefix-icon="User"
          />
        </el-form-item>

        <el-form-item :label="form.user_id ? '新密码' : '密码'" :required="!form.user_id">
          <el-input
            v-model="form.password"
            type="password"
            :placeholder="form.user_id ? '留空则不修改密码' : '请输入密码'"
            show-password
            clearable
          />
          <div class="form-tip" v-if="form.user_id">编辑时留空表示不修改密码</div>
        </el-form-item>

        <el-form-item label="邮箱" required>
          <el-input
            v-model="form.email"
            type="email"
            placeholder="请输入邮箱"
            clearable
            prefix-icon="Message"
          />
        </el-form-item>

        <el-form-item label="年龄" required>
          <el-input-number
            v-model="form.age"
            :min="0"
            :max="150"
            placeholder="请输入年龄"
            controls-position="right"
            style="width: 100%"
          />
        </el-form-item>

        <el-form-item label="用户角色">
          <el-select v-model="form.role" placeholder="请选择用户角色" style="width: 100%">
            <el-option label="普通用户" value="普通用户" />
            <el-option label="管理员" value="管理员" />
            <el-option label="超级管理员" value="超级管理员" />
          </el-select>
        </el-form-item>

        <el-form-item label="头像路径">
          <el-input
            v-model="form.avatar"
            placeholder="格式：/avatars/xxx.png"
            clearable
            prefix-icon="Picture"
          />
          <div class="form-tip">头像文件需放在后端 static/avatars 目录下</div>
        </el-form-item>
      </el-form>

      <template #footer>
        <div class="dialog-footer">
          <el-button @click="dialogVisible = false">取消</el-button>
          <el-button type="primary" @click="submitForm" :loading="submitting">
            {{ form.user_id ? '更新' : '新增' }}
          </el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import axios from 'axios'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Edit, Delete, Plus, Search, Refresh, User, Calendar, Message, Picture } from '@element-plus/icons-vue'
import { API_BASE } from '../config/api.js'

const BASE_URL = API_BASE

// 响应式数据
const loading = ref(false)
const submitting = ref(false)
const userList = ref([])
const total = ref(0)
const currentPage = ref(1)
const pageSize = ref(10)
const searchName = ref('')
const searchRole = ref('')
const searchStatus = ref('')
const dialogVisible = ref(false)
const userTableRef = ref(null)
const selectedUsers = ref([])
const statusTogglingId = ref(null)

// 表单数据
const form = reactive({
  user_id: null,
  username: '',
  password: '',
  email: '',
  age: null,
  avatar: '',
  role: '普通用户'
})

/**
 * 格式化日期
 */
const isAdminUser = (row) => {
  const r = row?.role
  return r === '管理员' || r === '超级管理员'
}

const isUserActive = (row) => row?.status === null || row?.status === undefined || Number(row?.status) === 1

const onSelectionChange = (rows) => {
  selectedUsers.value = rows || []
}

/**
 * 启用 / 禁用（管理员账号不可禁用）
 */
async function handleToggleStatus(row, active) {
  if (isAdminUser(row) && !active) {
    ElMessage.warning('不可禁用管理员账号')
    return
  }
  const newStatus = active ? 1 : 0
  if (isUserActive(row) === !!active) {
    return
  }
  statusTogglingId.value = row.user_id
  try {
    const res = await axios.post(
      `${BASE_URL}/toggleUserStatus`,
      { user_id: row.user_id, status: newStatus },
      { headers: { 'Content-Type': 'application/json' } }
    )
    const body = res.data
    if (body.code === 0) {
      ElMessage.success(active ? '已启用' : '已禁用')
      getUserList()
    } else {
      ElMessage.error(body.msg || '状态更新失败')
      getUserList()
    }
  } catch (e) {
    console.error(e)
    ElMessage.error(e.message || '状态更新失败')
    getUserList()
  } finally {
    statusTogglingId.value = null
  }
}

/**
 * 批量删除（跳过管理员）
 */
function batchDeleteUsers() {
  const rows = selectedUsers.value.filter((r) => !isAdminUser(r))
  const ids = rows.map((r) => r.user_id).filter(Boolean)
  if (!ids.length) {
    ElMessage.warning('请选择要删除的用户（管理员账号不可批量删除）')
    return
  }
  ElMessageBox.confirm(
    `确定删除选中的 ${ids.length} 个用户？将删除画像及相关业务数据，且不可恢复。`,
    '批量删除',
    {
      confirmButtonText: '确定删除',
      cancelButtonText: '取消',
      type: 'warning',
      confirmButtonClass: 'el-button--danger'
    }
  )
    .then(() => {
      return axios.post(
        `${BASE_URL}/batchDeleteUsers`,
        { user_ids: ids },
        { headers: { 'Content-Type': 'application/json' } }
      )
    })
    .then((res) => {
      const body = res.data
      if (body.code === 0) {
        ElMessage.success(body.msg || '批量删除完成')
        userTableRef.value?.clearSelection?.()
        selectedUsers.value = []
        getUserList()
      } else {
        ElMessage.error(body.msg || '批量删除失败')
      }
    })
    .catch(() => {})
}

const formatDate = (dateStr) => {
  if (!dateStr) return '-'
  try {
    const date = new Date(dateStr)
    return date.toLocaleDateString('zh-CN', {
      year: 'numeric',
      month: '2-digit',
      day: '2-digit'
    })
  } catch {
    return '-'
  }
}

/**
 * 获取用户账号列表
 */
function getUserList() {
  loading.value = true
  const params = {
    pageNum: currentPage.value,
    pageSize: pageSize.value
  }

  if (searchName.value.trim()) {
    params.searchKeyword = searchName.value.trim()
  }
  if (searchRole.value) {
    params.role = searchRole.value
  }
  if (searchStatus.value !== '' && searchStatus.value !== null && searchStatus.value !== undefined) {
    params.status = Number(searchStatus.value)
  }

  axios({
    method: 'get',
    url: `${BASE_URL}/getUserList`,
    params
  }).then(res => {
    const responseBody = res.data
    if (responseBody.code === 0) {
      userList.value = responseBody.data.list
      total.value = responseBody.data.total
      console.log('用户账号数据获取成功：', userList.value)
    } else {
      ElMessage.error('获取用户账号列表失败')
    }
  }).catch(err => {
    console.error('获取用户账号列表异常：', err)
    ElMessage.error('网络请求异常，请检查后端是否启动')
  }).finally(() => {
    loading.value = false
  })
}

/**
 * 搜索用户
 */
function searchUsers() {
  currentPage.value = 1
  getUserList()
}

/**
 * 重置搜索条件
 */
function resetSearch() {
  searchName.value = ''
  searchRole.value = ''
  searchStatus.value = ''
  currentPage.value = 1
  getUserList()
}

/**
 * 删除用户
 */
function handleDelete(userId) {
  ElMessageBox.confirm(
    '确定要删除这个用户账号吗？此操作将同时删除该用户的所有相关数据，包括用户画像、测评记录、学习记录等，且不可恢复。',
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
      method: 'post',
      url: `${BASE_URL}/deleteUser`,
      data: { user_id: userId },
      headers: {
        'Content-Type': 'application/json'
      }
    }).then(res => {
      const responseBody = res.data
      if (responseBody.code === 0) {
        ElMessage.success('用户账号及其所有相关数据删除成功')
        getUserList()
      } else {
        ElMessage.error('删除失败：' + (responseBody.msg || ''))
      }
    }).catch(err => {
      console.error('删除用户异常：', err)
      ElMessage.error('网络请求异常')
    })
  }).catch(() => {
    // 用户取消删除
  })
}

/**
 * 打开新增用户弹窗
 */
function addUser() {
  dialogVisible.value = true
  Object.keys(form).forEach(key => {
    form[key] = key.includes('id') || key.includes('age') ? null : ''
  })
  form.role = '普通用户' // 设置默认角色
}

/**
 * 打开编辑用户弹窗
 */
function handleEdit(user) {
  dialogVisible.value = true
  form.user_id = user.user_id
  form.username = user.username
  form.email = user.email
  form.age = user.age
  form.avatar = user.avatar || ''
  form.role = user.role || '普通用户'
  form.password = '' // 编辑时清空密码
}

/**
 * 提交表单
 */
function submitForm() {
  if (!form.username || !form.email || !form.age) {
    ElMessage.warning('请填写完整的基本信息')
    return
  }
  if (!form.user_id && !form.password) {
    ElMessage.warning('新增用户账号必须输入密码')
    return
  }

  submitting.value = true
  const isUpdate = !!form.user_id
  const url = isUpdate ? `${BASE_URL}/updateUser` : `${BASE_URL}/addUser`

  const submitData = {
    user_id: form.user_id,
    username: form.username,
    password: form.password,
    email: form.email,
    age: form.age,
    avatar: form.avatar,
    role: form.role || '普通用户'
  }

  axios({
    method: 'post',
    url: url,
    data: submitData,
    headers: {
      'Content-Type': 'application/json'
    }
  }).then(res => {
    const responseBody = res.data
    if (responseBody.code === 0) {
      ElMessage.success(isUpdate ? '用户账号更新成功' : '用户账号创建成功')
      dialogVisible.value = false
      getUserList()
    } else {
      ElMessage.error((isUpdate ? '更新' : '创建') + '失败：' + (responseBody.msg || responseBody.data || ''))
    }
  }).catch(err => {
    console.error((isUpdate ? '更新' : '创建') + '用户账号异常：', err)
    ElMessage.error('网络请求异常')
  }).finally(() => {
    submitting.value = false
  })
}

/**
 * 分页事件
 */
function handleSizeChange(val) {
  pageSize.value = val
  currentPage.value = 1
  getUserList()
}

function handleCurrentChange(val) {
  currentPage.value = val
  getUserList()
}

// 初始化数据
getUserList()
</script>

<style scoped>
.user-account-management {
  padding: 0 0 24px;
  min-height: calc(100vh - 84px);
  background: #f5f7fa;
}

/* 头部样式（与 UserCareer / 仪表盘一致） */
.header-container {
  background: linear-gradient(135deg, #36d1dc 0%, #5b86e5 100%);
  color: #fff;
  border-radius: 16px;
  padding: 28px 32px;
  margin-bottom: 24px;
  box-shadow: 0 8px 32px rgba(102, 126, 234, 0.28);
}

.header-content {
  max-width: 100%;
  margin: 0;
  padding: 0;
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 16px;
}

.page-title {
  margin: 0 0 8px 0;
  font-size: 28px;
  font-weight: 700;
  color: #fff;
}

.page-subtitle {
  margin: 0;
  opacity: 0.92;
  font-size: 15px;
  color: rgba(255, 255, 255, 0.95);
  line-height: 1.5;
}

.add-btn {
  border-radius: 8px;
  padding: 12px 24px;
  font-weight: 500;
}

/* 搜索卡片样式 */
.search-card {
  border-radius: 12px;
  border: none;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
  margin-bottom: 20px;
}

.search-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 15px;
}

.search-fields {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
}

.search-btn, .reset-btn {
  border-radius: 8px;
}

/* 表格卡片样式 */
.table-card {
  border-radius: 12px;
  border: none;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
}

.table-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.table-title {
  font-size: 16px;
  font-weight: 600;
  color: #333;
}

/* 表格样式 */
.username-text {
  font-weight: 600;
  color: #409EFF;
}

.email-cell {
  display: flex;
  align-items: center;
}

.avatar-container {
  display: flex;
  justify-content: center;
  align-items: center;
}

.user-avatar {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  border: 2px solid #f0f0f0;
}

.avatar-placeholder {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  background: #f5f5f5;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #999;
  font-size: 16px;
}

.date-cell {
  display: flex;
  align-items: center;
  font-size: 12px;
  color: #666;
}

.no-data {
  color: #999;
  font-style: italic;
}

/* 操作按钮样式 */
.operation-btns {
  display: flex;
  gap: 8px;
  justify-content: center;
}

.edit-btn {
  border-radius: 6px;
}

.delete-btn {
  border-radius: 6px;
}

/* 分页样式 */
.pagination-container {
  margin-top: 20px;
  display: flex;
  justify-content: center;
}

/* 弹窗样式 */
.custom-dialog :deep(.el-dialog__header) {
  background: linear-gradient(135deg, #36D1DC 0%, #5B86E5 100%);
  color: white;
  padding: 20px 20px 10px 20px;
  border-radius: 12px 12px 0 0;
}

.custom-dialog :deep(.el-dialog__title) {
  color: white;
  font-weight: 600;
}

.custom-dialog :deep(.el-dialog__body) {
  padding: 20px;
}

.custom-dialog :deep(.el-dialog__footer) {
  padding: 10px 20px 20px 20px;
  text-align: center;
}

.dialog-footer {
  display: flex;
  justify-content: center;
  gap: 12px;
}

/* 表单样式 */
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
    align-items: flex-start;
    gap: 15px;
  }

  .search-content {
    flex-direction: column;
    align-items: stretch;
  }

  .search-fields {
    width: 100%;
  }

  .search-fields > * {
    width: 100%;
  }

  .search-actions {
    display: flex;
    gap: 10px;
  }

  .search-actions > * {
    flex: 1;
  }
}
</style>