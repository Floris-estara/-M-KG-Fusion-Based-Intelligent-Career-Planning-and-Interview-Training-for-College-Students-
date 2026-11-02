<template>
  <div class="career-management">
    <!-- 头部区域 -->
    <div class="header-container">
      <div class="header-content">
        <div class="title-section">
          <h1 class="page-title">
            <el-icon style="margin-right: 12px; vertical-align: middle;"><Briefcase /></el-icon>
            职业信息管理
          </h1>
          <p class="page-subtitle">管理系统中的职业信息和行业数据</p>
        </div>
        <div class="header-stats">
          <div class="stat-item">
            <div class="stat-number">{{ total }}</div>
            <div class="stat-label">总职业数</div>
          </div>
          <div class="stat-item">
            <div class="stat-number">{{ highDemandCareers }}</div>
            <div class="stat-label">高需求职业</div>
          </div>
          <div class="stat-item">
            <div class="stat-number">{{ emergingCareers }}</div>
            <div class="stat-label">新兴职业</div>
          </div>
          <div class="stat-item">
            <div class="stat-number">{{ stableCareers }}</div>
            <div class="stat-label">稳定职业</div>
          </div>
        </div>
      </div>
    </div>

    <!-- 搜索和操作区域 -->
    <el-card class="search-card" shadow="never">
      <div class="search-content">
        <el-row :gutter="20" align="middle">
          <el-col :span="6">
            <el-input 
              v-model="name" 
              placeholder="请输入职业名称搜索" 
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
              v-model="filterIndustry"
              placeholder="按行业筛选"
              size="large"
              clearable
              style="width: 100%"
            >
              <el-option label="信息技术" value="信息技术" />
              <el-option label="金融" value="金融" />
              <el-option label="教育" value="教育" />
              <el-option label="医疗" value="医疗" />
              <el-option label="制造业" value="制造业" />
              <el-option label="服务业" value="服务业" />
            </el-select>
          </el-col>
          <el-col :span="6">
            <el-select
              v-model="filterTrend"
              placeholder="按趋势筛选"
              size="large"
              clearable
              style="width: 100%"
            >
              <el-option label="高速增长" value="高速增长" />
              <el-option label="稳定发展" value="稳定发展" />
              <el-option label="新兴行业" value="新兴行业" />
              <el-option label="传统行业" value="传统行业" />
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
        <el-button type="primary" @click="addcareer" :icon="Plus" class="add-btn">
          新增职业
        </el-button>
        <el-button type="success" :icon="Refresh" @click="refreshData" plain>
          刷新
        </el-button>
      </div>
      <div class="action-right">
        <el-tag type="info" size="large" class="count-tag">
          共 {{ total }} 条记录
        </el-tag>
        <el-button type="info" :icon="Download" plain @click="exportData">
          导出
        </el-button>
      </div>
    </div>

    <!-- 数据表格 -->
    <el-card class="table-card" shadow="never">
      <div class="table-container">
        <el-table
          :data="filteredList"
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
          default-expand-all
        >
          <!-- ID列 -->
          <el-table-column prop="id" label="ID" width="80" align="center" fixed="left">
            <template #default="scope">
              <span class="id-text">#{{ scope.row.id }}</span>
            </template>
          </el-table-column>
          
          <!-- 职业名称 -->
          <el-table-column prop="career_name" label="职业名称" width="180" fixed="left">
            <template #default="scope">
              <div class="name-cell">
                <el-icon style="color: #409EFF; margin-right: 8px; font-size: 16px;"><Briefcase /></el-icon>
                <span class="name-text" :title="scope.row.career_name">
                  {{ scope.row.career_name }}
                </span>
              </div>
            </template>
          </el-table-column>
          
          <!-- 所属行业 -->
          <el-table-column label="所属行业" width="120" align="center">
            <template #default="scope">
              <el-tag v-if="scope.row.industry" type="primary" effect="plain" class="industry-tag">
                {{ scope.row.industry }}
              </el-tag>
              <span v-else class="no-data">-</span>
            </template>
          </el-table-column>
          
          <!-- 职业详情 -->
          <el-table-column label="职业描述" min-width="200">
            <template #default="scope">
              <div class="description-cell">
                <span v-if="scope.row.description" class="description-text" :title="scope.row.description">
                  {{ scope.row.description }}
                </span>
                <span v-else class="no-data">-</span>
              </div>
            </template>
          </el-table-column>
          
          <!-- 薪资范围 -->
          <el-table-column label="薪资范围" width="150" align="center">
            <template #default="scope">
              <div class="salary-cell">
                <div v-if="scope.row.salary_range" class="salary-content">
                  <el-icon style="color: #E6A23C; margin-right: 4px; font-size: 14px;"><Money /></el-icon>
                  <span class="salary-text">{{ scope.row.salary_range }}</span>
                </div>
                <span v-else class="no-data">-</span>
              </div>
            </template>
          </el-table-column>
          
          <!-- 行业趋势 -->
          <el-table-column label="行业趋势" width="120" align="center">
            <template #default="scope">
              <div v-if="scope.row.demand_trend" class="trend-cell">
                <el-tag
                  :type="getTrendType(scope.row.demand_trend)"
                  effect="light"
                  class="trend-tag"
                >
                  <el-icon v-if="scope.row.demand_trend === '高速增长'" style="margin-right: 4px;"><TrendCharts /></el-icon>
                  <el-icon v-else-if="scope.row.demand_trend === '新兴行业'" style="margin-right: 4px;"><Promotion /></el-icon>
                  <el-icon v-else style="margin-right: 4px;"><Flag /></el-icon>
                  {{ scope.row.demand_trend }}
                </el-tag>
              </div>
              <span v-else class="no-data">-</span>
            </template>
          </el-table-column>
          
          <!-- 操作列 -->
          <el-table-column label="操作" width="220" fixed="right" align="center">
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

    <!-- 职业详情弹窗 -->
    <el-dialog
      v-model="detailDialogVisible"
      title="职业详细信息"
      width="800px"
      :close-on-click-modal="false"
    >
      <div v-if="selectedCareer" class="career-detail-container">
        <div class="detail-header">
          <div class="header-left">
            <el-icon class="detail-icon"><Briefcase /></el-icon>
            <div class="header-info">
              <h3>{{ selectedCareer.career_name }}</h3>
              <p class="detail-subtitle">ID: #{{ selectedCareer.id }}</p>
            </div>
          </div>
          <div class="header-right">
            <el-tag :type="getTrendType(selectedCareer.demand_trend)" size="large" class="detail-trend">
              {{ selectedCareer.demand_trend || '未知趋势' }}
            </el-tag>
          </div>
        </div>

        <el-divider />

        <div class="detail-content">
          <el-descriptions title="基本信息" :column="2" border style="margin-bottom: 24px;">
            <el-descriptions-item label="所属行业">
              <span class="detail-value">{{ selectedCareer.industry || '-' }}</span>
            </el-descriptions-item>
            <el-descriptions-item label="薪资范围">
              <span class="detail-value">{{ selectedCareer.salary_range || '-' }}</span>
            </el-descriptions-item>
          </el-descriptions>

          <el-descriptions title="职业描述" :column="1" border>
            <el-descriptions-item>
              <div class="detail-description">
                {{ selectedCareer.description || '暂无详细描述' }}
              </div>
            </el-descriptions-item>
          </el-descriptions>
        </div>
      </div>
    </el-dialog>

    <!-- 新增/编辑弹窗 -->
    <el-dialog
      v-model="dialogVisible"
      :title="isadd ? '新增职业' : '编辑职业'"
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
        <el-form-item label="职业ID" v-if="!isadd">
          <el-input v-model="addform.id" disabled />
        </el-form-item>
        
        <el-form-item label="职业名称" prop="career_name">
          <el-input
            v-model="addform.career_name"
            placeholder="请输入职业名称"
            clearable
          />
        </el-form-item>

        <el-form-item label="所属行业" prop="industry">
          <el-input
            v-model="addform.industry"
            placeholder="请输入所属行业"
            clearable
          />
        </el-form-item>

        <el-form-item label="职业详情">
          <el-input
            v-model="addform.description"
            type="textarea"
            :rows="4"
            placeholder="请输入职业详情描述"
            maxlength="500"
            show-word-limit
          />
        </el-form-item>

        <el-form-item label="薪资范围">
          <el-input
            v-model="addform.salary_range"
            placeholder="请输入薪资范围，如：10k-20k"
            clearable
          >
            <template #prefix>
              <el-icon><Money /></el-icon>
            </template>
          </el-input>
        </el-form-item>

        <el-form-item label="行业趋势">
          <el-select
            v-model="addform.demand_trend"
            placeholder="请选择行业趋势"
            style="width: 100%"
          >
            <el-option label="高速增长" value="高速增长" />
            <el-option label="稳定发展" value="稳定发展" />
            <el-option label="新兴行业" value="新兴行业" />
            <el-option label="传统行业" value="传统行业" />
            <el-option label="转型升级" value="转型升级" />
          </el-select>
        </el-form-item>
      </el-form>

      <template #footer>
        <span class="dialog-footer">
          <el-button @click="dialogVisible = false" size="large">取消</el-button>
          <el-button
            type="primary"
            @click="updatecareer"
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
  Search, Plus, Edit, Delete, View, Briefcase,
  Money, Promotion, Flag, TrendCharts,
  Refresh, Download
} from '@element-plus/icons-vue';

