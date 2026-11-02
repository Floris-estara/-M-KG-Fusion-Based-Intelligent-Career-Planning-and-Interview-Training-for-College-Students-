<template>
  <div class="learn-resource-management">
    <!-- 头部区域 -->
    <div class="header-container">
      <div class="header-content">
        <div class="title-section">
          <h1 class="page-title">
            <el-icon style="margin-right: 12px; vertical-align: middle;"><Collection /></el-icon>
            学习资源管理
          </h1>
          <p class="page-subtitle">管理系统学习资源与审核状态</p>
        </div>
        <div class="header-stats">
          <div class="stat-item">
            <div class="stat-number">{{ total || 0 }}</div>
            <div class="stat-label">总资源数</div>
          </div>
          <div class="stat-item">
            <div class="stat-number">{{ getStatusCount('1') }}</div>
            <div class="stat-label">已通过</div>
          </div>
          <div class="stat-item">
            <div class="stat-number">{{ getStatusCount('0') }}</div>
            <div class="stat-label">待审核</div>
          </div>
          <div class="stat-item">
            <div class="stat-number">{{ getStatusCount('3') }}</div>
            <div class="stat-label">已下架</div>
          </div>
        </div>
      </div>
    </div>

    <!-- 搜索区域 -->
    <el-card class="search-card" shadow="never">
      <div class="search-content">
        <div class="search-row">
          <div class="search-filters">
            <el-input 
              v-model="name" 
              placeholder="输入资源名称" 
              size="large"
              clearable
              @keyup.enter="searchbyname"
              style="width: 280px; margin-right: 16px;"
            >
              <template #prefix>
                <el-icon><Search /></el-icon>
              </template>
            </el-input>
            
            <el-select 
              v-model="statusFilter" 
              placeholder="审核状态" 
              clearable 
              size="large"
              style="width: 150px; margin-right: 16px;"
            >
              <el-option label="全部状态" value=""></el-option>
              <el-option label="待审核" value="0"></el-option>
              <el-option label="已通过" value="1"></el-option>
              <el-option label="已驳回" value="2"></el-option>
              <el-option label="已下架" value="3"></el-option>
            </el-select>
            
            <el-button 
              type="primary" 
              size="large" 
              @click="searchbyname"
              :icon="Search"
            >
              搜索
            </el-button>
            <el-button 
              size="large" 
              @click="resetSearch"
              :icon="Refresh"
            >
              重置
            </el-button>
          </div>
          
          <div class="action-buttons">
            <el-button 
              type="primary" 
              @click="addlearn" 
              :icon="Plus"
              class="add-btn"
            >
              新增资源
            </el-button>
          </div>
        </div>
      </div>
    </el-card>

    <!-- 数据表格 -->
    <el-card class="table-card" shadow="never">
      <template #header>
        <div class="table-header">
          <span class="table-title">学习资源列表</span>
          <div class="table-actions">
            <el-tag type="info" size="large" class="count-tag">
              共 {{ total }} 个资源
            </el-tag>
          </div>
        </div>
      </template>

      <el-table 
        :data="learnlist" 
        style="width: 100%"
        v-loading="loading"
        stripe
        border
        @selection-change="handleSelectionChange"
        :header-cell-style="{ 
          background: '#f8f9fa', 
          color: '#333', 
          fontWeight: '600',
          fontSize: '14px'
        }"
        :cell-style="{ padding: '12px 8px' }"
      >
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column prop="id" label="资源ID" width="90" align="center" />
        <el-table-column prop="resource_name" label="资源名称" width="180">
          <template #default="scope">
            <div class="resource-name-cell">
              <span class="resource-name">{{ scope.row.resource_name }}</span>
              <div v-if="isExpiring(scope.row.validity_end)" class="expire-warning">
                <el-icon style="margin-right: 2px; font-size: 12px;"><Warning /></el-icon>
                即将过期
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="资源类型" width="120" align="center">
          <template #default="scope">
            <el-tag 
              v-if="scope.row.resource_type" 
              :type="getResourceTypeTag(scope.row.resource_type)" 
              effect="light"
              size="small"
            >
              {{ scope.row.resource_type }}
            </el-tag>
            <span v-else class="no-data">-</span>
          </template>
        </el-table-column>
        <el-table-column label="封面图片" width="120" align="center">
          <template #default="scope">
            <div v-if="scope.row.cover_url" class="cover-container">
              <el-image
                :src="scope.row.cover_url"
                class="cover-image"
                :preview-src-list="[scope.row.cover_url]"
                fit="cover"
                preview-teleported
              >
                <template #error>
                  <div class="cover-placeholder">
                    <el-icon><Picture /></el-icon>
                  </div>
                </template>
                <template #placeholder>
                  <div class="cover-loading">
                    <el-icon><Loading /></el-icon>
                  </div>
                </template>
              </el-image>
            </div>
            <el-tag v-else type="info" effect="light" size="small">无封面</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100" align="center">
          <template #default="scope">
            <el-tag 
              :type="getStatusType(scope.row.status)" 
              effect="light"
              size="small"
              class="status-tag"
            >
              <el-icon v-if="scope.row.status === '0'" style="margin-right: 2px; font-size: 12px;"><Clock /></el-icon>
              <el-icon v-if="scope.row.status === '1'" style="margin-right: 2px; font-size: 12px;"><CircleCheck /></el-icon>
              <el-icon v-if="scope.row.status === '2'" style="margin-right: 2px; font-size: 12px;"><CloseBold /></el-icon>
              <el-icon v-if="scope.row.status === '3'" style="margin-right: 2px; font-size: 12px;"><Remove /></el-icon>
              {{ getStatusLabel(scope.row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="有效期" width="240" align="center">
          <template #default="scope">
            <div class="validity-cell">
              <div class="validity-item">
                <el-icon style="margin-right: 4px; color: #409EFF; font-size: 12px;"><Calendar /></el-icon>
                <span>{{ formatDisplayDate(scope.row.validity_start) || '未设置' }}</span>
              </div>
              <div class="validity-item">
                <el-icon style="margin-right: 4px; color: #67c23a; font-size: 12px;"><Calendar /></el-icon>
                <span>{{ formatDisplayDate(scope.row.validity_end) || '未设置' }}</span>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="上传人" width="100" align="center">
          <template #default="scope">
            <el-tag v-if="scope.row.upload_user_id" type="info" effect="light" size="small">
              <el-icon style="margin-right: 2px; font-size: 12px;"><User /></el-icon>
              {{ scope.row.upload_user_id }}
            </el-tag>
            <span v-else class="no-data">-</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="280" fixed="right" align="center">
          <template #default="scope">
            <div class="operation-btns">
              <el-button
                size="small"
                type="info"
                plain
                @click="previewResource(scope.row)" 
                :icon="View"
                class="action-btn"
                :disabled="!scope.row.resource_url"
              >
                预览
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
                type="success"
                plain
                @click="changeStatus(scope.row, '1')" 
                :icon="CircleCheck"
                class="action-btn"
                :disabled="scope.row.status === '1'"
              >
                通过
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

    <!-- 新增/编辑弹窗 -->
    <el-dialog 
      v-model="dialogVisible" 
      :title="isadd ? '新增学习资源' : '编辑学习资源'" 
      width="700px"
      :close-on-click-modal="false"
    >
      <el-form 
        :model="addform" 
        label-width="100px" 
        label-position="right"
        :rules="formRules"
        ref="formRef"
      >
        <el-form-item v-if="!isadd" label="资源ID" prop="id">
          <el-input v-model="addform.id" disabled />
        </el-form-item>
        
        <el-form-item label="资源名称" prop="resource_name">
          <el-input 
            v-model="addform.resource_name" 
            placeholder="请输入资源名称"
            clearable
            show-word-limit
            maxlength="50"
          />
        </el-form-item>
        
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="资源类型" prop="resource_type">
              <el-select 
                v-model="addform.resource_type" 
                placeholder="请选择资源类型"
                style="width: 100%"
              >
                <el-option label="课程" value="课程"></el-option>
                <el-option label="软件" value="软件"></el-option>
                <el-option label="书籍" value="书籍"></el-option>
                <el-option label="文档" value="文档"></el-option>
                <el-option label="视频" value="视频"></el-option>
                <el-option label="工具" value="工具"></el-option>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="审核状态" prop="status">
              <el-select v-model="addform.status" placeholder="请选择状态" style="width: 100%">
                <el-option label="待审核" value="0"></el-option>
                <el-option label="已通过" value="1"></el-option>
                <el-option label="已驳回" value="2"></el-option>
                <el-option label="已下架" value="3"></el-option>
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="封面URL" prop="cover_url">
          <el-input 
            v-model="addform.cover_url" 
            placeholder="请输入封面图片URL"
            clearable
          >
            <template #append>
              <el-button @click="previewCover">预览</el-button>
            </template>
          </el-input>
        </el-form-item>

        <el-form-item label="资源描述" prop="description">
          <el-input 
            v-model="addform.description" 
            type="textarea" 
            :rows="3" 
            placeholder="请输入资源描述"
            show-word-limit
            maxlength="200"
          />
        </el-form-item>

        <el-form-item label="资源URL" prop="resource_url">
          <el-input 
            v-model="addform.resource_url" 
            placeholder="请输入资源访问URL"
            clearable
          />
        </el-form-item>

        <el-form-item label="上传人ID" prop="upload_user_id">
          <el-input 
            v-model="addform.upload_user_id" 
            type="number" 
            placeholder="请输入上传人ID"
            clearable
          />
        </el-form-item>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="开始时间" prop="validity_start">
              <el-date-picker
                v-model="addform.validity_start"
                type="datetime"
                placeholder="请选择开始时间"
                style="width: 100%;"
                :disabled-date="disabledStartDate"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="结束时间" prop="validity_end">
              <el-date-picker
                v-model="addform.validity_end"
                type="datetime"
                placeholder="请选择结束时间"
                style="width: 100%;"
                :disabled-date="disabledEndDate"
              />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="dialogVisible = false" size="large">取消</el-button>
          <el-button type="primary" @click="updatelearn" size="large" :loading="formLoading">
            确认{{ isadd ? '添加' : '修改' }}
          </el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import axios from 'axios';
import { ref, onMounted, reactive, computed } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { 
  Collection, Search, Refresh, Plus, Edit, Delete,
  View, CircleCheck, Clock, CloseBold, Remove,
  Calendar, User, Picture, Loading, Warning
} from '@element-plus/icons-vue';

// 核心数据
const learnlist = ref([]);
const total = ref(0);
const loading = ref(false);
const formLoading = ref(false);
const selectedRows = ref([]);
const dialogVisible = ref(false);
const formRef = ref(null);
const isadd = ref(false);

// 筛选条件
const name = ref('');
const statusFilter = ref('');

// 分页
const currentPage = ref(1);
const pageSize = ref(10);

// 学习资源表单
const addform = reactive({
  id: '',
  resource_name: '',
  resource_type: '',
  description: '',
  cover_url: '',
  resource_url: '',
  upload_user_id: '',
  status: '0',
  validity_start: null,
  validity_end: null
});

// 表单验证规则
const formRules = {
  resource_name: [
    { required: true, message: '请输入资源名称', trigger: 'blur' },
    { min: 2, max: 50, message: '长度在 2 到 50 个字符', trigger: 'blur' }
  ],
  resource_type: [
    { required: true, message: '请选择资源类型', trigger: 'change' }
  ],
  resource_url: [
    { required: true, message: '请输入资源URL', trigger: 'blur' },
    { type: 'url', message: '请输入有效的URL地址', trigger: 'blur' }
  ],
  upload_user_id: [
    { required: true, message: '请输入上传人ID', trigger: 'blur' },
    { type: 'number', message: '上传人ID必须为数字', trigger: 'blur' }
  ],
  status: [
    { required: true, message: '请选择审核状态', trigger: 'change' }
  ],
  validity_start: [
    { required: true, message: '请选择开始时间', trigger: 'change' }
  ],
  validity_end: [
    { required: true, message: '请选择结束时间', trigger: 'change' }
  ]
};

onMounted(() => {
  getdata();
});

// 工具函数
const formatDisplayDate = (dateStr) => {
  if (!dateStr) return '';
  try {
    const date = new Date(dateStr);
    return date.toLocaleString('zh-CN', {
      year: 'numeric',
      month: '2-digit',
      day: '2-digit',
      hour: '2-digit',
      minute: '2-digit',
      hour12: false
    }).replace(/\//g, '-');
  } catch (e) {
    return dateStr;
  }
};

const getStatusLabel = (status) => {
  const statusMap = {
    '0': '待审核',
    '1': '已通过', 
    '2': '已驳回',
    '3': '已下架'
  };
  return statusMap[status] || '未知状态';
};

const getStatusType = (status) => {
  const typeMap = {
    '0': 'info',
    '1': 'success',
    '2': 'warning', 
    '3': 'danger'
  };
  return typeMap[status] || 'info';
};

const getResourceTypeTag = (type) => {
  switch (type) {
    case '课程': return 'warning';
    case '软件': return 'success';
    case '书籍': return 'info';
    case '文档': return '';
    case '视频': return 'danger';
    case '工具': return 'primary';
    default: return '';
  }
};

const isExpiring = (endDate) => {
  if (!endDate) return false;
  const end = new Date(endDate);
  const now = new Date();
  const diffDays = Math.ceil((end - now) / (1000 * 60 * 60 * 24));
  return diffDays <= 7 && diffDays > 0;
};

const getStatusCount = (status) => {
  return learnlist.value.filter(item => item.status === status).length;
};

// 数据加载
const getdata = () => {
  loading.value = true;
  
  const params = {
    pageNum: currentPage.value,
    pageSize: pageSize.value
  };

  if (name.value) {
    params.search = name.value;
  }

  axios({
    method: 'get',
    url: 'http://127.0.0.1:8080/getresourcebypage',
    params: params
  }).then(res => {
    if (res.data.code === 0 || res.data.code === 200) {
      const data = res.data.data || res.data;
      learnlist.value = data.list || [];
      total.value = data.total || 0;
    } else {
      ElMessage.error('加载失败：' + res.data.msg);
    }
  }).catch(err => {
    console.error('加载失败:', err);
    ElMessage.error('网络异常');
  }).finally(() => {
    loading.value = false;
  });
};

// 重置搜索
const resetSearch = () => {
  name.value = '';
  statusFilter.value = '';
  currentPage.value = 1;
  getdata();
};

// 搜索功能
const searchbyname = () => {
  currentPage.value = 1;
  getdata();
};

// 分页处理
const handleCurrentChange = (page) => {
  currentPage.value = page;
  getdata();
};

const handleSizeChange = (size) => {
  pageSize.value = size;
  currentPage.value = 1;
  getdata();
};

// 选择行
const handleSelectionChange = (selection) => {
  selectedRows.value = selection;
};

// 新增资源
const addlearn = () => {
  isadd.value = true;
  dialogVisible.value = true;
  
  Object.keys(addform).forEach(key => {
    addform[key] = '';
  });
  addform.status = '0';
  addform.validity_start = null;
  addform.validity_end = null;
  
  if (formRef.value) {
    formRef.value.clearValidate();
  }
};

// 编辑资源
const handleEdit = (row) => {
  isadd.value = false;
  dialogVisible.value = true;
  
  Object.assign(addform, {
    id: row.id,
    resource_name: row.resource_name,
    resource_type: row.resource_type,
    description: row.description,
    cover_url: row.cover_url,
    resource_url: row.resource_url,
    upload_user_id: row.upload_user_id,
    status: row.status?.toString() || '0',
    validity_start: row.validity_start ? new Date(row.validity_start) : null,
    validity_end: row.validity_end ? new Date(row.validity_end) : null
  });
  
  if (formRef.value) {
    formRef.value.clearValidate();
  }
};

// 预览资源
const previewResource = (row) => {
  if (row.resource_url) {
    let url = row.resource_url;
    if (!url.startsWith('http')) {
      url = `https://${url}`;
    }
    window.open(url, '_blank');
  } else {
    ElMessage.warning('资源链接无效');
  }
};

// 预览封面
const previewCover = () => {
  if (addform.cover_url) {
    window.open(addform.cover_url, '_blank');
  } else {
    ElMessage.warning('请先输入封面URL');
  }
};

// 日期禁用规则
const disabledStartDate = (date) => {
  return date < new Date(new Date().setHours(0, 0, 0, 0));
};

const disabledEndDate = (date) => {
  if (!addform.validity_start) return false;
  return date < new Date(addform.validity_start);
};

// 修改状态
const changeStatus = async (row, newStatus) => {
  try {
    await ElMessageBox.confirm(
      `确定要将资源 "${row.resource_name}" 设置为${getStatusLabel(newStatus)}吗？`,
      '状态修改确认',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    );
    
    loading.value = true;
    
    const params = {
      id: row.id,
      status: newStatus
    };
    
    const response = await axios({
      method: 'post',
      url: 'http://127.0.0.1:8080/updateresource',
      params: params
    });
    
    if (response.data.code === 0 || response.data.msg === '更新成功') {
      ElMessage.success('状态修改成功');
      getdata();
    } else {
      throw new Error(response.data.msg || '状态修改失败');
    }
  } catch (error) {
    if (error !== 'cancel') {
      console.error('状态修改失败:', error);
      ElMessage.error(error.message || '状态修改失败');
    }
  } finally {
    loading.value = false;
  }
};

// 删除资源
const handleDelete = async (id) => {
  try {
    await ElMessageBox.confirm('确定要删除这条学习资源吗？', '删除确认', {
      confirmButtonText: '确定删除',
      cancelButtonText: '取消',
      type: 'warning',
      confirmButtonClass: 'el-button--danger',
      center: true
    });
    
    loading.value = true;
    
    const response = await axios.get('http://127.0.0.1:8080/deleteresource', {
      params: { id: id }
    });
    
    const { code, msg } = response.data || {};
    
    if (code === 0) {
      ElMessage.success(msg || '删除成功');
      getdata();
    } else {
      ElMessage.error(msg || '删除失败');
    }
  } catch (error) {
    if (error.name === 'CanceledError') {
      ElMessage.info('已取消删除');
    } else {
      console.error('删除失败:', error);
      const errMsg = error.response?.data?.msg || error.message || '删除失败';
      ElMessage.error(errMsg);
    }
  } finally {
    loading.value = false;
  }
};

// 日期格式化
const formatDate = (date) => {
  if (!date) return '';
  try {
    const d = new Date(date);
    const year = d.getFullYear();
    const month = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    const hours = String(d.getHours()).padStart(2, '0');
    const minutes = String(d.getMinutes()).padStart(2, '0');
    const seconds = String(d.getSeconds()).padStart(2, '0');
    return `${year}-${month}-${day} ${hours}:${minutes}:${seconds}`;
  } catch (e) {
    return date;
  }
};

// 更新资源
const updatelearn = async () => {
  if (!formRef.value) return;

  try {
    await formRef.value.validate();

    formLoading.value = true;

    const params = {
      resource_name: addform.resource_name.trim(),
      resource_type: addform.resource_type.trim(),
      description: addform.description?.trim() || '',
      cover_url: addform.cover_url?.trim() || '',
      resource_url: addform.resource_url.trim(),
      upload_user_id: Number(addform.upload_user_id),
      status: Number(addform.status),
      validity_start: formatDate(addform.validity_start),
      validity_end: formatDate(addform.validity_end)
    };

    if (!isadd.value) {
      params.id = Number(addform.id);
    }

    const url = isadd.value ? 'http://127.0.0.1:8080/addlearn11' : 'http://127.0.0.1:8080/updateresource';
    const successMsg = isadd.value ? '新增成功' : '修改成功';

    console.log('[学习资源] 请求URL:', url);
    console.log('[学习资源] 请求参数:', params);

    const response = await axios({
      method: 'post',
      url: url,
      params: params
    });

    console.log('[学习资源] 响应数据:', response.data);

    if (response.data.code === 0 || response.data.msg === '添加成功' || response.data.msg === '更新成功') {
      ElMessage.success(successMsg);
      dialogVisible.value = false;
      getdata();
    } else {
      throw new Error(response.data.msg || `${isadd.value ? '新增' : '修改'}失败`);
    }
  } catch (error) {
    if (error.name !== 'CanceledError') {
      console.error('[学习资源] 操作失败:', error);
      console.error('[学习资源] 错误响应:', error.response);
      console.error('[学习资源] 错误请求:', error.request);
      console.error('[学习资源] 错误配置:', error.config);

      let errorMsg = '操作失败';
      if (error.response) {
        // 服务器响应了错误状态码
        errorMsg = error.response.data?.msg || error.response.statusText || `服务器错误(${error.response.status})`;
      } else if (error.request) {
        // 请求已发送但没有收到响应
        errorMsg = '服务器无响应，请检查网络连接';
      } else {
        // 请求配置出错
        errorMsg = error.message || '操作失败';
      }
      ElMessage.error(errorMsg);
    }
  } finally {
    formLoading.value = false;
  }
};
</script>

<style scoped>
.learn-resource-management {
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

.search-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 20px;
}

.search-filters {
  display: flex;
  align-items: center;
  flex: 1;
  flex-wrap: wrap;
  gap: 12px;
}

.action-buttons {
  flex-shrink: 0;
}

.add-btn {
  border-radius: 8px;
  padding: 10px 20px;
  font-weight: 600;
  transition: all 0.3s ease;
}

.add-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(64, 158, 255, 0.4);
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

.count-tag {
  border-radius: 20px;
  padding: 6px 16px;
  font-weight: 600;
  background: linear-gradient(135deg, #f0f9ff 0%, #e0f2fe 100%);
  border: 1px solid #bae6fd;
  color: #0369a1;
}

/* 表格单元格样式 */
.resource-name-cell {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.resource-name {
  font-weight: 500;
  color: #303133;
  word-break: break-word;
}

.expire-warning {
  display: inline-flex;
  align-items: center;
  font-size: 11px;
  color: #e6a23c;
  background: rgba(230, 162, 60, 0.1);
  padding: 2px 6px;
  border-radius: 10px;
  width: fit-content;
}

/* 封面图片样式 */
.cover-container {
  display: flex;
  justify-content: center;
}

.cover-image {
  width: 60px;
  height: 60px;
  border-radius: 8px;
  border: 1px solid #e4e7ed;
  cursor: pointer;
  transition: all 0.3s ease;
}

.cover-image:hover {
  border-color: #409EFF;
  transform: scale(1.05);
}

.cover-placeholder {
  width: 60px;
  height: 60px;
  background: #f0f2f5;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #909399;
  font-size: 20px;
  border: 1px dashed #dcdfe6;
}

.cover-loading {
  width: 60px;
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #409EFF;
}

.status-tag {
  display: inline-flex;
  align-items: center;
  font-weight: 500;
}

/* 有效期样式 */
.validity-cell {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.validity-item {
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

/* 操作按钮样式 */
.operation-btns {
  display: flex;
  justify-content: center;
  gap: 6px;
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
  padding: 20px 0;
  border-top: 1px solid #e4e7ed;
  display: flex;
  justify-content: center;
}

/* 弹窗样式 */
.dialog-footer {
  padding: 10px 20px 20px;
  text-align: right;
}

/* 响应式设计 */
@media (max-width: 1200px) {
  .search-row {
    flex-direction: column;
    align-items: stretch;
    gap: 16px;
  }
  
  .action-buttons {
    align-self: flex-end;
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

  .search-filters {
    flex-direction: column;
    width: 100%;
  }

  .search-filters :deep(.el-input),
  .search-filters :deep(.el-select) {
    width: 100% !important;
    margin-right: 0 !important;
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

@media (max-width: 480px) {
  .learn-resource-management {
    padding: 12px;
  }

  .header-container {
    padding: 20px;
  }

  .header-stats {
    grid-template-columns: repeat(2, 1fr);
    width: 100%;
  }

  .stat-item {
    width: 100%;
  }
}
</style>