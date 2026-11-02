<template>
  <div class="career-skill-management">
    <!-- 头部区域 - 统一渐变背景 -->
    <div class="header-container">
      <div class="header-content">
        <div class="title-section">
          <h1 class="page-title">
            <el-icon style="margin-right: 12px; vertical-align: middle;"><Connection /></el-icon>
            职业技能管理
          </h1>
          <p class="page-subtitle">管理职业与技能的关联关系</p>
        </div>
        <div class="header-stats">
          <div class="stat-item">
            <div class="stat-number">{{ total }}</div>
            <div class="stat-label">总关联数</div>
          </div>
          <div class="stat-item">
            <div class="stat-number">{{ careerCount }}</div>
            <div class="stat-label">涉及职业</div>
          </div>
          <div class="stat-item">
            <div class="stat-number">{{ skillCount }}</div>
            <div class="stat-label">涉及技能</div>
          </div>
          <div class="stat-item">
            <div class="stat-number">{{ highImportanceCount }}</div>
            <div class="stat-label">重要技能</div>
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
              placeholder="请输入职业名搜索" 
              size="large"
              clearable
              @keyup.enter="searchbycarrername"
            >
              <template #prefix>
                <el-icon><Briefcase /></el-icon>
              </template>
            </el-input>
          </el-col>
          <el-col :span="6">
            <el-input 
              v-model="skillname" 
              placeholder="请输入技能名搜索" 
              size="large"
              clearable
              @keyup.enter="searchbyskillname"
            >
              <template #prefix>
                <el-icon><DataLine /></el-icon>
              </template>
            </el-input>
          </el-col>
          <el-col :span="6">
            <el-select
              v-model="importanceLevel"
              placeholder="重要性等级"
              size="large"
              clearable
              style="width: 100%"
            >
              <el-option label="1星" :value="1" />
              <el-option label="2星" :value="2" />
              <el-option label="3星" :value="3" />
              <el-option label="4星" :value="4" />
              <el-option label="5星" :value="5" />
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
        <el-button type="primary" @click="addcareerskill" :icon="Plus" class="add-btn">
          新增关联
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
          :data="cslist"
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
          <!-- 关联ID -->
          <el-table-column prop="careerSkill.id" label="关联ID" width="80" align="center" fixed="left">
            <template #default="scope">
              <span class="id-text">#{{ scope.row.careerSkill?.id }}</span>
            </template>
          </el-table-column>
          
          <!-- 职业信息 -->
          <el-table-column label="职业信息" width="180" fixed="left">
            <template #default="scope">
              <div class="career-info-cell">
                <div class="career-name">
                  <el-icon style="color: #409EFF; margin-right: 6px; font-size: 14px;"><Briefcase /></el-icon>
                  {{ scope.row.career_name || '-' }}
                </div>
                <el-tag v-if="scope.row.industry" type="primary" effect="plain" size="small" class="industry-tag">
                  {{ scope.row.industry }}
                </el-tag>
              </div>
            </template>
          </el-table-column>
          
          <!-- 职业描述 -->
          <el-table-column prop="description" label="职业描述" width="160" show-overflow-tooltip>
            <template #default="scope">
              <div class="description-cell">
                <span v-if="scope.row.description" class="description-text">
                  {{ scope.row.description }}
                </span>
                <span v-else class="no-data">-</span>
              </div>
            </template>
          </el-table-column>
          
          <!-- 技能信息 -->
          <el-table-column label="技能信息" width="160">
            <template #default="scope">
              <div class="skill-info-cell">
                <div class="skill-name">
                  <el-icon style="color: #67C23A; margin-right: 6px; font-size: 14px;"><DataLine /></el-icon>
                  {{ scope.row.skill?.skill_name || '-' }}
                </div>
                <el-tag v-if="scope.row.skill?.category" type="success" effect="plain" size="small" class="category-tag">
                  {{ scope.row.skill.category }}
                </el-tag>
              </div>
            </template>
          </el-table-column>
          
          <!-- 技能描述 -->
          <el-table-column prop="skill.description" label="技能描述" width="160" show-overflow-tooltip>
            <template #default="scope">
              <div class="description-cell">
                <span v-if="scope.row.skill?.description" class="description-text">
                  {{ scope.row.skill.description }}
                </span>
                <span v-else class="no-data">-</span>
              </div>
            </template>
          </el-table-column>
          
          <!-- 重要性 -->
          <el-table-column label="重要性" width="120" align="center">
            <template #default="scope">
              <div v-if="scope.row.careerSkill?.importance" class="importance-cell">
                <el-rate
                  :model-value="Number(scope.row.careerSkill.importance)"
                  disabled
                  :max="5"
                  size="small"
                  class="importance-rate"
                />
                <span class="importance-text">({{ scope.row.careerSkill.importance }}/5)</span>
              </div>
              <span v-else class="no-data">-</span>
            </template>
          </el-table-column>
          
          <!-- 所需等级 -->
          <el-table-column prop="careerSkill.required_proficiency" label="所需等级" width="100" align="center">
            <template #default="scope">
              <el-tag
                v-if="scope.row.careerSkill?.required_proficiency"
                :type="getProficiencyType(scope.row.careerSkill.required_proficiency)"
                effect="light"
                class="level-tag"
              >
                <el-icon v-if="scope.row.careerSkill.required_proficiency === '专家'" style="margin-right: 2px; font-size: 10px;"><Trophy /></el-icon>
                <el-icon v-else-if="scope.row.careerSkill.required_proficiency === '高级'" style="margin-right: 2px; font-size: 10px;"><Medal /></el-icon>
                <el-icon v-else style="margin-right: 2px; font-size: 10px;"><Star /></el-icon>
                {{ scope.row.careerSkill.required_proficiency }}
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
                  @click="handleDelete(scope.row.careerSkill?.id)"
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
      :title="isadd ? '新增职业技能关联' : '编辑职业技能关联'"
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
        <el-form-item label="关联ID" v-if="!isadd">
          <el-input v-model="addform.id" disabled />
        </el-form-item>
        
        <el-form-item label="职业ID" prop="career_id">
          <el-input
            v-model="addform.career_id"
            placeholder="请输入职业ID"
            clearable
          >
            <template #prefix>
              <el-icon><Briefcase /></el-icon>
            </template>
          </el-input>
        </el-form-item>

        <el-form-item label="技能ID" prop="skill_id">
          <el-input
            v-model="addform.skill_id"
            placeholder="请输入技能ID"
            clearable
          >
            <template #prefix>
              <el-icon><DataLine /></el-icon>
            </template>
          </el-input>
        </el-form-item>

        <el-form-item label="重要性" prop="importance">
          <div class="importance-control">
            <el-rate
              v-model="importanceRate"
              :max="5"
              @change="handleImportanceChange"
              class="rate-control"
            />
            <span class="importance-value">{{ addform.importance || 0 }} 星</span>
          </div>
          <div class="form-tip">1-5星，表示该技能对职业的重要程度</div>
        </el-form-item>

        <el-form-item label="所需等级">
          <el-select
            v-model="addform.required_proficiency"
            placeholder="请选择所需技能等级"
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
            @click="updatecarreerskill"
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
  Search, Plus, Edit, Delete, Connection,
  Refresh, Briefcase, DataLine, Trophy, Medal, Star
} from '@element-plus/icons-vue';

