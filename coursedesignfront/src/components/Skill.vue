<template>
  <div class="skill-management">
    <!-- 头部区域 - 统一渐变背景 -->
    <div class="header-container">
      <div class="header-content">
        <div class="title-section">
          <h1 class="page-title">
            <el-icon style="margin-right: 12px; vertical-align: middle;"><DataLine /></el-icon>
            技能管理
          </h1>
          <p class="page-subtitle">管理系统技能信息与分类</p>
        </div>
        <div class="header-stats">
          <div class="stat-item">
            <div class="stat-number">{{ total }}</div>
            <div class="stat-label">技能总数</div>
          </div>
          <div class="stat-item">
            <div class="stat-number">{{ hardSkills }}</div>
            <div class="stat-label">硬技能</div>
          </div>
          <div class="stat-item">
            <div class="stat-number">{{ softSkills }}</div>
            <div class="stat-label">软技能</div>
          </div>
          <div class="stat-item">
            <div class="stat-number">{{ categoriesCount }}</div>
            <div class="stat-label">种类数</div>
          </div>
        </div>
      </div>
    </div>

    <!-- 搜索区域 - 统一卡片设计 -->
    <el-card class="search-card" shadow="never">
      <div class="search-content">
        <el-row :gutter="20" align="middle">
          <el-col :span="6">
            <el-input 
              v-model="name" 
              placeholder="请输入技能名字搜索" 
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
            <el-select
              v-model="filterType"
              placeholder="技能类型"
              size="large"
              clearable
              style="width: 100%"
            >
              <el-option label="硬技能" value="0" />
              <el-option label="软技能" value="1" />
            </el-select>
          </el-col>
          <el-col :span="6">
            <el-select
              v-model="filterLevel"
              placeholder="技能等级"
              size="large"
              clearable
              style="width: 100%"
            >
              <el-option label="入门" value="入门" />
              <el-option label="初级" value="初级" />
              <el-option label="中级" value="中级" />
              <el-option label="高级" value="高级" />
              <el-option label="专家" value="专家" />
            </el-select>
          </el-col>
          <el-col :span="6">
            <el-button 
              type="primary" 
              size="large" 
              @click="searchbyname"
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
        <el-button type="primary" @click="addskill" :icon="Plus" class="add-btn">
          新增技能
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
          :data="skillist"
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
          row-key="id"
        >
          <!-- ID列 -->
          <el-table-column prop="id" label="ID" width="80" align="center" fixed="left">
            <template #default="scope">
              <span class="id-text">#{{ scope.row.id }}</span>
            </template>
          </el-table-column>
          
          <!-- 技能名称 -->
          <el-table-column prop="skill_name" label="技能名称" width="150" fixed="left">
            <template #default="scope">
              <div class="skill-name-cell">
                <el-icon style="color: #409EFF; margin-right: 8px; font-size: 16px;"><DataLine /></el-icon>
                <span class="name-text" :title="scope.row.skill_name">
                  {{ scope.row.skill_name }}
                </span>
              </div>
            </template>
          </el-table-column>
          
          <!-- 技能类型 -->
          <el-table-column prop="skill_type" label="技能类型" width="100" align="center">
            <template #default="scope">
              <el-tag
                :type="scope.row.skill_type === '0' ? 'primary' : 'success'"
                effect="plain"
                class="type-tag"
              >
                {{ scope.row.skill_type === '0' ? '硬技能' : '软技能' }}
              </el-tag>
            </template>
          </el-table-column>
          
          <!-- 技能种类 -->
          <el-table-column prop="category" label="技能种类" width="140" show-overflow-tooltip>
            <template #default="scope">
              <el-tag v-if="scope.row.category" type="info" effect="plain" size="small" class="category-tag">
                {{ scope.row.category }}
              </el-tag>
              <span v-else class="no-data">-</span>
            </template>
          </el-table-column>
          
          <!-- 技能详情 -->
          <el-table-column prop="description" label="技能描述" min-width="200" show-overflow-tooltip>
            <template #default="scope">
              <div class="description-cell">
                <span v-if="scope.row.description" class="description-text">
                  {{ scope.row.description }}
                </span>
                <span v-else class="no-data">-</span>
              </div>
            </template>
          </el-table-column>
          
          <!-- 技能等级 -->
          <el-table-column prop="proficiency" label="技能等级" width="100" align="center">
            <template #default="scope">
              <el-tag
                v-if="scope.row.proficiency"
                :type="getProficiencyType(scope.row.proficiency)"
                effect="light"
                class="level-tag"
              >
                <el-icon v-if="scope.row.proficiency === '专家'" style="margin-right: 2px; font-size: 10px;"><Trophy /></el-icon>
                <el-icon v-else-if="scope.row.proficiency === '高级'" style="margin-right: 2px; font-size: 10px;"><Medal /></el-icon>
                <el-icon v-else style="margin-right: 2px; font-size: 10px;"><Star /></el-icon>
                {{ scope.row.proficiency }}
              </el-tag>
              <span v-else class="no-data">-</span>
            </template>
          </el-table-column>
          
          <!-- 操作列 -->
          <el-table-column label="操作" width="160" fixed="right" align="center">
            <template #default="scope">
              <div class="operation-btns">
                <el-button
                  size="small"
                  type="primary"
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
                  @click="handleDelete(scope.row.id)"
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

    <!-- 新增/编辑弹窗 -->
    <el-dialog
      v-model="dialogVisible"
      :title="isadd ? '新增技能' : '编辑技能'"
      width="600px"
      :close-on-click-modal="false"
      @close="resetForm"
    >
      <el-form
        ref="formRef"
        :model="addform"
        :rules="formRules"
        label-width="100px"
        size="default"
        style="max-width: 500px"
      >
        <el-form-item label="技能ID" v-if="!isadd">
          <el-input v-model="addform.id" disabled />
        </el-form-item>
        
        <el-form-item label="技能名称" prop="skill_name">
          <el-input
            v-model="addform.skill_name"
            placeholder="请输入技能名称"
            clearable
          >
            <template #prefix>
              <el-icon><DataLine /></el-icon>
            </template>
          </el-input>
        </el-form-item>

        <el-form-item label="技能类型" prop="skill_type">
          <el-select
            v-model="addform.skill_type"
            placeholder="请选择技能类型"
            style="width: 100%"
          >
            <el-option label="硬技能" value="0" />
            <el-option label="软技能" value="1" />
          </el-select>
        </el-form-item>

        <el-form-item label="技能种类">
          <el-input
            v-model="addform.category"
            placeholder="请输入技能种类"
            clearable
          >
            <template #prefix>
              <el-icon><Folder /></el-icon>
            </template>
          </el-input>
        </el-form-item>

        <el-form-item label="技能描述">
          <el-input
            v-model="addform.description"
            type="textarea"
            :rows="3"
            placeholder="请输入技能描述"
            maxlength="200"
            show-word-limit
          />
        </el-form-item>

        <el-form-item label="技能等级">
          <el-select
            v-model="addform.proficiency"
            placeholder="请选择技能等级"
            style="width: 100%"
          >
            <el-option label="入门" value="入门" />
            <el-option label="初级" value="初级" />
            <el-option label="中级" value="中级" />
            <el-option label="高级" value="高级" />
            <el-option label="专家" value="专家" />
          </el-select>
        </el-form-item>
      </el-form>

      <template #footer>
        <span class="dialog-footer">
          <el-button @click="dialogVisible = false" size="large">取消</el-button>
          <el-button
            type="primary"
            @click="updateskill"
            :loading="submitting"
            size="large"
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
import { ref, onMounted, reactive, computed } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import {
  Search, Plus, Edit, Delete, DataLine,
  Refresh, Folder, Trophy, Medal, Star
} from '@element-plus/icons-vue';

