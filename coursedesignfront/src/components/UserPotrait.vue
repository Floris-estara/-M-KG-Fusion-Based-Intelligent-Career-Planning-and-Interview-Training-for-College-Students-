<template>
  <div class="user-portrait-management">
    <!-- 头部区域 -->
    <div class="header-container">
      <div class="header-content">
        <div class="title-section">
          <h1 class="page-title">
            <el-icon style="margin-right: 12px; vertical-align: middle;"><User /></el-icon>
            用户画像管理
          </h1>
          <p class="page-subtitle">管理用户职业画像、能力评估和发展建议</p>
        </div>
        <div class="header-stats">
          <div class="stat-item">
            <div class="stat-number">{{ totalWithPortrait }}</div>
            <div class="stat-label">已有画像</div>
          </div>
          <div class="stat-item">
            <div class="stat-number">{{ totalUsers }}</div>
            <div class="stat-label">总用户数</div>
          </div>
          <div class="stat-item">
            <div class="stat-number">{{ highScoreUsers }}</div>
            <div class="stat-label">高分用户</div>
          </div>
          <div class="stat-item">
            <div class="stat-number">{{ noPortraitUsers }}</div>
            <div class="stat-label">待创建画像</div>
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
              v-model="searchName" 
              placeholder="请输入用户名进行搜索" 
              size="large"
              clearable
              @keyup.enter="searchUsers"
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
              @click="searchUsers"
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
          <span class="table-title">用户画像列表</span>
          <div class="table-actions">
            <el-button type="primary" @click="addPortrait" :icon="Plus" class="add-user-btn">
              新增用户画像
            </el-button>
            <el-tag type="info" size="large" class="user-count-tag">
              共 {{ total }} 位用户
            </el-tag>
          </div>
        </div>
      </template>

      <el-table
        :data="portraitList"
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
        <el-table-column prop="email" label="邮箱" min-width="180" show-overflow-tooltip>
          <template #default="scope">
            <div class="email-cell">
              <el-icon style="margin-right: 6px; color: #409EFF; font-size: 14px;"><Message /></el-icon>
              <span>{{ scope.row.email }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="age" label="年龄" width="80" align="center">
          <template #default="scope">
            <el-tag v-if="scope.row.age" type="info" effect="light" size="small">
              {{ scope.row.age }}
            </el-tag>
            <span v-else class="no-data">-</span>
          </template>
        </el-table-column>
        <el-table-column label="能力评分" width="150" align="center">
          <template #default="scope">
            <div v-if="scope.row.portrait?.ability_score" class="score-display">
              <div class="score-circle" :class="getScoreClass(scope.row.portrait.ability_score)">
                {{ scope.row.portrait.ability_score }}
              </div>
              <el-rate
                :model-value="Math.floor(scope.row.portrait.ability_score / 20)"
                disabled
                size="small"
                style="margin-top: 4px;"
              />
            </div>
            <el-tag v-else type="warning" effect="light" size="small">
              <el-icon style="margin-right: 2px; font-size: 12px;"><Clock /></el-icon>
              未评估
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="性格特质" min-width="150">
          <template #default="scope">
            <div v-if="scope.row.portrait?.personality_trait" class="trait-container">
              <el-tag
                v-for="(trait, index) in getTraits(scope.row.portrait.personality_trait)"
                :key="index"
                size="small"
                effect="light"
                class="trait-tag"
                :type="getTraitType(index)"
              >
                {{ trait }}
              </el-tag>
            </div>
            <span v-else class="no-data">-</span>
          </template>
        </el-table-column>
        <el-table-column label="发展建议" min-width="200" show-overflow-tooltip>
          <template #default="scope">
            <div v-if="scope.row.portrait?.development_suggestion" class="suggestion-text">
              {{ getShortText(scope.row.portrait.development_suggestion, 30) }}
            </div>
            <span v-else class="no-data">-</span>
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

    <!-- 用户画像详情弹窗 -->
    <el-dialog
      v-model="detailDialogVisible"
      title="用户画像详情"
      width="80%"
      :close-on-click-modal="false"
    >
      <div v-if="selectedPortrait" class="portrait-detail-container">
        <!-- 用户基本信息 -->
        <div class="user-header">
          <el-avatar
            :size="80"
            :src="getUserAvatar(selectedPortrait.avatar)"
            class="detail-avatar"
            @error="handleAvatarError"
          >
            <el-icon style="font-size: 40px;"><User /></el-icon>
          </el-avatar>
          <div class="user-basic-info">
            <h3>{{ selectedPortrait.username }}</h3>
            <p>{{ selectedPortrait.email }}</p>
            <div style="display: flex; gap: 8px; margin-top: 8px;">
              <el-tag v-if="selectedPortrait.age" type="info" size="small">
                {{ selectedPortrait.age }} 岁
              </el-tag>
              <el-tag :type="getScoreTagType(selectedPortrait.portrait.ability_score)" size="small">
                {{ getScoreLevel(selectedPortrait.portrait.ability_score) }}
              </el-tag>
            </div>
          </div>
        </div>

        <!-- 能力评分 -->
        <el-descriptions title="能力评估" :column="1" border style="margin-top: 20px;">
          <el-descriptions-item label="能力评分">
            <div class="score-display-large">
              <div class="score-circle-large" :class="getScoreClass(selectedPortrait.portrait.ability_score)">
                {{ selectedPortrait.portrait.ability_score }}分
              </div>
              <el-rate
                :model-value="Math.floor(selectedPortrait.portrait.ability_score / 20)"
                disabled
                show-score
                :score-template="`${selectedPortrait.portrait.ability_score}分`"
              />
            </div>
          </el-descriptions-item>
        </el-descriptions>

        <!-- 性格特质 -->
        <el-descriptions v-if="selectedPortrait.portrait.personality_trait" title="性格特质" :column="1" border style="margin-top: 20px;">
          <el-descriptions-item label="特质描述">
            <div class="detail-text">
              {{ selectedPortrait.portrait.personality_trait }}
            </div>
          </el-descriptions-item>
        </el-descriptions>

        <!-- 发展建议 -->
        <el-descriptions v-if="selectedPortrait.portrait.development_suggestion" title="发展建议" :column="1" border style="margin-top: 20px;">
          <el-descriptions-item label="建议内容">
            <div class="detail-text">
              {{ selectedPortrait.portrait.development_suggestion }}
            </div>
          </el-descriptions-item>
        </el-descriptions>

        <!-- 综合分析 -->
        <el-descriptions v-if="selectedPortrait.portrait.comprehensive_analysis" title="综合分析" :column="1" border style="margin-top: 20px;">
          <el-descriptions-item label="分析报告">
            <div class="detail-text">
              {{ selectedPortrait.portrait.comprehensive_analysis }}
            </div>
          </el-descriptions-item>
        </el-descriptions>
      </div>
    </el-dialog>

    <!-- 新增/编辑用户画像弹窗 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="600px"
      :close-on-click-modal="false"
      @close="resetForm"
    >
      <el-form
        ref="portraitFormRef"
        :model="form"
        :rules="formRules"
        label-width="100px"
        size="default"
      >
        <!-- 选择用户（仅在新增时显示） -->
        <el-form-item v-if="dialogTitle === '新增用户画像'" label="选择用户" prop="user_id">
          <el-select
            v-model="form.user_id"
            placeholder="请选择要创建画像的用户"
            style="width: 100%"
            filterable
            @change="handleUserChange"
          >
            <el-option
              v-for="user in availableUsers"
              :key="user.user_id"
              :label="`${user.username} (${user.email})`"
              :value="user.user_id"
            />
          </el-select>
          <div class="form-tip">请选择要创建画像的用户账号</div>
        </el-form-item>

        <!-- 用户信息（编辑时显示） -->
        <template v-if="dialogTitle === '编辑用户画像'">
          <el-form-item label="用户信息">
            <div class="user-info-display">
              <div style="display: flex; align-items: center; gap: 12px;">
                <el-avatar
                  :size="40"
                  :src="getUserAvatar(selectedUserAvatar)"
                  @error="handleAvatarError"
                />
                <div>
                  <div style="font-weight: 600; color: #303133;">{{ form.username }}</div>
                  <div style="font-size: 12px; color: #909399;">{{ form.email }}</div>
                </div>
              </div>
            </div>
          </el-form-item>
        </template>

        <!-- 能力评分 -->
        <el-form-item label="能力评分" prop="ability_score">
          <div style="display: flex; align-items: center; gap: 20px;">
            <el-slider
              v-model="form.ability_score"
              :min="0"
              :max="100"
              :step="5"
              show-input
              style="flex: 1;"
            />
            <div class="score-preview">
              <div class="score-circle-preview" :class="getScoreClass(form.ability_score)">
                {{ form.ability_score }}
              </div>
            </div>
          </div>
          <div class="form-tip">评分范围：0-100分，建议每20分为一档</div>
        </el-form-item>

        <!-- 性格特质 -->
        <el-form-item label="性格特质" prop="personality_trait">
          <el-input
            v-model="form.personality_trait"
            type="textarea"
            :rows="3"
            placeholder="请输入性格特质，多个特质用逗号分隔"
            maxlength="200"
            show-word-limit
          />
          <div class="form-tip">例如：外向、认真、创新、细心、有责任感</div>
        </el-form-item>

        <!-- 发展建议 -->
        <el-form-item label="发展建议" prop="development_suggestion">
          <el-input
            v-model="form.development_suggestion"
            type="textarea"
            :rows="3"
            placeholder="请输入发展建议"
            maxlength="500"
            show-word-limit
          />
        </el-form-item>

        <!-- 综合分析 -->
        <el-form-item label="综合分析" prop="comprehensive_analysis">
          <el-input
            v-model="form.comprehensive_analysis"
            type="textarea"
            :rows="3"
            placeholder="请输入综合分析"
            maxlength="500"
            show-word-limit
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <span class="dialog-footer">
          <el-button @click="dialogVisible = false">取消</el-button>
          <el-button
            type="primary"
            @click="submitForm"
            :loading="submitting"
          >
            {{ form.user_id ? '更新' : '创建' }}
          </el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import axios from 'axios'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Search, Edit, Delete, Plus, View, User, Message, Clock
} from '@element-plus/icons-vue'

