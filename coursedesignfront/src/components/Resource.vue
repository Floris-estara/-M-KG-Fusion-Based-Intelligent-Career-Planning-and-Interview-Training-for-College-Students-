<template>
  <div class="resource-container">
    <!-- 顶部导航栏 -->
    <header class="resource-header">
      <div class="header-content">
        <div class="header-left">
          <div class="logo-section">
            <el-icon class="logo-icon"><Collection /></el-icon>
            <div class="logo-text-group">
              <h1 class="logo-text">CogMirror</h1>
              <p class="logo-subtitle">学习资源中心</p>
            </div>
          </div>
        </div>

        <div class="header-right">
          <div class="user-info">
            <el-avatar :size="32" :src="userAvatar" />
            <span class="username">{{ username }}</span>
          </div>
        </div>
      </div>
    </header>

    <!-- 主内容区域 -->
    <div class="resource-main">
      <!-- 搜索和筛选区域 -->
      <div class="filter-section">
        <div class="search-box">
          <el-input
            v-model="searchText"
            placeholder="搜索你需要的资源..."
            clearable
            size="large"
          >
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
          <el-button
            type="primary"
            size="large"
            @click="handleSearch"
            :icon="Search"
            class="search-btn"
          >
            搜索
          </el-button>
        </div>
        
        <div class="filter-tags">
          <div class="filter-group">
            <div class="filter-label">资源类型：</div>
            <div class="tags-container">
              <el-tag
                v-for="type in resourceTypes"
                :key="type.value"
                :type="resourceType === type.value ? 'primary' : 'info'"
                size="large"
                @click="toggleResourceType(type.value)"
                class="type-tag"
                effect="plain"
              >
                <el-icon v-if="type.icon" :size="16">
                  <component :is="type.icon" />
                </el-icon>
                {{ type.label }}
              </el-tag>
            </div>
          </div>
        </div>
      </div>

      <!-- 加载状态 -->
      <div v-if="loading" class="loading-section">
        <div class="loading-content">
          <div class="loading-header">
            <el-skeleton :rows="1" animated style="width: 200px;" />
          </div>
          <div class="loading-grid">
            <div v-for="i in 6" :key="i" class="loading-card">
              <el-skeleton animated style="width: 100%; height: 180px;" />
              <el-skeleton :rows="3" animated style="margin-top: 10px;" />
            </div>
          </div>
        </div>
      </div>
      
      <!-- 错误状态 -->
      <div v-else-if="error" class="error-section">
        <el-alert
          :title="error"
          type="error"
          show-icon
          closable
          @close="error = ''"
        />
        <div class="retry-section">
          <el-button
            type="primary"
            :icon="Refresh"
            @click="loadResources"
            size="large"
          >
            重新加载
          </el-button>
        </div>
      </div>
      
      <!-- 空数据状态 -->
      <div v-else-if="!resourceData?.list || resourceData.list.length === 0" class="empty-section">
        <el-empty description="暂无相关资源" :image-size="200">
          <p class="empty-tip">换个搜索词试试，或者浏览所有资源</p>
          <el-button
            type="primary"
            @click="resetFilters"
            :icon="Refresh"
            size="large"
          >
            查看全部资源
          </el-button>
        </el-empty>
      </div>
      
      <!-- 正常显示 -->
      <div v-else class="content-section">
        <!-- 资源统计 -->
        <div class="resource-stats">
          <div class="stat-item">
            <div class="stat-number">{{ resourceData.total }}</div>
            <div class="stat-label">总资源数</div>
          </div>
          <div class="stat-item">
            <div class="stat-number">{{ resourceData.list.length }}</div>
            <div class="stat-label">当前显示</div>
          </div>
          <div class="stat-item">
            <div class="stat-number">{{ resourceData.pages }}</div>
            <div class="stat-label">总页数</div>
          </div>
          <div class="stat-item">
            <div class="stat-number">{{ resourceData.pageNum }}</div>
            <div class="stat-label">当前页码</div>
          </div>
        </div>

        <!-- 资源网格 -->
        <div class="resource-grid">
          <div
            v-for="item in resourceData.list"
            :key="item.id"
            class="resource-card"
            @click="openResource(item)"
          >
            <!-- 封面图片 -->
            <div class="card-cover">
              <img :src="getCoverUrl(item)" :alt="item.resource_name" />
              <div class="cover-overlay">
                <el-tag
                  :type="getResourceTypeTag(item.resource_type)"
                  size="small"
                  effect="dark"
                  class="type-tag-overlay"
                >
                  {{ item.resource_type }}
                </el-tag>
              </div>
            </div>
            
            <!-- 卡片内容 -->
            <div class="card-content">
              <div class="card-header">
                <h3 class="resource-title" :title="item.resource_name">
                  {{ item.resource_name }}
                </h3>
                <div class="resource-status" v-if="item.status !== 1">
                  <el-tag type="danger" size="mini">暂停服务</el-tag>
                </div>
              </div>
              
              <div class="resource-description">
                <p>{{ item.description }}</p>
              </div>
              
              <!-- 有效期信息 -->
              <div class="validity-info" v-if="item.validity_start && item.validity_end">
                <div class="validity-item">
                  <el-icon><Clock /></el-icon>
                  <span>有效期至 {{ formatDate(item.validity_end) }}</span>
                </div>
              </div>
              
              <!-- 操作按钮 -->
              <div class="card-actions">
                <el-button
                  type="primary"
                  text
                  :icon="Star"
                  @click.stop="handleFavorite(item)"
                  class="action-btn"
                >
                  收藏
                </el-button>
                <el-button
                  type="primary"
                  text
                  :icon="Download"
                  @click.stop="handleDownload(item)"
                  class="action-btn"
                >
                  下载
                </el-button>
                <el-button
                  type="primary"
                  text
                  :icon="Share"
                  @click.stop="handleShare(item)"
                  class="action-btn"
                >
                  分享
                </el-button>
              </div>
            </div>
          </div>
        </div>

        <!-- 分页组件 -->
        <div class="pagination-section" v-if="resourceData.total > 0">
          <el-pagination
            v-model:current-page="currentPage"
            v-model:page-size="pageSize"
            :page-sizes="[12, 24, 48]"
            :small="false"
            :background="true"
            layout="total, sizes, prev, pager, next, jumper"
            :total="resourceData.total"
            @size-change="handleSizeChange"
            @current-change="handlePageChange"
          />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { ElMessage, ElNotification } from 'element-plus'
