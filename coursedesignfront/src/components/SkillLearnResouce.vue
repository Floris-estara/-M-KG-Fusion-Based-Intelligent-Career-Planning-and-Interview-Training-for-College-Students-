<template>
  <div class="resource-skill-management">
    <!-- 头部区域 -->
    <div class="header-container">
      <div class="header-content">
        <div class="title-section">
          <h1 class="page-title">
            <el-icon style="margin-right: 12px; vertical-align: middle;"><Collection /></el-icon>
            资源技能管理
          </h1>
          <p class="page-subtitle">管理学习资源与技能的关联关系</p>
        </div>
        <div class="header-stats">
          <div class="stat-item">
            <div class="stat-number">{{ total || 0 }}</div>
            <div class="stat-label">总关联数</div>
          </div>
          <div class="stat-item">
            <div class="stat-number">{{ uniqueResources }}</div>
            <div class="stat-label">关联资源</div>
          </div>
          <div class="stat-item">
            <div class="stat-number">{{ uniqueSkills }}</div>
            <div class="stat-label">关联技能</div>
          </div>
          <div class="stat-item">
            <div class="stat-number">{{ activeResources }}</div>
            <div class="stat-label">可用资源</div>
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
              placeholder="输入技能名称搜索" 
              size="large"
              clearable
              @keyup.enter="searchbyname"
              style="width: 280px; margin-right: 16px;"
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
              @click="resetSearch"
              :icon="Refresh"
            >
              重置
            </el-button>
          </div>
          
          <div class="action-buttons">
            <el-button 
              type="primary" 
              @click="addresourceskill" 
              :icon="Plus"
              class="add-btn"
            >
              新增关联
            </el-button>
          </div>
        </div>
      </div>
    </el-card>

    <!-- 数据表格 -->
    <el-card class="table-card" shadow="never">
      <template #header>
        <div class="table-header">
          <span class="table-title">资源技能关联列表</span>
          <div class="table-actions">
            <el-tag type="info" size="large" class="count-tag">
              共 {{ total }} 条关联
            </el-tag>
          </div>
        </div>
      </template>

      <el-table 
        :data="cslist" 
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
        <el-table-column label="关联ID" width="90" align="center">
          <template #default="scope">
            <el-tag type="info" effect="light" size="small">
              {{ scope.row.resource_skill?.id || '-' }}
            </el-tag>
          </template>
        </el-table-column>
        
        <el-table-column label="资源信息" min-width="280">
          <template #default="scope">
            <div class="resource-info-cell">
              <div class="resource-header">
                <div class="resource-id-badge">
                  <el-tag size="small" type="primary">ID: {{ scope.row.id }}</el-tag>
                </div>
                <div class="resource-status">
                  <el-tag 
                    :type="scope.row.status === 1 ? 'success' : 'danger'" 
                    size="small" 
                    effect="light"
                  >
                    {{ scope.row.status === 1 ? '正常' : '禁用' }}
                  </el-tag>
                </div>
              </div>
              
              <div class="resource-main">
                <h4 class="resource-name" :title="scope.row.resource_name">
                  {{ scope.row.resource_name }}
                </h4>
                <p class="resource-description" v-if="scope.row.description">
                  {{ scope.row.description }}
                </p>
              </div>
              
              <div class="resource-footer">
                <div class="uploader-info">
                  <el-icon style="margin-right: 4px; font-size: 12px;"><User /></el-icon>
                  <span>上传者: {{ scope.row.upload_user_id }}</span>
                </div>
                <div class="resource-link" v-if="scope.row.resource_url">
                  <el-link 
                    :href="scope.row.resource_url" 
                    target="_blank" 
                    type="primary"
                    :underline="false"
                    size="small"
                  >
                    <el-icon style="margin-right: 2px; font-size: 12px;"><Link /></el-icon>
                    查看资源
                  </el-link>
                </div>
              </div>
            </div>
          </template>
        </el-table-column>
        
        <el-table-column label="技能信息" min-width="280">
          <template #default="scope">
            <div class="skill-info-cell">
              <div class="skill-header">
                <div class="skill-id-badge">
                  <el-tag size="small" type="warning">ID: {{ scope.row.skill?.id || '-' }}</el-tag>
                </div>
                <div class="skill-proficiency">
                  <el-tag 
                    :type="getProficiencyType(scope.row.skill?.proficiency)"
                    size="small"
                    effect="light"
                  >
                    {{ scope.row.skill?.proficiency || '未分级' }}
                  </el-tag>
                </div>
              </div>
              
              <div class="skill-main">
                <h4 class="skill-name" :title="scope.row.skill?.skill_name">
                  {{ scope.row.skill?.skill_name || '-' }}
                </h4>
                <div class="skill-category">
                  <el-tag v-if="scope.row.skill?.category" type="primary" effect="plain" size="small">
                    {{ scope.row.skill.category }}
                  </el-tag>
                  <span v-else class="no-data">未分类</span>
                </div>
                <p class="skill-description" v-if="scope.row.skill?.description">
                  {{ scope.row.skill.description }}
                </p>
              </div>
            </div>
          </template>
        </el-table-column>
        
        <el-table-column label="封面图片" width="120" align="center">
          <template #default="scope">
            <div class="cover-container">
              <el-image
                v-if="scope.row.cover_url"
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
              <el-tag v-else type="info" effect="light" size="small">无封面</el-tag>
            </div>
          </template>
        </el-table-column>
        
        <el-table-column label="操作" width="200" fixed="right" align="center">
          <template #default="scope">
            <div class="operation-btns">
              <el-button
                size="small"
                type="info"
                plain
                @click="viewResource(scope.row)" 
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
                type="danger"
                plain
                @click="handleDelete(scope.row.resource_skill?.skill_id, scope.row.resource_skill?.resource_id)" 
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
      :title="isadd ? '新增资源技能关联' : '编辑资源技能关联'" 
      width="500px"
      :close-on-click-modal="false"
    >
      <el-form 
        :model="addform" 
        label-width="100px" 
        label-position="right"
        :rules="formRules"
        ref="formRef"
      >
        <el-form-item v-if="!isadd" label="关联ID">
          <el-input v-model="addform.id" disabled />
        </el-form-item>
        
        <el-form-item label="资源ID" prop="resource_id">
          <el-input 
            v-model="addform.resource_id" 
            placeholder="请输入资源ID"
            clearable
            type="number"
          >
            <template #prefix>
              <el-icon><Document /></el-icon>
            </template>
          </el-input>
          <div class="form-tip" v-if="!isadd && currentResourceInfo">
            当前资源: {{ currentResourceInfo }}
          </div>
        </el-form-item>
        
        <el-form-item label="技能ID" prop="skill_id">
          <el-input 
            v-model="addform.skill_id" 
            placeholder="请输入技能ID"
            clearable
            type="number"
          >
            <template #prefix>
              <el-icon><Collection /></el-icon>
            </template>
          </el-input>
          <div class="form-tip" v-if="!isadd && currentSkillInfo">
            当前技能: {{ currentSkillInfo }}
          </div>
        </el-form-item>
        
        <el-form-item>
          <el-button 
            type="primary" 
            link 
            @click="showResourceList"
            :icon="Document"
            size="small"
          >
            查看资源列表
          </el-button>
          <el-button 
            type="primary" 
            link 
            @click="showSkillList"
            :icon="Collection"
            size="small"
          >
            查看技能列表
          </el-button>
        </el-form-item>
      </el-form>
      
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="dialogVisible = false" size="large">取消</el-button>
          <el-button type="primary" @click="updateresourceskill" size="large" :loading="formLoading">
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
  View, Document, Picture, Link, User, Loading
} from '@element-plus/icons-vue';