const BASE_URL = 'http://127.0.0.1:8080'

// 响应式数据
const loading = ref(false)
const submitting = ref(false)
const portraitList = ref([])
const total = ref(0)
const currentPage = ref(1)
const pageSize = ref(10)
const searchName = ref('')
const dialogVisible = ref(false)
const detailDialogVisible = ref(false)
const dialogTitle = ref('新增用户画像')
const availableUsers = ref([])
const selectedPortrait = ref(null)
const selectedUserAvatar = ref('')
const portraitFormRef = ref(null)

// 统计数据
const totalUsers = ref(0)
const totalWithPortrait = ref(0)
const highScoreUsers = ref(0)
const noPortraitUsers = ref(0)

// 表单数据
const form = reactive({
  user_id: null,
  username: '',
  email: '',
  ability_score: 0,
  personality_trait: '',
  development_suggestion: '',
  comprehensive_analysis: ''
})

// 表单验证规则
const formRules = {
  user_id: [
    { required: true, message: '请选择用户', trigger: 'change' }
  ],
  ability_score: [
    { required: true, message: '请输入能力评分', trigger: 'blur' }
  ],
  personality_trait: [
    { required: true, message: '请输入性格特质', trigger: 'blur' },
    { min: 2, max: 200, message: '长度在 2 到 200 个字符', trigger: 'blur' }
  ]
}