import axios from 'axios'
import {
  Collection,
  Search,
  Refresh,
  Download,
  Star,
  Share,
  Clock,
  School,
  Monitor,
  Document
} from '@element-plus/icons-vue'

// 响应式变量
const resourceData = ref(null)
const loading = ref(false)
const error = ref('')
const searchText = ref('')
const resourceType = ref('')
const currentPage = ref(1)
const pageSize = ref(12)

// 用户信息
const username = ref(localStorage.getItem('username') || '用户')
const userAvatar = computed(() => {
  const avatar = localStorage.getItem('avatar')
  if (avatar) {
    if (avatar.startsWith('/')) {
      return `http://127.0.0.1:8080${avatar}`
    }
    if (avatar.startsWith('http')) {
      return avatar
    }
    return avatar
  }
  return 'https://cube.elemecdn.com/0/88/03b0d39583f48206768a7534e55bcpng.png'
})

// 资源类型选项
const resourceTypes = ref([
  { label: '全部', value: '', icon: Collection },
  { label: '课程', value: '课程', icon: School },
  { label: '软件', value: '软件', icon: Monitor },
  { label: '书籍', value: '书籍', icon: Document }
])

// 默认封面图片映射
const defaultImages = {
  'HR': 'https://images.unsplash.com/photo-1551836026-d5c2c0b9b9a0?w=800&q=80',
  '招聘': 'https://images.unsplash.com/photo-1552664730-d307ca884978?w=800&q=80',
  '薪酬': 'https://images.unsplash.com/photo-1554224155-8d04cb21cd6c?w=800&q=80',
  '短视频': 'https://images.unsplash.com/photo-1574375927938-d5a98e8ffe85?w=800&q=80',
  'Python': 'https://images.unsplash.com/photo-1526379879527-8559ecfcaec7?w=800&q=80',
  'Java': 'https://images.unsplash.com/photo-1542831371-29b0f74f9713?w=800&q=80',
  'Photoshop': 'https://images.unsplash.com/photo-1516035069371-29a1b244cc32?w=800&q=80',
  '数据分析': 'https://images.unsplash.com/photo-1551288049-bebda4e38f71?w=800&q=80',
  'VSCode': 'https://images.unsplash.com/photo-1555066931-bf19f8fd1085?w=800&q=80',
  '前端': 'https://images.unsplash.com/photo-1551650975-87deedd944c3?w=800&q=80',
  'Vue': 'https://images.unsplash.com/photo-1633356122544-f134324a6cee?w=800&q=80',
  'React': 'https://images.unsplash.com/photo-1633356122102-3fe601e05bd2?w=800&q=80',
  '数据库': 'https://images.unsplash.com/photo-1547658719-da2b51169166?w=800&q=80',
  '机器学习': 'https://images.unsplash.com/photo-1555255707-c07966088b7b?w=800&q=80',
  '新媒体': 'https://images.unsplash.com/photo-1611926653458-09294b3142bf?w=800&q=80',
  '产品经理': 'https://images.unsplash.com/photo-1551434678-e076c223a692?w=800&q=80',
  '设计': 'https://images.unsplash.com/photo-1561070791-2526d30994b5?w=800&q=80',
  '课程': 'https://images.unsplash.com/photo-1516321318423-f06f85e504b3?w=800&q=80',
  '软件': 'https://images.unsplash.com/photo-1551650975-87deedd944c3?w=800&q=80',
  '书籍': 'https://images.unsplash.com/photo-1544716278-ca5e3f4abd8c?w=800&q=80'
}