const loading = ref(false);
const submitting = ref(false);
const importanceLevel = ref('');

onMounted(() => {
  getdata();
});

const cslist = ref([]);
const total = ref(0);
const pageSize = ref(10);
const currentPage = ref(1);
const name = ref('');
const skillname = ref('');

// 计算统计数据
const careerCount = computed(() => {
  const careers = new Set(cslist.value.map(item => item.id).filter(Boolean));
  return careers.size;
});

const skillCount = computed(() => {
  const skills = new Set(cslist.value.map(item => item.skill?.id).filter(Boolean));
  return skills.size;
});

const highImportanceCount = computed(() => {
  return cslist.value.filter(item => 
    item.careerSkill?.importance && Number(item.careerSkill.importance) >= 4
  ).length;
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

// 重要性星级计算
const importanceRate = computed({
  get: () => Number(addform.importance) || 0,
  set: (val) => {
    addform.importance = val.toString();
  }
});

function handleImportanceChange(val) {
  addform.importance = val.toString();
}

// 表单验证规则
const formRules = {
  career_id: [
    { required: true, message: '请输入职业ID', trigger: 'blur' },
    { pattern: /^\d+$/, message: '职业ID必须为数字', trigger: 'blur' }
  ],
  skill_id: [
    { required: true, message: '请输入技能ID', trigger: 'blur' },
    { pattern: /^\d+$/, message: '技能ID必须为数字', trigger: 'blur' }
  ],
  importance: [
    { required: true, message: '请设置重要性', trigger: 'change' },
    { validator: (rule, value, callback) => {
      const num = Number(value);
      if (isNaN(num) || num < 1 || num > 5) {
        callback(new Error('重要性必须为1-5之间的数字'));
      } else {
        callback();
      }
    }, trigger: 'change' }
  ]
};

// 统一搜索处理
function handleSearch() {
  if (!name.value.trim() && !skillname.value.trim() && !importanceLevel.value) {
    getdata();
    return;
  }
  
  loading.value = true;
  // 根据搜索条件调用不同的API
  if (name.value.trim()) {
    searchbycarrername();
  } else if (skillname.value.trim()) {
    searchbyskillname();
  } else {
    // 如果有其他筛选条件，可以在这里处理
    getdata();
  }
}

// 按职业名搜索
function searchbycarrername() {
  if (!name.value.trim()) {
    ElMessage.warning('请输入职业名');
    return;
  }

  loading.value = true;
  axios({
    method: 'get',
    url: 'http://127.0.0.1:8080/careerlistbyname',
    params: { name: name.value.trim() }
  }).then(res => {
    cslist.value = res.data.data || [];
    total.value = cslist.value.length;
    currentPage.value = 1;
    ElMessage.success(`搜索到 ${cslist.value.length} 条记录`);
  }).catch(err => {
    console.error('按职业名搜索失败:', err);
    ElMessage.error('搜索失败');
  }).finally(() => {
    loading.value = false;
  });
}

// 按技能名搜索
function searchbyskillname() {
  if (!skillname.value.trim()) {
    ElMessage.warning('请输入技能名');
    return;
  }

  loading.value = true;
  axios({
    method: 'get',
    url: 'http://127.0.0.1:8080/careerlistbyskill',
    params: { skill: skillname.value.trim() }
  }).then(res => {
    cslist.value = res.data.data || [];
    total.value = cslist.value.length;
    currentPage.value = 1;
    ElMessage.success(`搜索到 ${cslist.value.length} 条记录`);
  }).catch(err => {
    console.error('按技能名搜索失败:', err);
    ElMessage.error('搜索失败');
  }).finally(() => {
    loading.value = false;
  });
}

// 重置搜索
function resetSearch() {
  name.value = '';
  skillname.value = '';
  importanceLevel.value = '';
  currentPage.value = 1;
  getdata();
}

// 获取分页数据
function getdata() {
  loading.value = true;
  axios({
    method: 'get',
    url: 'http://127.0.0.1:8080/carrerskillbypage',
    params: { 
      pageNum: currentPage.value, 
      pageSize: pageSize.value 
    }
  }).then(res => {
    const data = res.data.data || {};
    cslist.value = data.list || [];
    total.value = data.total || 0;
  }).catch(err => {
    console.error('获取职业技能数据失败:', err);
    ElMessage.error('获取数据失败');
  }).finally(() => {
    loading.value = false;
  });
}

// 分页事件
function handleCurrentChange(page) {
  currentPage.value = page;
  getdata();
}

function handleSizeChange(size) {
  pageSize.value = size;
  currentPage.value = 1;
  getdata();
}

// 删除功能
function handleDelete(careerSkillId) {
  if (!careerSkillId) {
    return ElMessage.error('职业技能ID无效，无法删除');
  }

  const deleteId = Number(careerSkillId);
  if (isNaN(deleteId) || deleteId === 0) {
    return ElMessage.error('职业技能ID无效，无法删除');
  }

  ElMessageBox.confirm(
    '确定要删除这个职业技能关联吗？此操作将永久删除数据，且不可恢复。',
    '删除确认',
    {
      confirmButtonText: '确定删除',
      cancelButtonText: '取消',
      type: 'warning',
      confirmButtonClass: 'el-button--danger',
      center: true
    }
  ).then(() => {
    loading.value = true;
    axios({
      method: 'get',
      url: 'http://127.0.0.1:8080/deletescareerkill',
      params: { id: deleteId }
    }).then(res => {
      const responseBody = res.data;
      if (responseBody.code === 0 || responseBody.success || responseBody.msg === '删除成功') {
        ElMessage.success('删除成功');
        getdata();
      } else {
        ElMessage.error('删除失败：' + (responseBody.msg || ''));
      }
    }).catch(err => {
      console.error('删除失败:', err);
      ElMessage.error('删除失败');
    }).finally(() => {
      loading.value = false;
    });
  }).catch(() => {
    // 用户取消删除
  });
}

// 新增/编辑弹窗相关
const dialogVisible = ref(false);
const addform = reactive({
  id: '',
  career_id: '',
  skill_id: '',
  importance: '3',
  required_proficiency: '中级'
});
const isadd = ref(false);
const formRef = ref(null);

// 编辑赋值
function handleEdit(row) {
  isadd.value = false;
  dialogVisible.value = true;
  
  // 填充数据
  addform.id = row.careerSkill?.id || '';
  addform.career_id = row.id || '';
  addform.skill_id = row.skill?.id || '';
  addform.importance = row.careerSkill?.importance || '3';
  addform.required_proficiency = row.careerSkill?.required_proficiency || '中级';
  
  // 设置星级
  importanceRate.value = Number(addform.importance) || 3;
  
  // 清除验证
  if (formRef.value) {
    formRef.value.clearValidate();
  }
}

// 新增重置
function addcareerskill() {
  isadd.value = true;
  dialogVisible.value = true;
  resetForm();
  
  // 清除验证
  if (formRef.value) {
    formRef.value.clearValidate();
  }
}

// 重置表单
function resetForm() {
  addform.id = '';
  addform.career_id = '';
  addform.skill_id = '';
  addform.importance = '3';
  addform.required_proficiency = '中级';
  importanceRate.value = 3;
  
  if (formRef.value) {
    formRef.value.clearValidate();
  }
}

// 新增/编辑提交
function updatecarreerskill() {
  formRef.value?.validate((valid) => {
    if (!valid) {
      ElMessage.error('请填写完整信息');
      return;
    }

    submitting.value = true;
    
    const submitData = {
      ...addform,
      career_id: Number(addform.career_id),
      skill_id: Number(addform.skill_id),
      importance: Number(addform.importance),
      required_proficiency: addform.required_proficiency || '中级'
    };

    const url = isadd.value ? 'http://127.0.0.1:8080/addscareerkillPost' : 'http://127.0.0.1:8080/updatecareerskill';
    const method = 'post';

    axios({
      method: method,
      url: url,
      data: submitData,
      headers: {
        'Content-Type': 'application/json'
      }
    }).then(res => {
      const responseBody = res.data;
      if (responseBody.code === 0 || responseBody.success || 
          responseBody.msg?.includes('成功')) {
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
.career-skill-management {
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

/* 职业信息单元格样式 */
.career-info-cell {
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
  max-width: 120px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  align-self: flex-start;
}

/* 技能信息单元格样式 */
.skill-info-cell {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.skill-name {
  display: flex;
  align-items: center;
  font-weight: 500;
  color: #303133;
  font-size: 13px;
}

.category-tag {
  font-weight: 500;
  padding: 2px 8px;
  max-width: 120px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  align-self: flex-start;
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

/* 重要性单元格样式 */
.importance-cell {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
}

.importance-rate {
  height: 20px;
}

.importance-text {
  font-size: 12px;
  color: #909399;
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

.importance-control {
  display: flex;
  align-items: center;
  gap: 12px;
}

.rate-control {
  margin-top: 4px;
}

.importance-value {
  color: #666;
  font-size: 14px;
  min-width: 50px;
}

.form-tip {
  margin-top: 6px;
  font-size: 12px;
  color: #909399;
  line-height: 1.4;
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
  .career-skill-management {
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