onMounted(() => {
  getPortraitList()
})

/**
 * 获取用户画像列表
 */
function getPortraitList() {
  loading.value = true
  axios({
    method: 'get',
    url: `${BASE_URL}/getUserList`,
    params: {
      pageNum: currentPage.value,
      pageSize: pageSize.value
    }
  }).then(res => {
    const responseBody = res.data
    if (responseBody.code === 0) {
      portraitList.value = responseBody.data.list || []
      total.value = responseBody.data.total || 0
      // 更新统计数据
      updateStatistics(portraitList.value)
    } else {
      ElMessage.error('获取用户画像列表失败')
    }
  }).catch(err => {
    console.error('获取用户画像列表异常：', err)
    ElMessage.error('网络请求异常')
  }).finally(() => {
    loading.value = false
  })
}

/**
 * 更新统计数据
 */
function updateStatistics(users) {
  totalUsers.value = users.length
  totalWithPortrait.value = users.filter(user => user.portrait?.ability_score).length
  highScoreUsers.value = users.filter(user => user.portrait?.ability_score >= 80).length
  noPortraitUsers.value = users.filter(user => !user.portrait?.ability_score).length
}

/**
 * 搜索用户
 */
function searchUsers() {
  if (!searchName.value.trim()) {
    getPortraitList()
    return
  }

  loading.value = true
  axios({
    method: 'get',
    url: `${BASE_URL}/getUserList`,
    params: {
      pageNum: 1,
      pageSize: 100,
      searchKeyword: searchName.value.trim()
    }
  }).then(res => {
    const responseBody = res.data
    if (responseBody.code === 0) {
      portraitList.value = responseBody.data.list || []
      total.value = portraitList.value.length
      currentPage.value = 1
      updateStatistics(portraitList.value)
    } else {
      ElMessage.error('搜索失败')
    }
  }).catch(err => {
    console.error('搜索用户画像异常：', err)
    ElMessage.error('网络请求异常')
  }).finally(() => {
    loading.value = false
  })
}