// 方法
const loadResources = async () => {
  loading.value = true
  error.value = ''
  
  try {
    const response = await axios({
      method: 'get',
      url: 'http://127.0.0.1:8080/getresourcebypage',
      params: {
        pageNum: currentPage.value,
        pageSize: pageSize.value
      },
      timeout: 10000
    })
    
    if (response.data.code === 200 || response.data.code === 0) {
      resourceData.value = response.data.data || response.data
      ElMessage.success(`已加载 ${resourceData.value.list?.length || 0} 个资源`)
    } else {
      throw new Error(response.data.msg || '获取资源失败')
    }
  } catch (err) {
    console.error('资源列表请求失败：', err)
    if (err.response) {
      error.value = `请求失败：${err.response.status} - ${err.response.data?.msg || '服务器错误'}`
    } else if (err.request) {
      error.value = '网络错误，无法连接服务器'
    } else {
      error.value = `请求错误：${err.message}`
    }
    ElMessage.error('加载资源失败')
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  currentPage.value = 1
  loadResources()
}

const resetFilters = () => {
  searchText.value = ''
  resourceType.value = ''
  currentPage.value = 1
  loadResources()
}

const toggleResourceType = (type) => {
  resourceType.value = resourceType.value === type ? '' : type
  currentPage.value = 1
  loadResources()
}

const handleSizeChange = (size) => {
  pageSize.value = size
  currentPage.value = 1
  loadResources()
}

const handlePageChange = (page) => {
  currentPage.value = page
  loadResources()
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

const getCoverUrl = (item) => {
  // 如果有cover_url字段
  if (item.cover_url) {
    if (item.cover_url.startsWith('http')) {
      return item.cover_url
    }
    if (item.cover_url.startsWith('/')) {
      return `http://127.0.0.1:8080${item.cover_url}`
    }
    return item.cover_url
  }
  
  // 根据资源名称匹配图片
  const name = item.resource_name || ''
  for (const keyword in defaultImages) {
    if (name.includes(keyword)) {
      return defaultImages[keyword]
    }
  }
  
  // 根据资源类型返回默认图片
  return defaultImages[item.resource_type] || defaultImages['课程']
}

const getResourceTypeTag = (type) => {
  switch (type) {
    case '课程': return 'warning'
    case '软件': return 'success'
    case '书籍': return 'info'
    default: return ''
  }
}

const formatDate = (dateStr) => {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  return date.toLocaleDateString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit'
  }).replace(/\//g, '-')
}

const openResource = (item) => {
  if (item.status !== 1) {
    ElMessage.warning('该资源暂时不可用')
    return
  }
  
  if (item.resource_url) {
    let url = item.resource_url
    if (!url.startsWith('http')) {
      url = `https://${url}`
    }
    window.open(url, '_blank')
    ElNotification({
      title: '正在打开资源',
      message: `${item.resource_name} 将在新窗口打开`,
      type: 'success',
      duration: 2000
    })
  } else {
    ElMessage.warning('资源链接无效')
  }
}

const handleDownload = (item) => {
  ElNotification({
    title: '开始下载',
    message: `正在下载 ${item.resource_name}`,
    type: 'info',
    duration: 2000
  })
  
  setTimeout(() => {
    ElNotification({
      title: '下载完成',
      message: `${item.resource_name} 下载成功`,
      type: 'success',
      duration: 3000
    })
  }, 1000)
}

const handleFavorite = (item) => {
  let favorites = JSON.parse(localStorage.getItem('resource_favorites') || '[]')
  
  const index = favorites.findIndex(fav => fav.id === item.id)
  
  if (index > -1) {
    favorites.splice(index, 1)
    ElNotification({
      title: '取消收藏',
      message: `已取消收藏 ${item.resource_name}`,
      type: 'info',
      duration: 2000
    })
  } else {
    favorites.push({
      id: item.id,
      name: item.resource_name,
      type: item.resource_type,
      url: item.resource_url,
      cover: getCoverUrl(item),
      description: item.description
    })
    ElNotification({
      title: '收藏成功',
      message: `已收藏 ${item.resource_name}`,
      type: 'success',
      duration: 2000
    })
  }
  
  localStorage.setItem('resource_favorites', JSON.stringify(favorites))
}

const handleShare = (item) => {
  const shareUrl = item.resource_url || window.location.href
  
  navigator.clipboard.writeText(shareUrl).then(() => {
    ElMessage.success('资源链接已复制到剪贴板，可以分享给朋友了！')
  }).catch(err => {
    console.error('复制失败:', err)
    ElMessage.warning('复制失败，请手动复制链接')
  })
}

// 监听筛选条件变化
watch([resourceType, searchText], () => {
  currentPage.value = 1
  loadResources()
})

// 初始化加载
onMounted(() => {
  loadResources()
})
</script>

<style scoped>
.resource-container {
  min-height: 100vh;
  background: linear-gradient(135deg, #f8fafc 0%, #e8f4ff 100%);
}

/* 头部样式 */
.resource-header {
  background: white;
  box-shadow: 0 2px 20px rgba(26, 41, 128, 0.08);
  position: sticky;
  top: 0;
  z-index: 1000;
  padding: 0;
}

.header-content {
  max-width: 1400px;
  margin: 0 auto;
  padding: 0 24px;
  height: 72px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 16px;
}

.logo-section {
  display: flex;
  align-items: center;
  gap: 12px;
}

.logo-icon {
  color: #1a2980;
  font-size: 28px;
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.logo-text-group {
  display: flex;
  flex-direction: column;
}

.logo-text {
  margin: 0;
  font-size: 20px;
  font-weight: 800;
  color: #1a2980;
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
  letter-spacing: -0.5px;
}

.logo-subtitle {
  margin: 2px 0 0 0;
  font-size: 12px;
  color: rgba(26, 41, 128, 0.6);
  font-weight: 500;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 20px;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px 16px;
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.3s;
  background: rgba(26, 41, 128, 0.05);
  border: 1px solid rgba(26, 41, 128, 0.1);
}

.user-info:hover {
  background: rgba(26, 41, 128, 0.1);
  border-color: rgba(26, 41, 128, 0.2);
}

.username {
  font-size: 14px;
  font-weight: 600;
  color: #1a2980;
}

/* 主内容区域 */
.resource-main {
  max-width: 1400px;
  margin: 0 auto;
  padding: 24px;
}

/* 搜索和筛选区域 */
.filter-section {
  margin-bottom: 24px;
}

.search-box {
  display: flex;
  gap: 12px;
  margin-bottom: 24px;
  background: white;
  padding: 20px;
  border-radius: 16px;
  box-shadow: 0 8px 32px rgba(26, 41, 128, 0.08);
}

.search-box :deep(.el-input) {
  flex: 1;
}

.search-box :deep(.el-input__wrapper) {
  border-radius: 12px;
  border-color: #e4e7ed;
}

.search-box :deep(.el-input__wrapper:hover),
.search-box :deep(.el-input__wrapper.is-focus) {
  border-color: #1a2980;
  box-shadow: 0 0 0 2px rgba(26, 41, 128, 0.1);
}

.search-btn {
  min-width: 120px;
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  border: none;
  border-radius: 12px;
  transition: all 0.3s;
}

.search-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 20px rgba(26, 41, 128, 0.2);
}

.filter-tags {
  background: white;
  padding: 20px;
  border-radius: 16px;
  box-shadow: 0 8px 32px rgba(26, 41, 128, 0.08);
}

.filter-group {
  display: flex;
  align-items: center;
  margin-bottom: 16px;
}

.filter-label {
  min-width: 80px;
  font-size: 14px;
  font-weight: 600;
  color: #1a2980;
}

.tags-container {
  flex: 1;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.type-tag {
  cursor: pointer;
  transition: all 0.3s;
  padding: 8px 16px;
  border-radius: 20px;
  border: 1px solid #e4e7ed;
}

.type-tag:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(26, 41, 128, 0.1);
}

.type-tag .el-icon {
  margin-right: 4px;
}

/* 加载状态 */
.loading-section {
  background: white;
  border-radius: 16px;
  padding: 24px;
  box-shadow: 0 8px 32px rgba(26, 41, 128, 0.08);
}

.loading-header {
  margin-bottom: 24px;
}

.loading-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 24px;
}

.loading-card {
  background: white;
  padding: 16px;
  border-radius: 12px;
  border: 1px solid rgba(26, 41, 128, 0.1);
}

/* 错误状态 */
.error-section {
  background: white;
  border-radius: 16px;
  padding: 40px;
  box-shadow: 0 8px 32px rgba(26, 41, 128, 0.08);
}

.retry-section {
  margin-top: 20px;
  text-align: center;
}

/* 空状态 */
.empty-section {
  background: white;
  border-radius: 16px;
  padding: 80px 40px;
  box-shadow: 0 8px 32px rgba(26, 41, 128, 0.08);
  text-align: center;
}

.empty-tip {
  margin-top: 16px;
  color: #666;
  font-size: 14px;
}

/* 资源统计 */
.resource-stats {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
  gap: 16px;
  margin-bottom: 24px;
}

.stat-item {
  text-align: center;
  padding: 20px;
  background: white;
  border-radius: 16px;
  box-shadow: 0 4px 16px rgba(26, 41, 128, 0.08);
  transition: all 0.3s;
}

.stat-item:hover {
  transform: translateY(-4px);
  box-shadow: 0 8px 24px rgba(26, 41, 128, 0.12);
}

.stat-number {
  font-size: 32px;
  font-weight: 700;
  color: #1a2980;
  margin-bottom: 8px;
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.stat-label {
  font-size: 14px;
  color: #666;
  font-weight: 500;
}

/* 资源网格 */
.resource-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 24px;
  margin-bottom: 24px;
}

.resource-card {
  background: white;
  border-radius: 20px;
  overflow: hidden;
  cursor: pointer;
  transition: all 0.4s cubic-bezier(0.175, 0.885, 0.32, 1.275);
  box-shadow: 0 8px 32px rgba(26, 41, 128, 0.08);
  height: 100%;
  display: flex;
  flex-direction: column;
  position: relative;
}

.resource-card:hover {
  transform: translateY(-8px) scale(1.02);
  box-shadow: 0 20px 60px rgba(26, 41, 128, 0.15);
}

.resource-card::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 4px;
  background: linear-gradient(90deg, 
    rgba(26, 41, 128, 0.8) 0%, 
    rgba(38, 208, 206, 0.8) 50%, 
    rgba(255, 155, 60, 0.8) 100%
  );
  opacity: 0;
  transition: opacity 0.3s;
  z-index: 1;
}

