<template>
  <div class="user-career-container">
    <!-- 页面头部 - 使用相同的渐变背景 -->
    <div class="header-container">
      <div class="header-content">
        <div class="title-section">
          <h1 class="page-title">
            <el-icon style="margin-right: 12px; vertical-align: middle;"><Briefcase /></el-icon>
            用户职业匹配管理
          </h1>
          <p class="page-subtitle">管理用户的职业匹配信息，支持智能推荐和个性化服务</p>
        </div>
        <div class="header-stats">
          <div class="stat-item">
            <div class="stat-number">{{ stats.totalUsers }}</div>
            <div class="stat-label">总用户数</div>
          </div>
          <div class="stat-item">
            <div class="stat-number">{{ stats.totalFavorites }}</div>
            <div class="stat-label">收藏总数</div>
          </div>
          <div class="stat-item">
            <div class="stat-number">{{ stats.avgScore }}</div>
            <div class="stat-label">平均匹配分</div>
          </div>
          <div class="stat-item">
            <div class="stat-number">{{ total }}</div>
            <div class="stat-label">总匹配数</div>
          </div>
        </div>
      </div>
    </div>

    <!-- 搜索区域 - 与职业管理页面保持一致 -->
    <el-card class="search-card" shadow="never">
      <div class="search-content">
        <el-row :gutter="20" align="middle">
          <el-col :span="6">
            <el-input 
              v-model="searchForm.username" 
              placeholder="请输入用户名" 
              size="large"
              clearable
              @keyup.enter="handleSearch"
            >
              <template #prefix>
                <el-icon><User /></el-icon>
              </template>
            </el-input>
          </el-col>
          <el-col :span="6">
            <el-input 
              v-model="searchForm.careerName" 
              placeholder="请输入职业名称" 
              size="large"
              clearable
              @keyup.enter="handleSearch"
            >
              <template #prefix>
                <el-icon><Briefcase /></el-icon>
              </template>
            </el-input>
          </el-col>
          <el-col :span="6">
            <el-select
              v-model="searchForm.isFavorite"
              placeholder="是否收藏"
              size="large"
              clearable
              style="width: 100%"
            >
              <el-option label="已收藏" :value="1" />
              <el-option label="未收藏" :value="0" />
            </el-select>
          </el-col>
          <el-col :span="6">
            <el-button 
              type="primary" 
              size="large" 
              @click="handleSearch"
              style="width: 100%"
              :icon="Search"
            >
              搜索
            </el-button>
          </el-col>
        </el-row>
      </div>
    </el-card>

    <!-- 操作按钮区域 -->
    <div class="action-bar">
      <div class="action-left">
        <el-button type="primary" @click="adduser" :icon="Plus" class="add-btn">
          新增匹配
        </el-button>
        <el-button type="success" :icon="Refresh" @click="getdata" plain>
          刷新
        </el-button>
      </div>
      <div class="action-right">
        <el-tag type="info" size="large" class="count-tag">
          共 {{ total }} 条记录
        </el-tag>
      </div>
    </div>

    <!-- 数据表格 -->
    <el-card class="table-card" shadow="never">
      <div class="table-container">
        <el-table
          :data="usetlist"
          style="width: 100%"
          v-loading="loading"
          stripe
          border
          :header-cell-style="{
            background: '#f8f9fa',
            color: '#333',
            fontWeight: '600',
            fontSize: '14px',
            height: '56px'
          }"
          :cell-style="{ padding: '16px 12px' }"
          row-key="match_id"
        >
          <!-- 序号列 -->
          <el-table-column prop="match_id" label="ID" width="80" align="center" fixed="left">
            <template #default="scope">
              <span class="id-text">#{{ scope.row.match_id }}</span>
            </template>
          </el-table-column>
          
          <!-- 用户信息 -->
          <el-table-column prop="username" label="用户信息" width="180" fixed="left">
            <template #default="scope">
              <div class="user-info-cell">
                <el-avatar :src="getAvatarUrl(scope.row.avatar)" :size="36" class="user-avatar">
                  {{ scope.row.username?.charAt(0) || '用' }}
                </el-avatar>
                <div class="user-details">
                  <div class="user-name">{{ scope.row.username || '-' }}</div>
                  <div class="user-id">ID: {{ scope.row.user_id }}</div>
                </div>
              </div>
            </template>
          </el-table-column>
          
          <!-- 职业信息 -->
          <el-table-column prop="career_name" label="职业信息" width="160">
            <template #default="scope">
              <div class="career-info">
                <div class="career-name">
                  <el-icon style="color: #409EFF; margin-right: 6px; font-size: 14px;"><Briefcase /></el-icon>
                  <span>{{ scope.row.career_name || '-' }}</span>
                </div>
                <el-tag v-if="scope.row.industry" type="primary" effect="plain" size="small" class="industry-tag">
                  {{ scope.row.industry }}
                </el-tag>
              </div>
            </template>
          </el-table-column>
          
          <!-- 匹配分数 -->
          <el-table-column prop="match_score" label="匹配分数" width="120" align="center">
            <template #default="scope">
              <el-tag
                :type="getScoreType(scope.row.match_score)"
                effect="plain"
                size="large"
                class="score-tag"
              >
                {{ scope.row.match_score || 0 }}分
              </el-tag>
            </template>
          </el-table-column>
          
          <!-- 匹配维度 -->
          <el-table-column prop="match_dimension" label="匹配维度" width="140" show-overflow-tooltip>
            <template #default="scope">
              <span class="dimension-text">{{ scope.row.match_dimension || '-' }}</span>
            </template>
          </el-table-column>
          
          <!-- 推荐优先级 -->
          <el-table-column prop="recommend_priority" label="推荐优先级" width="120" align="center">
            <template #default="scope">
              <div class="priority-cell">
                <el-rate
                  v-model="scope.row.recommend_priority"
                  disabled
                  :max="5"
                  size="small"
                  class="priority-rate"
                />
                <span class="priority-text">({{ scope.row.recommend_priority }}/5)</span>
              </div>
            </template>
          </el-table-column>
          
          <!-- 推荐理由 -->
          <el-table-column prop="recommend_reason" label="推荐理由" min-width="180" show-overflow-tooltip>
            <template #default="scope">
              <div class="reason-cell">
                <span v-if="scope.row.recommend_reason" class="reason-text">
                  {{ scope.row.recommend_reason }}
                </span>
                <span v-else class="no-data">-</span>
              </div>
            </template>
          </el-table-column>
          
          <!-- 收藏状态 -->
          <el-table-column prop="is_favorite" label="收藏状态" width="100" align="center">
            <template #default="scope">
              <el-tag
                :type="scope.row.is_favorite ? 'warning' : 'info'"
                effect="light"
                size="small"
                class="favorite-tag"
              >
                <el-icon v-if="scope.row.is_favorite" style="margin-right: 2px;"><StarFilled /></el-icon>
                {{ scope.row.is_favorite ? '已收藏' : '未收藏' }}
              </el-tag>
            </template>
          </el-table-column>
          
          <!-- 操作列 -->
          <el-table-column label="操作" width="180" fixed="right" align="center">
            <template #default="scope">
              <div class="operation-btns">
                <el-button
                  size="small"
                  type="primary"
                  link
                  @click="handleView(scope.row)"
                  :icon="View"
                  class="view-btn"
                >
                  查看
                </el-button>
                <el-button
                  size="small"
                  type="warning"
                  link
                  @click="handleEdit(scope.row)"
                  :icon="Edit"
                  class="edit-btn"
                >
                  编辑
                </el-button>
                <el-button
                  size="small"
                  type="danger"
                  link
                  @click="handleDelete(scope.row.match_id)"
                  :icon="Delete"
                  class="delete-btn"
                >
                  删除
                </el-button>
              </div>
            </template>
          </el-table-column>
        </el-table>
      </div>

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

    <!-- 查看详情对话框 -->
    <el-dialog
      v-model="viewDialogVisible"
      title="职业匹配详情"
      width="800px"
      :close-on-click-modal="false"
      class="detail-dialog"
    >
      <div v-if="currentRow" class="career-detail-container">
        <div class="detail-header">
          <div class="header-left">
            <div class="detail-icon">
              <el-icon><Link /></el-icon>
            </div>
            <div class="header-info">
              <h3>用户职业匹配详情</h3>
              <p class="detail-subtitle">ID: #{{ currentRow.match_id }}</p>
            </div>
          </div>
          <div class="header-right">
            <el-tag :type="getScoreType(currentRow.match_score)" size="large" class="detail-score">
              {{ currentRow.match_score || 0 }}分
            </el-tag>
          </div>
        </div>

        <el-divider />

        <div class="detail-content">
          <el-descriptions title="用户信息" :column="2" border style="margin-bottom: 24px;">
            <el-descriptions-item label="用户名">
              <div class="user-detail">
                <el-avatar :src="getAvatarUrl(currentRow.avatar)" :size="36" style="margin-right: 8px;">
                  {{ currentRow.username?.charAt(0) || '用' }}
                </el-avatar>
                <span>{{ currentRow.username || '-' }}</span>
              </div>
            </el-descriptions-item>
            <el-descriptions-item label="用户ID">{{ currentRow.user_id }}</el-descriptions-item>
          </el-descriptions>

          <el-descriptions title="职业信息" :column="2" border style="margin-bottom: 24px;">
            <el-descriptions-item label="职业名称">{{ currentRow.career_name || '-' }}</el-descriptions-item>
            <el-descriptions-item label="所属行业">{{ currentRow.industry || '-' }}</el-descriptions-item>
            <el-descriptions-item label="薪资范围">{{ currentRow.salary_range || '-' }}</el-descriptions-item>
            <el-descriptions-item label="行业趋势">{{ currentRow.demand_trend || '-' }}</el-descriptions-item>
          </el-descriptions>

          <el-descriptions title="匹配信息" :column="2" border>
            <el-descriptions-item label="匹配维度">{{ currentRow.match_dimension || '-' }}</el-descriptions-item>
            <el-descriptions-item label="推荐优先级">
              <div style="display: flex; align-items: center;">
                <el-rate v-model="currentRow.recommend_priority" disabled size="small" />
                <span style="margin-left: 8px; color: #666;">({{ currentRow.recommend_priority }}/5)</span>
              </div>
            </el-descriptions-item>
            <el-descriptions-item label="收藏状态">
              <el-tag :type="currentRow.is_favorite ? 'warning' : 'info'" size="small">
                {{ currentRow.is_favorite ? '已收藏' : '未收藏' }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="匹配差异" :span="2">
              <div class="detail-text">{{ currentRow.match_basis || '-' }}</div>
            </el-descriptions-item>
            <el-descriptions-item label="推荐理由" :span="2">
              <div class="detail-text">{{ currentRow.recommend_reason || '-' }}</div>
            </el-descriptions-item>
          </el-descriptions>
        </div>
      </div>
    </el-dialog>

    <!-- 新增/编辑对话框 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="600px"
      :close-on-click-modal="false"
      @close="resetForm"
    >
      <el-form
        ref="formRef"
        :model="form"
        :rules="formRules"
        label-width="100px"
        size="default"
        style="max-width: 500px"
      >
        <el-form-item label="匹配ID" v-if="!isadd">
          <el-input v-model="form.match_id" disabled />
        </el-form-item>
        
        <el-form-item label="用户ID" prop="user_id">
          <el-input
            v-model="form.user_id"
            placeholder="请输入用户ID"
            clearable
          />
        </el-form-item>

        <el-form-item label="职业ID" prop="career_id">
          <el-input
            v-model="form.career_id"
            placeholder="请输入职业ID"
            clearable
          />
        </el-form-item>

        <el-form-item label="匹配分数" prop="match_score">
          <el-slider
            v-model="form.match_score"
            :max="100"
            :step="1"
            show-input
            :marks="{ 0: '低', 50: '中', 100: '高' }"
          />
        </el-form-item>

        <el-form-item label="匹配维度" prop="match_dimension">
          <el-input
            v-model="form.match_dimension"
            placeholder="例如：技能匹配、兴趣匹配、薪资期望等"
            clearable
          />
        </el-form-item>

        <el-form-item label="推荐理由">
          <el-input
            v-model="form.recommend_reason"
            type="textarea"
            :rows="3"
            placeholder="基于用户特点推荐该职业的具体原因"
            maxlength="200"
            show-word-limit
          />
        </el-form-item>

        <el-form-item label="推荐优先级">
          <el-select
            v-model="form.recommend_priority"
            placeholder="请选择推荐优先级"
            style="width: 100%"
          >
            <el-option label="优先级1" :value="1" />
            <el-option label="优先级2" :value="2" />
            <el-option label="优先级3" :value="3" />
            <el-option label="优先级4" :value="4" />
            <el-option label="优先级5" :value="5" />
          </el-select>
        </el-form-item>

        <el-form-item label="是否收藏">
          <el-switch
            v-model="form.is_favorite"
            active-text="已收藏"
            inactive-text="未收藏"
            :active-value="1"
            :inactive-value="0"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <span class="dialog-footer">
          <el-button @click="dialogVisible = false" size="large">取消</el-button>
          <el-button
            type="primary"
            @click="updateperson"
            :loading="submitting"
            size="large"
          >
            {{ dialogTitle.includes('编辑') ? '确认修改' : '确认添加' }}
          </el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import axios from 'axios';
import { ElMessage, ElMessageBox } from 'element-plus';
import { ref, onMounted, reactive, computed } from 'vue';
import {
  Search, Plus, Edit, Delete, View, Briefcase, User,
  Refresh, StarFilled, Link
} from '@element-plus/icons-vue';

// 响应式数据
const loading = ref(false);
const submitting = ref(false);
const dialogVisible = ref(false);
const viewDialogVisible = ref(false);
const currentRow = ref(null);
const formRef = ref(null);
const isadd = ref(true);

// 计算对话框标题
const dialogTitle = computed(() => {
  return isadd.value ? '新增用户职业匹配' : '编辑用户职业匹配';
});

// 头像URL处理方法
const getAvatarUrl = (avatarPath) => {
  if (!avatarPath) return ''
  if (avatarPath.startsWith('http')) return avatarPath
  return `http://127.0.0.1:8080${avatarPath}`
}

const usetlist = ref([]);
const total = ref(0);
const pageSize = ref(10);
const currentPage = ref(1);

// 统计数据
const stats = ref({
  totalUsers: 0,
  totalFavorites: 0,
  avgScore: 0
});

// 搜索表单
const searchForm = reactive({
  username: '',
  careerName: '',
  isFavorite: null
});

// 表单数据
const form = reactive({
  match_id: '',
  career_id: '',
  user_id: '',
  match_score: 60,
  match_dimension: '',
  match_basis: '',
  recommend_reason: '',
  recommend_priority: 3,
  is_favorite: 0
});

// 表单验证规则
const formRules = {
  user_id: [
    { required: true, message: '请输入用户ID', trigger: 'blur' },
    { pattern: /^\d+$/, message: '用户ID必须为数字', trigger: 'blur' }
  ],
  career_id: [
    { required: true, message: '请输入职业ID', trigger: 'blur' },
    { pattern: /^\d+$/, message: '职业ID必须为数字', trigger: 'blur' }
  ],
  match_dimension: [
    { required: true, message: '请输入匹配维度', trigger: 'blur' }
  ]
};

// 初始化
onMounted(() => {
  getdata();
});

// 获取数据
function getdata() {
  loading.value = true;

  const requestParams = {
    pageNum: currentPage.value,
    pageSize: pageSize.value,
    ...searchForm
  };

  console.log('[用户职业匹配] 请求参数:', JSON.parse(JSON.stringify(requestParams)));

  axios({
    method: 'get',
    url: 'http://127.0.0.1:8080/getusercareerbypage',
    params: requestParams
  }).then(res => {
    console.log("[用户职业匹配] 后端返回完整数据：", res.data);
    const backendData = res.data.data || {};
    const userList = backendData.list || [];
    total.value = backendData.total || 0;

    console.log('[用户职业匹配] 用户列表长度:', userList.length);
    console.log('[用户职业匹配] 总数:', total.value);

    // 扁平化数据
    const flatTableData = [];
    userList.forEach(user => {
      const userCareerList = user.userCareer || [];
      userCareerList.forEach(career => {
        flatTableData.push({
          user_id: user.user_id,
          username: user.username,
          avatar: user.avatar,
          match_id: career.match_id,
          career_id: career.career_id,
          match_score: career.match_score || 0,
          match_dimension: career.match_dimension,
          match_basis: career.match_basis,
          recommend_reason: career.recommend_reason,
          recommend_priority: career.recommend_priority || 0,
          is_favorite: career.is_favorite || 0,
          career_name: career.career?.career_name || '',
          industry: career.career?.industry || '',
          salary_range: career.career?.salary_range || '',
          demand_trend: career.career?.demand_trend || ''
        });
      });
    });

    usetlist.value = flatTableData;

    // 计算统计数据
    calculateStats(flatTableData);
  }).catch(err => {
    console.error("请求失败：", err);
    ElMessage.error('数据加载失败');
    usetlist.value = [];
  }).finally(() => {
    loading.value = false;
  });
}

// 计算统计数据
function calculateStats(data) {
  stats.value.totalUsers = new Set(data.map(item => item.user_id)).size;
  stats.value.totalFavorites = data.filter(item => item.is_favorite).length;
  const avgScore = data.reduce((sum, item) => sum + (item.match_score || 0), 0) / data.length;
  stats.value.avgScore = avgScore ? avgScore.toFixed(1) : 0;
}

// 获取分数对应的标签类型
function getScoreType(score) {
  if (score >= 80) return 'success';
  if (score >= 60) return 'warning';
  return 'danger';
}

// 重置表单
function resetForm() {
  form.match_id = '';
  form.career_id = '';
  form.user_id = '';
  form.match_score = 60;
  form.match_dimension = '';
  form.match_basis = '';
  form.recommend_reason = '';
  form.recommend_priority = 3;
  form.is_favorite = 0;
  
  if (formRef.value) {
    formRef.value.clearValidate();
  }
}

// 分页
function handleSizeChange(val) {
  pageSize.value = val;
  currentPage.value = 1;
  getdata();
}

function handleCurrentChange(val) {
  currentPage.value = val;
  getdata();
}

// 搜索
function handleSearch() {
  console.log('[用户职业匹配] 搜索参数:', JSON.parse(JSON.stringify(searchForm)));
  currentPage.value = 1;
  getdata();
}

// 重置搜索
function handleReset() {
  searchForm.username = '';
  searchForm.careerName = '';
  searchForm.isFavorite = null;
  handleSearch();
}

// 新增
function adduser() {
  const currentUserId = localStorage.getItem('userId') || '';
  console.log('当前用户ID:', currentUserId);

  if (!currentUserId) {
    ElMessage.warning('未获取到用户ID，请先登录');
    return;
  }

  resetForm();
  isadd.value = true;
  form.user_id = currentUserId;
  console.log('表单初始数据:', form);
  dialogVisible.value = true;
}

// 查看
function handleView(row) {
  currentRow.value = row;
  viewDialogVisible.value = true;
}

// 编辑
function handleEdit(row) {
  isadd.value = false;
  Object.assign(form, {
    match_id: row.match_id || '',
    career_id: row.career_id || '',
    user_id: row.user_id || '',
    match_score: row.match_score || 60,
    match_dimension: row.match_dimension || '',
    match_basis: row.match_basis || '',
    recommend_reason: row.recommend_reason || '',
    recommend_priority: row.recommend_priority || 3,
    is_favorite: row.is_favorite || 0
  });
  dialogVisible.value = true;
}

// 提交
function updateperson() {
  console.log('=== 提交开始 ===');
  console.log('表单数据:', form);

  if (!form.user_id) {
    ElMessage.warning('用户ID不能为空，请先登录');
    return;
  }
  if (!form.career_id) {
    ElMessage.warning('请输入职业ID');
    return;
  }

  // 验证数字字段
  const userIdNum = parseInt(form.user_id);
  const careerIdNum = parseInt(form.career_id);

  if (isNaN(userIdNum) || userIdNum <= 0) {
    ElMessage.warning('用户ID必须是有效的正整数');
    return;
  }
  if (isNaN(careerIdNum) || careerIdNum <= 0) {
    ElMessage.warning('职业ID必须是有效的正整数');
    return;
  }

  // 表单验证
  formRef.value?.validate((valid) => {
    if (!valid) {
      ElMessage.error('请检查表单数据');
      return;
    }

    submitting.value = true;

    const submitData = {
      match_id: form.match_id || undefined,
      career_id: careerIdNum,
      user_id: userIdNum,
      match_score: parseFloat(form.match_score) || 0,
      match_dimension: form.match_dimension || '',
      match_basis: form.match_basis || '',
      recommend_reason: form.recommend_reason || '',
      recommend_priority: parseInt(form.recommend_priority) || 0,
      is_favorite: form.is_favorite ? 1 : 0
    };

    console.log('提交的数据:', submitData);

    // 根据是否有match_id决定调用新增还是更新接口
    const isUpdate = form.match_id && form.match_id !== '';
    const url = isUpdate
      ? 'http://127.0.0.1:8080/updateusercareer'
      : 'http://127.0.0.1:8080/addusercareer';

    console.log('请求URL:', url, '操作类型:', isUpdate ? '更新' : '新增');

    axios({
      method: 'post',
      url: url,
      data: submitData,
      headers: {
        'Content-Type': 'application/json'
      }
    }).then(res => {
      console.log('=== 后端响应 ===');
      console.log('完整响应:', res);
      console.log('响应数据:', res.data);
      console.log('响应状态码:', res.status);

      if (res.status === 200 || res.status === 201) {
        if (res.data.code === 0 || res.data.code === 200 ||
            res.data.msg === '添加成功' || res.data.msg === '更新成功' ||
            res.data.msg === 'success') {
          ElMessage.success(form.match_id ? '更新成功' : '添加成功');
          dialogVisible.value = false;
          getdata();
        } else {
          console.error('业务逻辑错误:', res.data);
          ElMessage.error(res.data.msg || res.data.message || '操作失败，请查看控制台');
        }
      } else {
        console.error('HTTP状态码错误:', res.status);
        ElMessage.error(`服务器返回错误状态码: ${res.status}`);
      }
    }).catch(err => {
      console.error("=== 请求失败 ===");
      console.error('完整错误:', err);

      if (err.response) {
        console.error('错误状态码:', err.response.status);
        console.error('错误数据:', err.response.data);
        console.error('错误头:', err.response.headers);

        const status = err.response.status;
        let errorMsg = `操作失败: ${status}`;

        if (status === 400) {
          errorMsg = '请求参数错误，请检查输入数据';
        } else if (status === 401) {
          errorMsg = '未授权，请先登录';
        } else if (status === 403) {
          errorMsg = '无权限执行此操作';
        } else if (status === 404) {
          errorMsg = '接口不存在，请联系管理员';
        } else if (status === 500) {
          errorMsg = '服务器内部错误，请联系管理员';
        }

        ElMessage.error(errorMsg);
      } else if (err.request) {
        console.error('请求已发出但无响应:', err.request);
        ElMessage.error('服务器无响应，请检查网络连接');
      } else {
        console.error('请求配置错误:', err.message);
        ElMessage.error(`请求失败: ${err.message}`);
      }
    }).finally(() => {
      submitting.value = false;
      console.log('=== 提交结束 ===');
    });
  });
}

// 删除
function handleDelete(matchId) {
  if (!matchId) {
    ElMessage.warning('缺少匹配ID，无法删除');
    return;
  }
  ElMessageBox.confirm(
    '确定要删除这条职业匹配记录吗？删除后将无法恢复。',
    '删除确认',
    {
      confirmButtonText: '确定删除',
      cancelButtonText: '取消',
      type: 'warning',
      confirmButtonClass: 'el-button--danger'
    }
  ).then(() => {
    axios({
      method: 'get',
      url: 'http://127.0.0.1:8080/deleteusercareer',
      params: { match_id: matchId }
    }).then(res => {
      ElMessage.success('删除成功');
      getdata();
    }).catch(err => {
      ElMessage.error('删除失败');
      console.error("删除失败：", err);
    });
  }).catch(() => {
    // 用户取消
  });
}
</script>

<style scoped>
.user-career-container {
  padding: 24px;
  background: #f5f7fa;
  min-height: 100vh;
}

/* 头部区域样式 - 与职业管理页面保持一致 */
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

/* 统计数据样式 - 与职业管理页面保持一致 */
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
  min-width: 120px;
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
  border-radius: 12px;
  border: none;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
}