/**
 * 查看用户画像详情
 */
function handleViewDetail(user) {
  selectedPortrait.value = user
  detailDialogVisible.value = true
}

/**
 * 打开新增用户画像弹窗
 */
function addPortrait() {
  dialogTitle.value = '新增用户画像'
  resetForm()
  loadAvailableUsers()
  dialogVisible.value = true
}

/**
 * 打开编辑弹窗
 */
function handleEdit(user) {
  dialogTitle.value = '编辑用户画像'
  resetForm()
  
  // 设置表单数据
  form.user_id = user.user_id
  form.username = user.username
  form.email = user.email
  selectedUserAvatar.value = user.avatar

  if (user.portrait) {
    form.ability_score = user.portrait.ability_score || 0
    form.personality_trait = user.portrait.personality_trait || ''
    form.development_suggestion = user.portrait.development_suggestion || ''
    form.comprehensive_analysis = user.portrait.comprehensive_analysis || ''
  }

  dialogVisible.value = true
}

/**
 * 加载可选用户列表
 */
function loadAvailableUsers() {
  axios({
    method: 'get',
    url: `${BASE_URL}/getUserList`,
    params: {
      pageNum: 1,
      pageSize: 100
    }
  }).then(res => {
    const responseBody = res.data
    if (responseBody.code === 0 && responseBody.data.list) {
      // 过滤出没有完整画像的用户
      availableUsers.value = responseBody.data.list.filter(user =>
        !user.portrait ||
        !user.portrait.ability_score ||
        user.portrait.ability_score === 0
      )
    }
  }).catch(err => {
    console.error('获取可选用户列表异常：', err)
  })
}

/**
 * 处理用户选择
 */
function handleUserChange(userId) {
  const selectedUser = availableUsers.value.find(user => user.user_id === userId)
  if (selectedUser) {
    form.username = selectedUser.username
    form.email = selectedUser.email
  }
}

/**
 * 提交表单
 */
function submitForm() {
  portraitFormRef.value?.validate((valid) => {
    if (valid) {
      submitting.value = true

      const portraitData = {
        user_id: form.user_id,
        ability_score: form.ability_score,
        personality_trait: form.personality_trait,
        development_suggestion: form.development_suggestion,
        comprehensive_analysis: form.comprehensive_analysis
      }

      const url = `${BASE_URL}/updateUserAndPortrait`
      axios({
        method: 'post',
        url: url,
        data: portraitData,
        headers: {
          'Content-Type': 'application/json'
        }
      }).then(res => {
        const responseBody = res.data
        if (responseBody.code === 0) {
          ElMessage.success(dialogTitle.value === '编辑用户画像' ? '用户画像更新成功' : '用户画像创建成功')
          dialogVisible.value = false
          getPortraitList()
        } else {
          ElMessage.error('操作失败：' + (responseBody.msg || ''))
        }
      }).catch(err => {
        console.error('操作异常：', err)
        ElMessage.error('网络请求异常')
      }).finally(() => {
        submitting.value = false
      })
    }
  })
}

/**
 * 删除用户画像
 */
function handleDelete(userId) {
  ElMessageBox.confirm('确定要删除这个用户的画像信息吗？用户账号将保留，仅删除画像数据。', '删除确认', {
    confirmButtonText: '确定删除',
    cancelButtonText: '取消',
    type: 'warning',
    confirmButtonClass: 'el-button--danger',
    center: true
  }).then(() => {
    axios({
      method: 'post',
      url: `${BASE_URL}/deleteUserPortrait`,
      data: {
        user_id: userId
      },
      headers: {
        'Content-Type': 'application/json'
      }
    }).then(res => {
      const responseBody = res.data
      if (responseBody.code === 0) {
        ElMessage.success('用户画像删除成功')
        getPortraitList()
      } else {
        ElMessage.error('删除失败：' + (responseBody.msg || ''))
      }
    }).catch(err => {
      console.error('删除用户画像异常：', err)
      ElMessage.error('网络请求异常')
    })
  }).catch(() => {
    // 用户取消删除
  })
}