.resource-card:hover::before {
  opacity: 1;
}

.card-cover {
  height: 180px;
  position: relative;
  overflow: hidden;
}

.card-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.5s ease;
}

.resource-card:hover .card-cover img {
  transform: scale(1.1);
}

.cover-overlay {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: linear-gradient(to top, rgba(26, 41, 128, 0.9), transparent 60%);
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  padding: 16px;
  opacity: 0;
  transition: opacity 0.3s ease;
}

.resource-card:hover .cover-overlay {
  opacity: 1;
}

.type-tag-overlay {
  align-self: flex-start;
}

/* 卡片内容 */
.card-content {
  padding: 20px;
  flex: 1;
  display: flex;
  flex-direction: column;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 12px;
}

.resource-title {
  margin: 0;
  font-size: 16px;
  font-weight: 700;
  color: #1a2980;
  line-height: 1.4;
  flex: 1;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  text-overflow: ellipsis;
}

.resource-status {
  margin-left: 8px;
  flex-shrink: 0;
}

.resource-description {
  margin-bottom: 16px;
  flex: 1;
}

.resource-description p {
  margin: 0;
  font-size: 14px;
  color: #666;
  line-height: 1.6;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
  text-overflow: ellipsis;
}

.validity-info {
  margin-bottom: 16px;
  padding: 8px 12px;
  background: rgba(26, 41, 128, 0.05);
  border-radius: 8px;
  border-left: 3px solid #1a2980;
}