.search-content {
  padding: 20px;
}

/* 操作栏样式 */
.action-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  padding: 0 8px;
}

.action-left {
  display: flex;
  gap: 12px;
  align-items: center;
}

.action-right {
  display: flex;
  gap: 12px;
  align-items: center;
}

.add-btn {
  border-radius: 8px;
  padding: 10px 24px;
  font-weight: 600;
  background: linear-gradient(135deg, #36D1DC 0%, #5B86E5 100%);
  border: none;
}

.add-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.4);
}

.count-tag {
  border-radius: 20px;
  padding: 6px 16px;
  font-weight: 600;
  background: #f8f9fa;
  border: 1px solid #e4e7ed;
  color: #606266;
}

/* 表格样式 */
.table-card {
  border-radius: 12px;
  border: none;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
  overflow: hidden;
}

.table-container {
  padding: 4px;
}

/* ID样式 */
.id-text {
  font-weight: 600;
  color: #303133;
  font-size: 14px;
}

/* 用户信息单元格样式 */
.user-info-cell {
  display: flex;
  align-items: center;
  gap: 12px;
  min-width: 0;
}

.user-avatar {
  flex-shrink: 0;
}

.user-details {
  flex: 1;
  min-width: 0;
}

.user-name {
  font-weight: 600;
  color: #303133;
  font-size: 14px;
  margin-bottom: 2px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.user-id {
  font-size: 12px;
  color: #909399;
}

/* 职业信息样式 */
.career-info {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.career-name {
  display: flex;
  align-items: center;
  font-weight: 500;
  color: #303133;
  font-size: 13px;
}

.industry-tag {
  font-weight: 500;
  padding: 2px 8px;
  max-width: 100px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* 分数标签样式 */
.score-tag {
  font-weight: 600;
  padding: 4px 12px;
  min-width: 60px;
  justify-content: center;
}

/* 维度文本样式 */
.dimension-text {
  font-size: 13px;
  color: #606266;
}

/* 优先级单元格样式 */
.priority-cell {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
}

.priority-rate {
  height: 20px;
}

.priority-text {
  font-size: 12px;
  color: #909399;
}

/* 理由单元格样式 */
.reason-cell {
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  max-width: 180px;
}

.reason-text {
  font-size: 13px;
  color: #606266;
}

/* 收藏标签样式 */
.favorite-tag {
  font-weight: 500;
  padding: 4px 8px;
}

/* 操作按钮样式 */
.operation-btns {
  display: flex;
  justify-content: center;
  gap: 8px;
  align-items: center;
}

.view-btn,
.edit-btn,
.delete-btn {
  padding: 4px 8px;
  border-radius: 4px;
  transition: all 0.3s ease;
}

.view-btn:hover {
  color: #409EFF;
  background: #ecf5ff;
}

.edit-btn:hover {
  color: #E6A23C;
  background: #fdf6ec;
}

.delete-btn:hover {
  color: #F56C6C;
  background: #fef0f0;
}

/* 分页样式 */
.pagination-container {
  margin-top: 24px;
  padding: 20px;
  display: flex;
  justify-content: center;
  border-top: 1px solid #e4e7ed;
}

/* 无数据样式 */
.no-data {
  color: #909399;
  font-style: italic;
  font-size: 13px;
}

/* 弹窗样式 */
.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  padding-top: 20px;
  border-top: 1px solid #e4e7ed;
}

/* 职业详情样式 */
.career-detail-container {
  padding: 4px 0;
}

.detail-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 16px;
}

.detail-icon {
  width: 48px;
  height: 48px;
  border-radius: 12px;
  background: linear-gradient(135deg, #36D1DC 0%, #5B86E5 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  font-size: 24px;
}

.header-info h3 {
  margin: 0 0 4px 0;
  font-size: 20px;
  font-weight: 700;
  color: #1f2937;
}

.detail-subtitle {
  margin: 0;
  font-size: 14px;
  color: #6b7280;
}

.header-right {
  display: flex;
  align-items: center;
}

.detail-score {
  padding: 6px 16px;
  font-size: 14px;
}

.detail-content {
  padding: 0 8px;
}

.user-detail {
  display: flex;
  align-items: center;
}

.detail-text {
  line-height: 1.6;
  color: #606266;
  font-size: 13px;
}

/* 响应式设计 */
@media (max-width: 1200px) {
  .header-content {
    flex-direction: column;
    gap: 24px;
    text-align: center;
  }

  .header-stats {
    width: 100%;
    justify-content: center;
    flex-wrap: wrap;
  }

  .stat-item {
    min-width: 100px;
  }
}

@media (max-width: 768px) {
  .user-career-container {
    padding: 16px;
  }

  .action-bar {
    flex-direction: column;
    gap: 16px;
    align-items: stretch;
  }

  .action-left,
  .action-right {
    width: 100%;
    justify-content: space-between;
  }

  .search-card .el-row {
    flex-direction: column;
    gap: 12px;
  }

  .search-card .el-col {
    width: 100%;
  }

  .table-container {
    overflow-x: auto;
  }

  .operation-btns {
    flex-direction: column;
    gap: 4px;
  }
}
</style>