// 核心数据
const cslist = ref([]);
const total = ref(0);
const loading = ref(false);
const formLoading = ref(false);
const selectedRows = ref([]);
const dialogVisible = ref(false);
const formRef = ref(null);
const isadd = ref(false);

// 筛选条件
const name = ref('');

// 分页
const currentPage = ref(1);
const pageSize = ref(10);

// 表单数据
const addform = reactive({
  id: '',
  resource_id: '',
  skill_id: ''
});

// 自定义验证器 - 验证是否为有效数字
const validateNumber = (rule, value, callback) => {
  if (!value && value !== 0) {
    callback(new Error('该字段不能为空'));
  } else if (isNaN(Number(value))) {
    callback(new Error('请输入有效的数字'));
  } else {
    callback();
  }
};

// 表单验证规则
const formRules = {
  resource_id: [
    { required: true, message: '请输入资源ID', trigger: 'blur' },
    { validator: validateNumber, trigger: 'blur' }
  ],
  skill_id: [
    { required: true, message: '请输入技能ID', trigger: 'blur' },
    { validator: validateNumber, trigger: 'blur' }
  ]
};

// 计算属性
const uniqueResources = computed(() => {
  const resourceIds = new Set(cslist.value.map(item => item.id));
  return resourceIds.size;
});

