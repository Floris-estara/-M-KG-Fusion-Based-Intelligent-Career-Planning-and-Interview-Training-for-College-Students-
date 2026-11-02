<template>
  <div class="career-management">
    <!-- 头部区域 -->
    <div class="header-container">
      <div class="header-content">
        <div class="title-section">
          <h1 class="page-title">职业信息管理</h1>
          <p class="page-subtitle">管理系统中的职业信息和行业数据</p>
        </div>
      </div>
    </div>

    <!-- 操作区域 -->
    <el-card class="operation-card" shadow="never">
      <div class="operation-content">
        <div class="search-section">
          <el-input
            v-model="name"
            placeholder="请输入职业名称搜索"
            size="large"
            clearable
            style="width: 300px;"
            @keyup.enter="searchbyname"
            @clear="handleSearchClear"
          >
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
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
            @click="getdata"
            :icon="Refresh"
          >
            刷新
          </el-button>
        </div>
        <div class="action-section">
          <el-button 
            type="primary" 
            @click="addcareer"
            :icon="Plus"
            size="large"
          >
            新增职业
          </el-button>
        </div>
      </div>
    </el-card>

    <!-- 数据表格 -->
    <el-card class="table-card" shadow="never">
      <template #header>
        <div class="table-header">
          <span class="table-title">职业列表</span>
          <div class="table-actions">
            <el-tag type="info" size="large">共 {{ total }} 条记录</el-tag>
          </div>
        </div>
      </template>

      <el-table 
        :data="planlist" 
        style="width: 100%"
        v-loading="loading"
        stripe
        :header-cell-style="{ 
          background: '#f8f9fa', 
          color: '#333', 
          fontWeight: '600',
          fontSize: '14px'
        }"
        :cell-style="{ padding: '12px 8px' }"
      >
        <el-table-column prop="id" label="ID" width="80" align="center" />
        <el-table-column prop="career_name" label="职业名称" width="120" show-overflow-tooltip />
        <el-table-column prop="industry" label="所属行业" width="140" show-overflow-tooltip>
          <template #default="scope">
            <el-tag v-if="scope.row.industry" type="primary" effect="light">
              {{ scope.row.industry }}
            </el-tag>
            <span v-else class="no-data">-</span>
          </template>
        </el-table-column>
        <el-table-column prop="description" label="职业详情" min-width="200" show-overflow-tooltip>
          <template #default="scope">
            <span v-if="scope.row.description" class="description-text">{{ scope.row.description }}</span>
            <span v-else class="no-data">-</span>
          </template>
        </el-table-column>
        <el-table-column prop="salary_range" label="薪资范围" width="130" align="center">
          <template #default="scope">
            <span v-if="scope.row.salary_range" class="salary-text">{{ scope.row.salary_range }}</span>
            <span v-else class="no-data">-</span>
          </template>
        </el-table-column>
        <el-table-column prop="demand_trend" label="行业趋势" width="120" align="center">
          <template #default="scope">
            <el-tag
              v-if="scope.row.demand_trend"
              :type="getTrendType(scope.row.demand_trend)"
              effect="light"
            >
              {{ scope.row.demand_trend }}
            </el-tag>
            <span v-else class="no-data">-</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right" align="center">
          <template #default="scope">
            <div class="operation-btns">
              <el-button 
                size="small" 
                type="primary" 
                @click="handleEdit(scope.row)"
                :icon="Edit"
                link
              >
                编辑
              </el-button>
              <el-button 
                size="small" 
                type="danger" 
                @click="handleDelete(scope.row.id)"
                :icon="Delete"
                link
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

    <!-- 编辑弹窗 -->
    <el-dialog 
      v-model="dialogVisible" 
      :title="isadd ? '新增职业' : '编辑职业'" 
      width="600px" 
      :close-on-click-modal="false"
      class="custom-dialog"
    >
      <el-form :model="addform" label-width="100px" style="max-width: 500px">
        <el-form-item label="职业ID" v-if="!isadd">
          <el-input v-model="addform.id" disabled />
        </el-form-item>
        <el-form-item label="职业名称" required>
          <el-input v-model="addform.career_name" placeholder="请输入职业名称" />
        </el-form-item>
        <el-form-item label="所属行业" required>
          <el-input v-model="addform.industry" placeholder="请输入所属行业" />
        </el-form-item>
        <el-form-item label="职业详情">
          <el-input
            v-model="addform.description"
            type="textarea"
            :rows="3"
            placeholder="请输入职业详情描述"
            maxlength="200"
            show-word-limit
          />
        </el-form-item>
        <el-form-item label="薪资范围">
          <el-input v-model="addform.salary_range" placeholder="请输入薪资范围，如：10k-20k" />
        </el-form-item>
        <el-form-item label="行业趋势">
          <el-select v-model="addform.demand_trend" placeholder="请选择行业趋势" style="width: 100%">
            <el-option label="高速增长" value="高速增长" />
            <el-option label="稳定发展" value="稳定发展" />
            <el-option label="新兴行业" value="新兴行业" />
            <el-option label="传统行业" value="传统行业" />
            <el-option label="转型升级" value="转型升级" />
          </el-select>
        </el-form-item>
      </el-form>

      <template #footer>
        <div class="dialog-footer">
          <el-button @click="dialogVisible = false">取消</el-button>
          <el-button type="primary" @click="updatecareer">确认</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import axios from 'axios';
import { ref, onMounted, reactive } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import {
  Search, Plus, Edit, Delete, Refresh
} from '@element-plus/icons-vue';

const loading = ref(false);
onMounted(() => {
  getdata()
})
const planlist = ref([])
const total = ref(0)
const pageSize = ref(10)
const currentPage = ref(1)

const name = ref('')