const loading = ref(false);
const submitting = ref(false);
const filterType = ref('');
const filterLevel = ref('');

onMounted(() => {
  getdata();
});

const skillist = ref([]);
const total = ref(0);
const pageSize = ref(10);
const currentPage = ref(1);
const name = ref('');

// 计算统计数据
const hardSkills = computed(() => {
  return skillist.value.filter(item => item.skill_type === '0').length;
});

const softSkills = computed(() => {
  return skillist.value.filter(item => item.skill_type === '1').length;
});

const categoriesCount = computed(() => {
  const categories = new Set(skillist.value.map(item => item.category).filter(Boolean));
  return categories.size;
});

// 获取技能等级标签类型
function getProficiencyType(proficiency) {
  const types = {
    '入门': 'info',
    '初级': 'success', 
    '中级': 'warning',
    '高级': 'danger',
    '专家': 'primary'
  };
  return types[proficiency] || 'info';
}

// 表单验证规则
const formRules = {
  skill_name: [
    { required: true, message: '请输入技能名称', trigger: 'blur' },
    { min: 2, max: 50, message: '技能名称长度应为2-50个字符', trigger: 'blur' }
  ],
  skill_type: [
    { required: true, message: '请选择技能类型', trigger: 'change' }
  ]
};

function getdata() {
  loading.value = true;
  axios({
    method: 'get',
    url: 'http://127.0.0.1:8080/skillistbypage',
    params: {
      pageNum: currentPage.value,
      pageSize: pageSize.value
    }
  }).then(res => {
    const data = res.data.data || {};
    skillist.value = data.list || [];
    total.value = data.total || 0;
  }).catch(err => {
    console.error('获取数据失败:', err);
    ElMessage.error('获取技能数据失败');
  }).finally(() => {
    loading.value = false;
  });
}