const loading = ref(false);
const highDemandCareers = ref(0);
const emergingCareers = ref(0);
const stableCareers = ref(0);
const submitting = ref(false);
const filterIndustry = ref('');
const filterTrend = ref('');

onMounted(() => {
  getdata();
});

const planlist = ref([]);
const total = ref(0);
const pageSize = ref(10);
const currentPage = ref(1);
const name = ref('');

// 计算筛选后的列表
const filteredList = computed(() => {
  let result = planlist.value;
  
  if (filterIndustry.value) {
    result = result.filter(item => item.industry === filterIndustry.value);
  }
  
  if (filterTrend.value) {
    result = result.filter(item => item.demand_trend === filterTrend.value);
  }
  
  if (name.value.trim()) {
    result = result.filter(item => 
      item.career_name.includes(name.value.trim())
    );
  }
  
  return result;
});

function getdata() {
  loading.value = true;
  axios({
    method: 'get',
    url: 'http://127.0.0.1:8080/careerlistbypage1',
    params: {
      pageNum: currentPage.value,
      pageSize: pageSize.value
    }
  }).then(res => {
    const data = res.data.data || {};
    planlist.value = data.list || [];
    total.value = data.total || 0;
    
    updateStatistics();
  }).catch(err => {
    console.error('获取数据失败:', err);
    ElMessage.error('获取职业数据失败');
  }).finally(() => {
    loading.value = false;
  });
}