/**
 * 重置表单
 */
function resetForm() {
  form.user_id = null
  form.username = ''
  form.email = ''
  form.ability_score = 0
  form.personality_trait = ''
  form.development_suggestion = ''
  form.comprehensive_analysis = ''
  
  if (portraitFormRef.value) {
    portraitFormRef.value.clearValidate()
  }
}

/**
 * 获取用户头像
 */
function getUserAvatar(avatar) {
  if (!avatar) return null
  if (avatar.startsWith('http://') || avatar.startsWith('https://')) {
    return avatar
  }
  return `${BASE_URL}${avatar}`
}

/**
 * 处理头像加载失败
 */
function handleAvatarError(e) {
  e.target.style.display = 'none'
}

/**
 * 获取性格特质数组
 */
function getTraits(traitString) {
  if (!traitString) return []
  return traitString.split(/[,，、]/).filter(trait => trait.trim()).slice(0, 3)
}

/**
 * 获取特质标签类型
 */
function getTraitType(index) {
  const types = ['primary', 'success', 'warning', 'info']
  return types[index % types.length]
}

/**
 * 获取简略文本
 */
function getShortText(text, length) {
  if (!text) return ''
  return text.length > length ? text.substring(0, length) + '...' : text
}

/**
 * 获取评分样式类
 */
function getScoreClass(score) {
  if (score >= 80) return 'score-high'
  if (score >= 60) return 'score-medium'
  return 'score-low'
}

/**
 * 获取评分标签类型
 */
function getScoreTagType(score) {
  if (score >= 80) return 'success'
  if (score >= 60) return 'warning'
  return 'info'
}

/**
 * 获取评分等级
 */
function getScoreLevel(score) {
  if (score >= 80) return '优秀'
  if (score >= 60) return '良好'
  return '待提高'
}

/**
 * 分页事件
 */
function handleSizeChange(val) {
  pageSize.value = val
  currentPage.value = 1
  getPortraitList()
}

function handleCurrentChange(val) {
  currentPage.value = val
  getPortraitList()
}
</script>

<style scoped>
.user-portrait-management {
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

.table-avatar {
  border: 2px solid #fff;
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.1);
  transition: all 0.3s ease;
}

.table-avatar:hover {
  transform: scale(1.1);
  box-shadow: 0 4px 10px rgba(0, 0, 0, 0.15);
}

/* 评分显示样式 */
.score-display {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
}

.score-circle {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  font-weight: 700;
  font-size: 14px;
  margin: 0 auto;
}

.score-high {
  background: linear-gradient(135deg, #36D1DC 0%, #5B86E5 100%);
}

.score-medium {
  background: linear-gradient(135deg, #f59e0b 0%, #d97706 100%);
}

.score-low {
  background: linear-gradient(135deg, #909399 0%, #6b7280 100%);
}

.score-circle-preview {
  width: 50px;
  height: 50px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  font-weight: 700;
  font-size: 16px;
}

.score-circle-large {
  width: 60px;
  height: 60px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  font-weight: 700;
  font-size: 20px;
}

.score-display-large {
  display: flex;
  align-items: center;
  gap: 20px;
}

/* 特质标签样式 */
.trait-container {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.trait-tag {
  border-radius: 4px;
}

.suggestion-text {
  line-height: 1.4;
  color: #666;
}

.no-data {
  color: #999;
  font-style: italic;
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

/* 用户详情样式 */
.portrait-detail-container {
  padding: 10px 0;
}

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

.detail-text {
  padding: 12px;
  background: #f8f9fa;
  border-radius: 6px;
  line-height: 1.6;
  color: #333;
}

/* 表单样式 */
.form-tip {
  font-size: 12px;
  color: #999;
  margin-top: 4px;
  line-height: 1.4;
}

.user-info-display {
  padding: 12px;
  background: #f8f9fa;
  border-radius: 6px;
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