const uniqueSkills = computed(() => {
  const skillIds = new Set(cslist.value.map(item => item.skill?.id).filter(id => id));
  return skillIds.size;
});

const activeResources = computed(() => {
  return cslist.value.filter(item => item.status === 1).length;
});

const currentResourceInfo = computed(() => {
  if (!addform.resource_id || isadd.value) return null;
  const resource = cslist.value.find(item => item.id == addform.resource_id);
  return resource ? `${resource.resource_name} (ID: ${resource.id})` : null;
});

const currentSkillInfo = computed(() => {
  if (!addform.skill_id || isadd.value) return null;
  const resourceSkill = cslist.value.find(item => item.skill?.id == addform.skill_id);
  return resourceSkill ? `${resourceSkill.skill?.skill_name} (ID: ${resourceSkill.skill?.id})` : null;
});

onMounted(() => {
  getdata();
});

// 工具函数
const getProficiencyType = (proficiency) => {
  const types = {
    '入门': 'info',
    '初级': 'success', 
    '中级': 'warning',
    '高级': 'danger',
    '专家': 'primary'
  };
  return types[proficiency] || 'info';
};

// 数据加载
const getdata = () => {
  loading.value = true;
  
  axios({
    method: 'get',
    url: 'http://127.0.0.1:8080/resourcelistbypage',
    params: { 
      pageNum: currentPage.value, 
      pageSize: pageSize.value 
    }
  }).then(res => {
    if (res.data.code === 0 || res.data.code === 200) {
      const data = res.data.data || res.data;
      cslist.value = data.list || [];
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
  currentPage.value = 1;
  getdata();
};

// 搜索功能
const searchbyname = () => {
  if (!name.value.trim()) {
    ElMessage.warning('请输入技能名称');
    return;
  }
  
  loading.value = true;
  currentPage.value = 1;
  
  axios({
    method: 'get',
    url: 'http://127.0.0.1:8080/resourcelistbyskillname',
    params: {
      name: name.value.trim()
    }
  }).then(res => {
    if (res.data.code === 0) {
      cslist.value = res.data.data || [];
      total.value = cslist.value.length;
    } else {
      ElMessage.error('搜索失败：' + res.data.msg);
    }
  }).catch(err => {
    console.error('搜索失败:', err);
    ElMessage.error('搜索失败，请检查网络连接');
  }).finally(() => {
    loading.value = false;
  });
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

// 查看资源
const viewResource = (row) => {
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

// 查看资源列表
const showResourceList = () => {
  ElMessage.info('资源列表功能开发中...');
};

// 查看技能列表
const showSkillList = () => {
  ElMessage.info('技能列表功能开发中...');
};

// 新增关联
const addresourceskill = () => {
  isadd.value = true;
  dialogVisible.value = true;
  
  addform.id = '';
  addform.resource_id = '';
  addform.skill_id = '';
  
  if (formRef.value) {
    formRef.value.clearValidate();
  }
};

// 编辑关联
const handleEdit = (row) => {
  isadd.value = false;
  dialogVisible.value = true;
  
  addform.id = row.resource_skill?.id || '';
  addform.resource_id = row.id || '';
  addform.skill_id = row.skill?.id || '';
  
  if (formRef.value) {
    formRef.value.clearValidate();
  }
};

// 删除关联
const handleDelete = async (skillId, resourceId) => {
  if (!skillId || !resourceId) {
    ElMessage.warning('请选择要删除的记录');
    return;
  }

  try {
    await ElMessageBox.confirm(
      '确定要删除这个资源技能关联吗？此操作不可恢复。',
      '删除确认',
      {
        confirmButtonText: '确定删除',
        cancelButtonText: '取消',
        type: 'warning',
        confirmButtonClass: 'el-button--danger',
        center: true
      }
    );

    loading.value = true;

    const response = await axios.get('http://127.0.0.1:8080/deleteresourceskill', {
      params: {
        skill_id: skillId,
        resource_id: resourceId
      }
    });

    const { code, msg } = response.data || {};
    
    if (code === 0 || msg === '删除成功') {
      ElMessage.success('删除成功');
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

// 更新关联
const updateresourceskill = async () => {
  if (!formRef.value) return;

  try {
    await formRef.value.validate();

    formLoading.value = true;

    // 确保只传递必要的参数
    const submitParams = {
      resource_id: Number(addform.resource_id) || 0,
      skill_id: Number(addform.skill_id) || 0
    };

    // 修改时需要传递 id
    if (!isadd.value && addform.id) {
      submitParams.id = Number(addform.id);
    }

    console.log('[技能资源] 提交参数:', submitParams);

    const url = isadd.value ? 'http://127.0.0.1:8080/addresourceskill1' : 'http://127.0.0.1:8080/updateSourceSkill';
    const successMsg = isadd.value ? '新增成功' : '修改成功';

    const response = await axios({
      method: 'get',
      url: url,
      params: submitParams
    });

    console.log('[技能资源] 响应:', response.data);

    if (response.data.code === 0 || response.data.msg === '添加成功' || response.data.msg === '修改成功') {
      ElMessage.success(successMsg);
      dialogVisible.value = false;
      getdata();
    } else {
      throw new Error(response.data.msg || `${isadd.value ? '新增' : '修改'}失败`);
    }
  } catch (error) {
    if (error.name !== 'CanceledError') {
      console.error('[技能资源] 操作失败，详细错误:', error);
      console.error('[技能资源] 错误类型:', typeof error);
      console.error('[技能资源] 错误信息:', error.message);
      console.error('[技能资源] 响应数据:', error.response?.data);
      console.error('[技能资源] 错误对象 JSON:', JSON.stringify(error));

      // 展开错误对象的所有属性
      if (typeof error === 'object' && error !== null) {
        console.error('[技能资源] 错误属性:');
        for (let key in error) {
          console.error(`  ${key}:`, error[key]);
        }
      }

      // 提取错误信息
      let errorMsg = '操作失败';
      if (error.message) {
        errorMsg = error.message;
      } else if (error.response?.data?.msg) {
        errorMsg = error.response.data.msg;
      } else if (error.response?.data?.message) {
        errorMsg = error.response.data.message;
      } else if (typeof error === 'string') {
        errorMsg = error;
      } else if (error.field) {
        // 表单验证错误
        errorMsg = `请填写正确的${error.field}`;
      }

      ElMessage.error(errorMsg);
    }
  } finally {
    formLoading.value = false;
  }
};
</script>

<style scoped>
.resource-skill-management {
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

/* 资源信息单元格样式 */
.resource-info-cell {
  padding: 8px;
}

.resource-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.resource-id-badge,
.resource-status {
  display: flex;
  align-items: center;
}

.resource-main {
  margin-bottom: 8px;
}

.resource-name {
  margin: 0 0 4px 0;
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  line-height: 1.4;
  display: -webkit-box;
  -webkit-line-clamp: 1;
  -webkit-box-orient: vertical;
  overflow: hidden;
  text-overflow: ellipsis;
}

.resource-description {
  margin: 0;
  font-size: 12px;
  color: #666;
  line-height: 1.4;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  text-overflow: ellipsis;
}

.resource-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 8px;
  padding-top: 8px;
  border-top: 1px solid #f0f0f0;
}

.uploader-info {
  display: flex;
  align-items: center;
  font-size: 11px;
  color: #909399;
}

.resource-link {
  display: flex;
  align-items: center;
}

/* 技能信息单元格样式 */
.skill-info-cell {
  padding: 8px;
}

.skill-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.skill-id-badge,
.skill-proficiency {
  display: flex;
  align-items: center;
}

.skill-main {
  margin-bottom: 8px;
}

.skill-name {
  margin: 0 0 4px 0;
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  line-height: 1.4;
  display: -webkit-box;
  -webkit-line-clamp: 1;
  -webkit-box-orient: vertical;
  overflow: hidden;
  text-overflow: ellipsis;
}

.skill-category {
  margin-bottom: 4px;
}

.skill-description {
  margin: 0;
  font-size: 12px;
  color: #666;
  line-height: 1.4;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  text-overflow: ellipsis;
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
.form-tip {
  margin-top: 4px;
  font-size: 12px;
  color: #666;
  line-height: 1.4;
  padding: 4px 8px;
  background: #f5f7fa;
  border-radius: 4px;
  border-left: 3px solid #409EFF;
}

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

  .search-filters :deep(.el-input) {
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
  .resource-skill-management {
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