function updateStatistics() {
  highDemandCareers.value = planlist.value.filter(item => 
    item.demand_trend === '高速增长'
  ).length;
  
  emergingCareers.value = planlist.value.filter(item => 
    item.demand_trend === '新兴行业'
  ).length;
  
  stableCareers.value = planlist.value.filter(item => 
    item.demand_trend === '稳定发展'
  ).length;
}

function searchbyname() {
  loading.value = true;
  setTimeout(() => {
    updateStatistics();
    ElMessage.success(`搜索到 ${filteredList.value.length} 条记录`);
    loading.value = false;
  }, 300);
}

function getTrendType(trend) {
  if (!trend) return 'info';
  
  const typeMap = {
    '高速增长': 'success',
    '新兴行业': 'warning',
    '稳定发展': 'primary',
    '转型升级': 'info',
    '传统行业': ''
  };
  return typeMap[trend] || 'info';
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
  ElMessageBox.confirm(
    '确定要删除这个职业信息吗？此操作将永久删除职业数据，且不可恢复。',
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
      url: 'http://127.0.0.1:8080/deletecareerbyid1',
      params: { id: id }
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

const detailDialogVisible = ref(false);
const selectedCareer = ref(null);

function handleView(row) {
  selectedCareer.value = row;
  detailDialogVisible.value = true;
}

function refreshData() {
  getdata();
  ElMessage.success('数据已刷新');
}

function exportData() {
  ElMessage.info('导出功能开发中...');
}

const dialogVisible = ref(false);
const addform = reactive({
  id: '',
  career_name: '',
  industry: '',
  description: '',
  salary_range: '',
  demand_trend: '',
});
const isadd = ref(false);
const formRef = ref(null);

const formRules = {
  career_name: [
    { required: true, message: '请输入职业名称', trigger: 'blur' },
    { min: 2, max: 50, message: '职业名称长度应为2-50个字符', trigger: 'blur' }
  ],
  industry: [
    { required: true, message: '请输入所属行业', trigger: 'blur' },
    { min: 2, max: 50, message: '行业名称长度应为2-50个字符', trigger: 'blur' }
  ]
};

function handleEdit(row) {
  isadd.value = false;
  dialogVisible.value = true;
  
  Object.keys(addform).forEach(key => {
    addform[key] = row[key] || '';
  });
  
  if (formRef.value) {
    formRef.value.clearValidate();
  }
}

function addcareer() {
  isadd.value = true;
  dialogVisible.value = true;
  resetForm();
  
  if (formRef.value) {
    formRef.value.clearValidate();
  }
}

function resetForm() {
  if (isadd.value) {
    Object.keys(addform).forEach(key => {
      addform[key] = '';
    });
  }
  
  if (formRef.value) {
    formRef.value.clearValidate();
  }
}

function updatecareer() {
  formRef.value.validate((valid) => {
    if (!valid) {
      ElMessage.error('请填写完整信息');
      return;
    }
    
    submitting.value = true;
    
    const url = isadd.value ? 'http://127.0.0.1:8080/addcareer1' : 'http://127.0.0.1:8080/updatecareer';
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
.career-management {
  padding: 24px;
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

/* 名称单元格样式 */
.name-cell {
  display: flex;
  align-items: center;
  min-width: 0;
}

.name-text {
  font-weight: 600;
  color: #303133;
  font-size: 14px;
  line-height: 1.4;
}

/* 行业标签样式 */
.industry-tag {
  font-weight: 500;
  padding: 4px 12px;
  border-radius: 4px;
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

/* 薪资单元格样式 */
.salary-cell {
  display: flex;
  justify-content: center;
}

.salary-content {
  display: flex;
  align-items: center;
  padding: 4px 8px;
  background: #fef6e6;
  border-radius: 4px;
  border: 1px solid #fde2b3;
}

.salary-text {
  font-weight: 600;
  color: #e6a23c;
  font-size: 13px;
}

/* 趋势单元格样式 */
.trend-cell {
  display: flex;
  justify-content: center;
}

.trend-tag {
  font-weight: 500;
  padding: 6px 12px;
  border-radius: 4px;
  min-width: 80px;
  justify-content: center;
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

.detail-trend {
  padding: 6px 16px;
  font-size: 14px;
}

.detail-content {
  padding: 0 8px;
}

.detail-value {
  font-weight: 500;
  color: #303133;
}

.detail-description {
  line-height: 1.8;
  color: #606266;
  padding: 12px 0;
  font-size: 14px;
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