<template>
  <div class="interview-management">
    <!-- 头部区域 -->
    <div class="header-container">
      <div class="header-content">
        <div class="title-section">
          <h1 class="page-title">
            <el-icon style="margin-right: 12px; vertical-align: middle;"><VideoCamera /></el-icon>
            面试管理
          </h1>
          <p class="page-subtitle">管理系统所有用户的模拟面试记录</p>
        </div>
        <div class="header-stats">
          <div class="stat-item">
            <div class="stat-number">{{ interviewStats.total || 0 }}</div>
            <div class="stat-label">总面试数</div>
          </div>
          <div class="stat-item">
            <div class="stat-number">{{ interviewStats.pending || 0 }}</div>
            <div class="stat-label">未开始</div>
          </div>
          <div class="stat-item">
            <div class="stat-number">{{ interviewStats.ongoing || 0 }}</div>
            <div class="stat-label">进行中</div>
          </div>
          <div class="stat-item">
            <div class="stat-number">{{ interviewStats.completed || 0 }}</div>
            <div class="stat-label">已完成</div>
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
              v-model="filterForm.interviewer" 
              placeholder="输入面试官姓名" 
              size="large"
              clearable
              @keyup.enter="loadInterviewList"
              style="width: 200px; margin-right: 16px;"
            >
              <template #prefix>
                <el-icon><User /></el-icon>
              </template>
            </el-input>
            <el-select 
              v-model="filterForm.status" 
              placeholder="面试状态" 
              clearable 
              size="large"
              style="width: 150px; margin-right: 16px;"
            >
              <el-option label="未开始" value="未开始"></el-option>
              <el-option label="进行中" value="进行中"></el-option>
              <el-option label="已完成" value="已完成"></el-option>
            </el-select>
            <el-button 
              type="primary" 
              size="large" 
              @click="loadInterviewList"
              :icon="Search"
            >
              搜索
            </el-button>
            <el-button 
              size="large" 
              @click="resetFilter"
              :icon="Refresh"
            >
              重置
            </el-button>
          </div>
        </div>
      </div>
    </el-card>

    <!-- 数据表格 -->
    <el-card class="table-card" shadow="never">
      <template #header>
        <div class="table-header">
          <span class="table-title">面试记录列表</span>
          <div class="table-actions">
            <el-button 
              type="primary" 
              @click="createInterview" 
              :icon="Plus"
              class="add-btn"
            >
              创建面试
            </el-button>
            <el-button 
              type="danger" 
              @click="batchDelete" 
              :icon="Delete"
              :disabled="selectedRows.length === 0"
              class="batch-delete-btn"
            >
              批量删除
            </el-button>
            <el-tag type="info" size="large" class="count-tag">
              共 {{ total }} 场面试
            </el-tag>
          </div>
        </div>
      </template>

      <el-table 
        :data="interviewList" 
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
        <el-table-column label="面试ID" width="90" align="center">
          <template #default="scope">
            <el-tag type="primary" effect="light" size="small">
              {{ scope.row.id || '-' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="用户ID" width="90" align="center">
          <template #default="scope">
            <el-tag v-if="scope.row.userId" type="info" effect="light" size="small">
              {{ scope.row.userId }}
            </el-tag>
            <span v-else class="no-data">-</span>
          </template>
        </el-table-column>
        <el-table-column label="面试类型" width="120" align="center">
          <template #default="scope">
            <el-tag
              v-if="scope.row.interviewType"
              :type="scope.row.interviewType === '技术' ? 'primary' : 'success'"
              effect="light"
              size="small"
            >
              {{ scope.row.interviewType }}
            </el-tag>
            <span v-else class="no-data">-</span>
          </template>
        </el-table-column>
        <el-table-column label="面试时间" width="180" align="center">
          <template #default="scope">
            <div v-if="scope.row.interviewDate" class="time-cell">
              <el-icon style="margin-right: 4px; color: #409EFF; font-size: 12px;"><Calendar /></el-icon>
              <span>{{ formatDisplayDate(scope.row.interviewDate) }}</span>
            </div>
            <span v-else class="no-data">-</span>
          </template>
        </el-table-column>
        <el-table-column prop="interviewer" label="面试官" width="120" align="center">
          <template #default="scope">
            <el-tag v-if="scope.row.interviewer" type="primary" effect="light" size="small">
              <el-icon style="margin-right: 2px; font-size: 12px;"><User /></el-icon>
              {{ scope.row.interviewer }}
            </el-tag>
            <el-tag v-else type="info" effect="light" size="small">
              AI面试官
            </el-tag>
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
              <el-icon v-if="scope.row.status === '未开始'" style="margin-right: 2px; font-size: 12px;"><Clock /></el-icon>
              <el-icon v-if="scope.row.status === '进行中'" style="margin-right: 2px; font-size: 12px;"><Loading /></el-icon>
              <el-icon v-if="scope.row.status === '已完成'" style="margin-right: 2px; font-size: 12px;"><CircleCheck /></el-icon>
              {{ scope.row.status || '未开始' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" width="180" align="center">
          <template #default="scope">
            <div v-if="scope.row.createTime" class="time-cell">
              <el-icon style="margin-right: 4px; color: #67c23a; font-size: 12px;"><Calendar /></el-icon>
              <span>{{ formatDisplayDate(scope.row.createTime) }}</span>
            </div>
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
                @click="viewInterviewDetail(scope.row)"
                :icon="View"
                class="action-btn"
              >
                详情
              </el-button>
              <el-button
                size="small"
                type="primary"
                plain
                @click="viewReport(scope.row)"
                :disabled="!hasReport(scope.row)"
                :icon="Document"
                class="action-btn"
              >
                报告
              </el-button>
              <el-button
                size="small"
                type="danger"
                plain
                @click="deleteInterview(scope.row.id)"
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
          v-model:current-page="pagination.pageNum"
          v-model:page-size="pagination.pageSize"
          :page-sizes="[10, 20, 50, 100]"
          :total="total"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
          background
        />
      </div>
    </el-card>

    <!-- 面试详情弹窗 -->
    <el-dialog 
      v-model="interviewDialogVisible" 
      title="面试详情"
      width="80%"
      :close-on-click-modal="false"
    >
      <div v-if="currentInterviewDetail" class="interview-detail-container">
        <!-- 基本信息 -->
        <div class="detail-header">
          <div class="header-content">
            <h3>面试详情信息</h3>
            <div style="display: flex; gap: 8px;">
              <el-tag :type="getStatusType(currentInterviewDetail.status)" size="large">
                {{ currentInterviewDetail.status || '未开始' }}
              </el-tag>
              <el-tag v-if="currentInterviewDetail.interviewType" type="primary" size="large">
                {{ currentInterviewDetail.interviewType }} 面试
              </el-tag>
            </div>
          </div>
        </div>

        <!-- 基本信息详情 -->
        <el-descriptions title="基本信息" :column="2" border style="margin-top: 20px;">
          <el-descriptions-item label="面试ID">
            <el-tag type="primary">{{ currentInterviewDetail.id }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="用户ID">
            <el-tag v-if="currentInterviewDetail.userId" type="info">
              {{ currentInterviewDetail.userId }}
            </el-tag>
            <span v-else class="no-data">-</span>
          </el-descriptions-item>
          <el-descriptions-item label="面试官">
            {{ currentInterviewDetail.interviewer || 'AI面试官' }}
          </el-descriptions-item>
          <el-descriptions-item label="面试时间">
            <span v-if="currentInterviewDetail.interviewDate">{{ formatDate(currentInterviewDetail.interviewDate) }}</span>
            <span v-else class="no-data">-</span>
          </el-descriptions-item>
          <el-descriptions-item label="创建时间">
            <span v-if="currentInterviewDetail.createTime">{{ formatDate(currentInterviewDetail.createTime) }}</span>
            <span v-else class="no-data">-</span>
          </el-descriptions-item>
        </el-descriptions>

        <!-- 问题列表 -->
        <div v-if="currentInterviewQuestions && currentInterviewQuestions.length > 0" style="margin-top: 30px;">
          <el-descriptions title="面试问题" :column="1" border>
            <el-descriptions-item>
              <div class="questions-container">
                <el-table :data="currentInterviewQuestions" style="width: 100%" border>
                  <el-table-column label="序号" width="80" align="center">
                    <template #default="scope">
                      {{ scope.$index + 1 }}
                    </template>
                  </el-table-column>
                  <el-table-column label="问题" prop="question" min-width="300" />
                  <el-table-column label="回答" prop="answer" min-width="300">
                    <template #default="scope">
                      <span v-if="scope.row.answer">{{ scope.row.answer }}</span>
                      <el-tag v-else type="info" size="small" effect="light">未回答</el-tag>
                    </template>
                  </el-table-column>
                  <el-table-column label="得分" prop="score" width="120" align="center">
                    <template #default="scope">
                      <div v-if="scope.row.score" class="score-display">
                        <div class="score-circle" :class="getScoreClass(scope.row.score)">
                          {{ scope.row.score }}
                        </div>
                      </div>
                      <el-tag v-else type="info" effect="light" size="small">未评分</el-tag>
                    </template>
                  </el-table-column>
                </el-table>
              </div>
            </el-descriptions-item>
          </el-descriptions>
        </div>
        <div v-else style="margin-top: 30px; text-align: center;">
          <el-empty description="暂无问题数据" :image-size="80" />
        </div>
      </div>
    </el-dialog>

    <!-- 报告弹窗 -->
    <el-dialog 
      v-model="reportDialogVisible" 
      title="面试评估报告" 
      width="85%"
      :close-on-click-modal="false"
    >
      <div v-if="currentReport" class="report-detail-container">
        <!-- 报告头部 -->
        <div class="report-header">
          <div class="header-info">
            <div class="info-row">
              <div class="info-item">
                <span class="info-label">面试ID：</span>
                <span class="info-value">{{ currentInterviewDetail.id }}</span>
              </div>
              <div class="info-item">
                <span class="info-label">用户ID：</span>
                <span class="info-value">{{ currentInterviewDetail.userId || '未知' }}</span>
              </div>
              <div class="info-item">
                <span class="info-label">面试类型：</span>
                <el-tag type="primary" size="small">{{ currentInterviewDetail.interviewType || '未设置' }}</el-tag>
              </div>
            </div>
            <div class="total-score-section">
              <div class="score-circle-large" :class="getScoreClass(currentReport.totalScore)">
                {{ currentReport.totalScore }}
              </div>
              <div class="score-label">综合总分</div>
            </div>
          </div>
        </div>

        <!-- 面试总结 -->
        <el-descriptions v-if="currentReport.conclusion" title="面试总结" :column="1" border style="margin-top: 20px;">
          <el-descriptions-item>
            <div class="report-content">
              {{ currentReport.conclusion }}
            </div>
          </el-descriptions-item>
        </el-descriptions>

        <!-- 提升建议 -->
        <el-descriptions v-if="currentReport.suggestion" title="提升建议" :column="1" border style="margin-top: 20px;">
          <el-descriptions-item>
            <div class="report-content">
              {{ currentReport.suggestion }}
            </div>
          </el-descriptions-item>
        </el-descriptions>

        <!-- AI深度分析 -->
        <el-descriptions v-if="currentReport.aiDetailedAnalysis" title="AI深度分析" :column="1" border style="margin-top: 20px;">
          <el-descriptions-item>
            <div class="report-content">
              {{ currentReport.aiDetailedAnalysis }}
            </div>
          </el-descriptions-item>
        </el-descriptions>

        <!-- 答题详情 -->
        <div v-if="currentInterviewQuestions.length > 0" style="margin-top: 30px;">
          <el-descriptions title="答题详情" :column="1" border>
            <el-descriptions-item>
              <div class="questions-container">
                <el-table :data="currentInterviewQuestions" style="width: 100%" border>
                  <el-table-column label="问题" prop="question" min-width="350" />
                  <el-table-column label="回答" prop="answer" min-width="350" />
                  <el-table-column label="得分" prop="score" width="120" align="center">
                    <template #default="scope">
                      <div v-if="scope.row.score" class="score-display-small">
                        <div class="score-circle-small" :class="getScoreClass(scope.row.score)">
                          {{ scope.row.score }}
                        </div>
                      </div>
                      <el-tag v-else type="info" effect="light" size="small">未评分</el-tag>
                    </template>
                  </el-table-column>
                </el-table>
              </div>
            </el-descriptions-item>
          </el-descriptions>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import axios from 'axios';
import { ref, reactive, onMounted } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import {
  Search, Delete, Document, View, Plus, Clock, Loading, 
  CircleCheck, Refresh, VideoCamera, User, Calendar
} from '@element-plus/icons-vue';

// 核心数据
const interviewList = ref([]);
const total = ref(0);
const loading = ref(false);
const selectedRows = ref([]);
const interviewDialogVisible = ref(false);
const reportDialogVisible = ref(false);
const currentInterviewDetail = ref(null);
const currentInterviewQuestions = ref([]);
const currentReport = ref(null);

// 统计数据
const interviewStats = ref({
  total: 0,
  pending: 0,
  ongoing: 0,
  completed: 0
});

// 筛选表单
const filterForm = reactive({
  interviewer: '',
  status: ''
});

// 分页
const pagination = reactive({
  pageNum: 1,
  pageSize: 10
});

onMounted(() => {
  loadInterviewList();
  loadInterviewStats();
});

// 工具函数
const formatDate = (dateStr) => {
  if (!dateStr) return '';
  try {
    const date = new Date(dateStr);
    return date.toLocaleString('zh-CN', {
      year: 'numeric',
      month: '2-digit',
      day: '2-digit',
      hour: '2-digit',
      minute: '2-digit'
    });
  } catch (e) {
    return dateStr;
  }
};

const formatDisplayDate = (dateStr) => {
  if (!dateStr) return '';
  const date = new Date(dateStr);
  return date.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    hour12: false
  }).replace(/\//g, '-');
};

const getStatusType = (status) => {
  const typeMap = {
    '未开始': 'info',
    '进行中': 'warning', 
    '已完成': 'success'
  };
  return typeMap[status] || 'info';
};

const getScoreClass = (score) => {
  if (score >= 8) return 'score-high';
  if (score >= 6) return 'score-medium';
  return 'score-low';
};

const hasReport = (interview) => {
  return interview.status === '已完成';
};

// 获取统计数据
const loadInterviewStats = () => {
  axios({
    method: 'get',
    url: 'http://127.0.0.1:8080/interview/getInterviewStats'
  }).then(res => {
    if (res.data.code === 0 && res.data.data) {
      interviewStats.value = {
        total: res.data.data.total || 0,
        pending: res.data.data['未开始'] || 0,
        ongoing: res.data.data['进行中'] || 0,
        completed: res.data.data['已完成'] || 0
      };
    }
  }).catch(err => {
    console.error('获取统计数据失败:', err);
  });
};

// 数据加载
const loadInterviewList = () => {
  loading.value = true;

  const params = {
    pageNum: pagination.pageNum,
    pageSize: pagination.pageSize
  };

  if (filterForm.interviewer) {
    params.interviewer = filterForm.interviewer;
  }
  if (filterForm.status) {
    params.status = filterForm.status;
  }

  axios({
    method: 'get',
    url: 'http://127.0.0.1:8080/interview/listByPage',
    params: params
  }).then(res => {
    if (res.data.code === 0) {
      interviewList.value = res.data.data.list || [];
      total.value = res.data.data.total || 0;
    } else {
      ElMessage.error('加载失败：' + res.data.msg);
    }
  }).catch(err => {
    console.error('加载失败:', err);
    ElMessage.error('网络异常');
  }).finally(() => {
    loading.value = false;
    loadInterviewStats();
  });
};

// 重置筛选
const resetFilter = () => {
  filterForm.interviewer = '';
  filterForm.status = '';
  pagination.pageNum = 1;
  loadInterviewList();
};

// 创建面试
const createInterview = () => {
  ElMessage.info('创建面试功能正在开发中，敬请期待！');
};

// 选择行
const handleSelectionChange = (selection) => {
  selectedRows.value = selection;
};

// 批量删除
const batchDelete = async () => {
  try {
    await ElMessageBox.confirm(
      `确定要删除选中的 ${selectedRows.value.length} 条面试记录吗？`,
      '删除确认',
      {
        confirmButtonText: '确定删除',
        cancelButtonText: '取消',
        type: 'warning',
        confirmButtonClass: 'el-button--danger',
        center: true
      }
    );
    
    const interviewIds = selectedRows.value.map(row => row.id);
    
    axios({
      method: 'post',
      url: 'http://127.0.0.1:8080/interview/batchDelete',
      data: interviewIds
    }).then(res => {
      if (res.data.code === 0 || res.data.msg === '批量删除成功') {
        ElMessage.success('批量删除成功');
        loadInterviewList();
        selectedRows.value = [];
      } else {
        ElMessage.error('批量删除失败：' + res.data.msg);
      }
    }).catch(err => {
      console.error('批量删除失败:', err);
      ElMessage.error('批量删除失败');
    });
    
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败');
    }
  }
};

// 删除单条
const deleteInterview = async (interviewId) => {
  try {
    await ElMessageBox.confirm('确定要删除这条面试记录吗？', '删除确认', {
      confirmButtonText: '确定删除',
      cancelButtonText: '取消',
      type: 'warning',
      confirmButtonClass: 'el-button--danger',
      center: true
    });
    
    axios({
      method: 'get',
      url: 'http://127.0.0.1:8080/interview/delete',
      params: { interviewId: interviewId }
    }).then(res => {
      if (res.data.code === 0 || res.data.msg === '删除成功') {
        ElMessage.success('删除成功');
        loadInterviewList();
      } else {
        ElMessage.error('删除失败：' + res.data.msg);
      }
    }).catch(err => {
      console.error('删除失败:', err);
      ElMessage.error('删除失败');
    });
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败');
    }
  }
};

// 查看面试详情
const viewInterviewDetail = async (interview) => {
  try {
    const interviewId = interview.id;
    axios({
      method: 'get',
      url: 'http://127.0.0.1:8080/interview/getInterviewById',
      params: { interviewId: interviewId }
    }).then(res => {
      if (res.data.code === 0) {
        const interviewData = res.data.data;
        // getInterviewById 返回 InterviewVO，包含 interview, questions, report
        currentInterviewDetail.value = interviewData.interview;
        currentInterviewQuestions.value = interviewData.questions || [];
        interviewDialogVisible.value = true;
      } else {
        ElMessage.error('获取详情失败：' + res.data.msg);
      }
    }).catch(err => {
      console.error('获取详情失败:', err);
      ElMessage.error('获取详情失败');
    });
  } catch (error) {
    console.error('获取详情失败:', error);
    ElMessage.error('获取详情失败');
  }
};

// 查看报告（包含AI评估）
const viewReport = async (interview) => {
  try {
    const interviewId = interview.id;

    // 先获取基础报告
    const reportResponse = await axios({
      method: 'get',
      url: 'http://127.0.0.1:8080/interview/selectReportByInterviewId',
      params: { interviewId: interviewId }
    })

    if (reportResponse.data.code === 0) {
      currentReport.value = reportResponse.data.data;

      // 尝试获取AI评估报告
      try {
        const aiReportResponse = await axios({
          method: 'get',
          url: 'http://127.0.0.1:8080/interview/getAIReport',
          params: { interviewId: interviewId }
        })

        if (aiReportResponse.data.code === 0) {
          currentReport.value.aiEvaluation = aiReportResponse.data.data;
          currentReport.value.hasAI = true;
        } else {
          currentReport.value.hasAI = false;
        }
      } catch (aiError) {
        console.log('AI报告获取失败，使用基础报告:', aiError)
        currentReport.value.hasAI = false;
      }

      // 获取面试详情
      const detailResponse = await axios({
        method: 'get',
        url: 'http://127.0.0.1:8080/interview/selectQuestionsByInterviewId',
        params: { interviewId: interviewId }
      });

      if (detailResponse.data.code === 0) {
        currentInterviewQuestions.value = detailResponse.data.data || [];
      }

      if (currentReport.value) {
        reportDialogVisible.value = true;
      } else {
        ElMessage.warning('该面试暂无报告');
      }
    } else {
      ElMessage.error('获取报告失败：' + reportResponse.data.msg);
    }
  } catch (error) {
    console.error('获取报告失败:', error);
    ElMessage.error('获取报告失败');
  }
};

// 分页处理
const handleSizeChange = (size) => {
  pagination.pageSize = size;
  pagination.pageNum = 1;
  loadInterviewList();
};

const handleCurrentChange = (page) => {
  pagination.pageNum = page;
  loadInterviewList();
};
</script>

<style scoped>
.interview-management {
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
}

.search-filters {
  display: flex;
  align-items: center;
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

.batch-delete-btn {
  border-radius: 8px;
  padding: 10px 20px;
  font-weight: 600;
  transition: all 0.3s ease;
}

.batch-delete-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(245, 108, 108, 0.4);
}

.count-tag {
  border-radius: 20px;
  padding: 6px 16px;
  font-weight: 600;
  background: linear-gradient(135deg, #f0f9ff 0%, #e0f2fe 100%);
  border: 1px solid #bae6fd;
  color: #0369a1;
}

/* 表格样式 */
.time-cell {
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  color: #606266;
}

.status-tag {
  display: inline-flex;
  align-items: center;
  font-weight: 500;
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

/* 详情弹窗样式 */
.interview-detail-container {
  padding: 10px 0;
}

.detail-header {
  padding: 20px;
  background: linear-gradient(135deg, #f8fafc 0%, #f1f5f9 100%);
  border-radius: 12px;
  margin-bottom: 20px;
}

.detail-header .header-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.detail-header h3 {
  margin: 0;
  font-size: 20px;
  font-weight: 700;
  color: #1f2937;
}

.questions-container {
  padding: 10px 0;
}

/* 评分圆圈样式 */
.score-display {
  display: flex;
  justify-content: center;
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
}

.score-high {
  background: linear-gradient(135deg, #36D1DC 0%, #5B86E5 100%);
}

.score-medium {
  background: linear-gradient(135deg, #e6a23c 0%, #d97706 100%);
}

.score-low {
  background: linear-gradient(135deg, #f56c6c 0%, #dc2626 100%);
}

/* 报告弹窗样式 */
.report-detail-container {
  padding: 10px 0;
}

.report-header {
  padding: 20px;
  background: linear-gradient(135deg, #f8fafc 0%, #f1f5f9 100%);
  border-radius: 12px;
  margin-bottom: 20px;
}

.header-info {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.info-row {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.info-item {
  display: flex;
  align-items: center;
  gap: 8px;
}

.info-label {
  font-size: 14px;
  color: #666;
  font-weight: 500;
}

.info-value {
  font-size: 14px;
  color: #333;
  font-weight: 600;
}

.total-score-section {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
}

.score-circle-large {
  width: 80px;
  height: 80px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  font-weight: 700;
  font-size: 24px;
}

.score-label {
  font-size: 14px;
  color: #666;
  font-weight: 500;
}

.score-display-small {
  display: flex;
  justify-content: center;
}

.score-circle-small {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  font-weight: 700;
  font-size: 12px;
}

.report-content {
  padding: 12px;
  line-height: 1.6;
  color: #333;
  font-size: 14px;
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

  .search-filters {
    flex-direction: column;
    gap: 12px;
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

  .header-info {
    flex-direction: column;
    gap: 16px;
  }

  .info-row {
    align-items: center;
  }
}
</style>