function searchbyname() {
  if (!name.value.trim() && !filterType.value && !filterLevel.value) {
    getdata();
    return;
  }
  
  loading.value = true;
  axios({
    method: 'get',
    url: 'http://127.0.0.1:8080/skilllistbyname',
    params: {
      name: name.value.trim(),
      type: filterType.value,
      level: filterLevel.value
    }
  }).then(res => {
    skillist.value = res.data.data || [];
    total.value = skillist.value.length;
    currentPage.value = 1;
    
    if (skillist.value.length === 0) {
      ElMessage.info('未找到相关技能');
    } else {
      ElMessage.success(`搜索到 ${skillist.value.length} 条记录`);
    }
  }).catch(err => {
    console.error('搜索失败:', err);
    ElMessage.error('搜索失败');
  }).finally(() => {
    loading.value = false;
  });
}

function resetSearch() {
  name.value = '';
  filterType.value = '';
  filterLevel.value = '';
  currentPage.value = 1;
  getdata();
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

function handleDelete(id) {
  const deleteId = Number(id);
  if (isNaN(deleteId)) {
    return ElMessage.error('技能ID无效，无法删除');
  }
  
  ElMessageBox.confirm(
    '确定要删除这个技能吗？此操作将永久删除技能数据，且不可恢复。',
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
      url: 'http://127.0.0.1:8080/deleteskillbyid1',
      params: { id: deleteId }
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
      ElMessage.error('删除失败');
    });
  }).catch(() => {
    // 用户取消删除
  });
}

const dialogVisible = ref(false);
const addform = reactive({
  id: '',
  skill_name: '',
  skill_type: '',
  category: '',
  description: '',
  proficiency: '',
});
const isadd = ref(false);
const formRef = ref(null);

function handleEdit(row) {
  isadd.value = false;
  dialogVisible.value = true;
  
  // 填充数据
  addform.id = row.id || '';
  addform.skill_name = row.skill_name || '';
  addform.skill_type = row.skill_type || '';
  addform.category = row.category || '';
  addform.description = row.description || '';
  addform.proficiency = row.proficiency || '';
  
  // 清除验证
  if (formRef.value) {
    formRef.value.clearValidate();
  }
}

function addskill() {
  isadd.value = true;
  dialogVisible.value = true;
  resetForm();
  
  // 清除验证
  if (formRef.value) {
    formRef.value.clearValidate();
  }
}

function resetForm() {
  addform.id = '';
  addform.skill_name = '';
  addform.skill_type = '';
  addform.category = '';
  addform.description = '';
  addform.proficiency = '';
  
  if (formRef.value) {
    formRef.value.clearValidate();
  }
}

function updateskill() {
  formRef.value.validate((valid) => {
    if (!valid) {
      ElMessage.error('请填写完整信息');
      return;
    }
    
    submitting.value = true;
    
    const url = isadd.value ? 'http://127.0.0.1:8080/addskill' : 'http://127.0.0.1:8080/updateskill';
    const method = 'post';
    
    axios({
      method: method,
      url: url,
      data: addform,
      headers: {
        'Content-Type': 'application/json'
      }
    }).then(res => {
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
      console.error('操作失败:', err);
      ElMessage.error('操作失败');
    }).finally(() => {
      submitting.value = false;
    });
  });
}
</script>

<style scoped>
.skill-management {
  padding: 24px;
  background: #f5f7fa;
  min-height: 100vh;
}

/* 头部区域样式 - 统一渐变背景 */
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

/* 统计数据样式 - 统一设计 */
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

/* 技能名称单元格样式 */
.skill-name-cell {
  display: flex;
  align-items: center;
  min-width: 0;
}

.name-text {
  font-weight: 600;
  color: #303133;
  font-size: 14px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  flex: 1;
  min-width: 0;
}

/* 类型标签样式 */
.type-tag {
  font-weight: 500;
  padding: 6px 12px;
  min-width: 70px;
}

/* 种类标签样式 */
.category-tag {
  font-weight: 500;
  padding: 4px 10px;
  max-width: 130px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* 描述单元格样式 */
.description-cell {
  line-height: 1.6;
}

.description-text {
  font-size: 13px;
  color: #606266;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

/* 等级标签样式 */
.level-tag {
  font-weight: 500;
  padding: 6px 12px;
  min-width: 70px;
  justify-content: center;
}

/* 操作按钮样式 */
.operation-btns {
  display: flex;
  justify-content: center;
  gap: 8px;
  align-items: center;
}

.edit-btn,
.delete-btn {
  padding: 4px 8px;
  border-radius: 4px;
  transition: all 0.3s ease;
}

.edit-btn:hover {
  color: #409EFF;
  background: #ecf5ff;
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
  .skill-management {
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