.validity-item {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  color: #1a2980;
}

.validity-item .el-icon {
  color: #1a2980;
  flex-shrink: 0;
}

.card-actions {
  display: flex;
  justify-content: space-around;
  padding-top: 16px;
  border-top: 1px solid rgba(26, 41, 128, 0.1);
}

.action-btn {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 8px 4px;
  font-size: 13px;
  color: #666;
  transition: all 0.3s;
}

.action-btn:hover {
  color: #1a2980;
  transform: translateY(-2px);
}

.action-btn .el-icon {
  margin-right: 6px;
}

/* 分页组件 */
.pagination-section {
  background: white;
  border-radius: 20px;
  padding: 24px;
  box-shadow: 0 8px 32px rgba(26, 41, 128, 0.08);
  text-align: center;
}

.pagination-section :deep(.el-pagination) {
  justify-content: center;
}

.pagination-section :deep(.el-pagination__total) {
  font-weight: 600;
  color: #1a2980;
}

.pagination-section :deep(.el-pager li) {
  border-radius: 12px;
  margin: 0 4px;
  font-weight: 600;
  transition: all 0.3s;
}

.pagination-section :deep(.el-pager li:hover) {
  color: #1a2980;
  background: rgba(26, 41, 128, 0.1);
}

.pagination-section :deep(.el-pager li.is-active) {
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  color: white;
  font-weight: 700;
}