function searchbyname() {
  console.log('[搜索] 搜索关键词:', name.value);
  loading.value = true;
  axios({
    method: 'get',
    url: 'http://127.0.0.1:8080/careerlistname',
    params: {
      name: name.value
    }
  }).then(res => {
    console.log('[搜索] 后端响应:', res.data);
    console.log('[搜索] 数据类型:', typeof res.data.data);
    console.log('[搜索] 数据内容:', res.data.data);

    planlist.value = res.data.data || []
    total.value = planlist.value.length  // 更新总数

    console.log('[搜索] 更新后的列表长度:', planlist.value.length);
    console.log('[搜索] 更新后的总数:', total.value);

    ElMessage.success(`搜索到 ${planlist.value.length} 条记录`)
  }).catch(err => {
    console.error('[搜索] 获取数据失败:', err)
    console.error('[搜索] 错误详情:', err.response?.data);
    ElMessage.error('搜索失败: ' + (err.response?.data?.msg || err.message))
  }).finally(() => {
    loading.value = false;
  })
}

// 清空搜索时恢复列表
function handleSearchClear() {
  name.value = ''
  getdata()
}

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
    planlist.value = res.data.data.list || []
    total.value = res.data.data.total || 0
  }).catch(err => {
    console.error('获取数据失败:', err)
    ElMessage.error('获取职业数据失败')
  }).finally(() => {
    loading.value = false;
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

function handleDelete(id) {
  ElMessageBox.confirm('确定要删除这个职业信息吗？', '警告', {
    type: 'warning',
  }).then(() => {
    axios({
      method: 'get',
      url: 'http://127.0.0.1:8080/deletecareerbyid1',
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

const dialogVisible = ref(false)
const addform = reactive({
  id: '',
  career_name: '',
  industry: '',
  description: '',
  salary_range: '',
  demand_trend: '',
});
const isadd = ref(false)

function handleEdit(row) {
  isadd.value = false;
  dialogVisible.value = true;
  addform.id = row.id;
  addform.career_name = row.career_name;
  addform.industry = row.industry;
  addform.description = row.description;
  addform.salary_range = row.salary_range;
  addform.demand_trend = row.demand_trend;
}

function addcareer() {
  isadd.value = true
  dialogVisible.value = true
  addform.id = null
  addform.career_name = ''
  addform.industry = ''
  addform.description = ''
  addform.salary_range = ''
  addform.demand_trend = ''
}

function updatecareer() {
  if (!addform.career_name || !addform.industry) {
    ElMessage.error('职业名称和所属行业为必填项');
    return;
  }

  if(isadd.value){
    axios({
      method: 'post',
      url: 'http://127.0.0.1:8080/addcareer1',
      data: addform,
      headers: {
        'Content-Type': 'application/json'
      }
    }).then(res => {
      ElMessage.success('新增成功')
      getdata()
      dialogVisible.value=false
    }).catch(err => {
      console.error('新增失败:', err)
      ElMessage.error('新增失败')
    })
  } else {
    axios({
      method: 'post',
      url: 'http://127.0.0.1:8080/updatecareer',
      data: addform,
      headers: {
        'Content-Type': 'application/json'
      }
    }).then(res => {
      ElMessage.success('修改成功')
      getdata()
      dialogVisible.value=false
    }).catch(err => {
      console.error('修改失败:', err)
      ElMessage.error('修改失败')
    })
  }
}

function handleClose() {
  dialogVisible.value = false
}

// 美化相关函数
function getTrendType(trend) {
  const typeMap = {
    '高速增长': 'success',
    '新兴行业': 'warning',
    '稳定发展': 'info',
    '转型升级': 'primary',
    '传统行业': ''
  };
  return typeMap[trend] || 'info';
}
</script>

<style scoped>
.career-management {
  padding: 20px;
  background: #f5f7fa;
  min-height: 100vh;
}

/* 头部区域样式 */
.header-container {
  background: linear-gradient(135deg, #409EFF 0%, #337ecc 100%);
  border-radius: 12px;
  padding: 24px;
  margin-bottom: 20px;
  color: white;
}

.header-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.title-section .page-title {
  font-size: 28px;
  font-weight: 700;
  margin: 0 0 8px 0;
  color: white;
}

.title-section .page-subtitle {
  font-size: 14px;
  opacity: 0.9;
  margin: 0;
  color: rgba(255, 255, 255, 0.9);
}

/* 操作区域样式 */
.operation-card {
  margin-bottom: 20px;
  border-radius: 8px;
  border: 1px solid #e4e7ed;
}

.operation-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20px;
}

.search-section {
  display: flex;
  gap: 12px;
  align-items: center;
}

.action-section {
  display: flex;
  gap: 12px;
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

/* 分页样式 */
.pagination-container {
  margin-top: 20px;
  display: flex;
  justify-content: center;
}

/* 描述文本样式 */
.description-text {
  font-size: 13px;
  color: #606266;
  line-height: 1.4;
}

/* 薪资文本样式 */
.salary-text {
  font-weight: 600;
  color: #e6a23c;
}

/* 无数据样式 */
.no-data {
  color: #909399;
  font-style: italic;
}

/* 弹窗样式 */
.custom-dialog {
  border-radius: 12px;
}

.custom-dialog :deep(.el-dialog__header) {
  padding: 20px 20px 10px;
  border-bottom: 1px solid #e4e7ed;
}

.custom-dialog :deep(.el-dialog__body) {
  padding: 20px;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .header-content {
    flex-direction: column;
    gap: 16px;
    text-align: center;
  }
  
  .operation-content {
    flex-direction: column;
    gap: 16px;
    align-items: stretch;
  }
  
  .search-section {
    justify-content: center;
  }
  
  .table-header {
    flex-direction: column;
    gap: 12px;
    align-items: stretch;
  }
}
</style>