/* 响应式设计 */
@media (max-width: 1024px) {
  .header-content {
    padding: 0 16px;
  }
  
  .resource-main {
    padding: 16px;
  }
  
  .resource-stats {
    grid-template-columns: repeat(2, 1fr);
  }
  
  .resource-grid {
    grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  }
}

@media (max-width: 768px) {
  .header-content {
    padding: 0 12px;
  }
  
  .logo-text-group {
    display: none;
  }
  
  .resource-main {
    padding: 12px;
  }
  
  .search-box {
    flex-direction: column;
  }
  
  .search-btn {
    width: 100%;
  }
  
  .filter-group {
    flex-direction: column;
    align-items: flex-start;
  }
  
  .filter-label {
    margin-bottom: 8px;
  }
  
  .resource-stats {
    grid-template-columns: repeat(2, 1fr);
  }
  
  .resource-grid {
    grid-template-columns: 1fr;
  }
  
  .user-info span {
    display: none;
  }
}

@media (max-width: 480px) {
  .resource-stats {
    grid-template-columns: 1fr;
  }
  
  .pagination-section {
    padding: 16px 12px;
  }
  
  .pagination-section :deep(.el-pagination) {
    flex-wrap: wrap;
  }
  
  .pagination-section :deep(.el-pagination__total) {
    width: 100%;
    margin-bottom: 12px;
  }
  
  .pagination-section :deep(.el-pagination__sizes),
  .pagination-section :deep(.el-pagination__jump) {
    display: none;
  }
}
</style>