<template>
  <div class="learning-page">
    <!-- 简化顶部导航 - 只保留返回按钮和LOGO -->
    <header class="learning-header">
      <div class="header-content">
        <div class="header-left">
          <el-button 
            @click="goBack"
            class="back-btn"
            type="text"
            circle
          >
            <el-icon><ArrowLeft /></el-icon>
          </el-button>
          
          <div class="logo-section">
            <el-icon class="logo-icon"><StarFilled /></el-icon>
            <div class="logo-text-group">
              <!-- <h1 class="logo-text">CogMirror</h1> -->   
              <p class="logo-subtitle">学习中心</p>
            </div>
          </div>
        </div>

        <div class="header-right">
          <div class="user-info" @click="gotoDashboard">
            <el-avatar :size="32" :src="userInfo.avatar" />
            <span class="username">{{ userInfo.username }}</span>
          </div>
        </div>
      </div>
    </header>

    <!-- 学习中心主内容 -->
    <div class="learning-container">
      <!-- 页面头部 -->
      <div class="page-header">
        <h1>{{ learningTask?.title || '产品原型设计实战课程' }}</h1>
        <div class="header-stats">
          <div class="stat-item">
            <span class="stat-number">{{ courseInfo.students }}</span>
            <span class="stat-label">人在学习</span>
          </div>
          <div class="stat-item">
            <span class="stat-number">{{ courseInfo.chapters }}</span>
            <span class="stat-label">个章节</span>
          </div>
          <div class="stat-item">
            <span class="stat-number">{{ courseInfo.hours }}</span>
            <span class="stat-label">小时内容</span>
          </div>
        </div>
      </div>

      <!-- 主体内容 -->
      <main class="main-content">
        <!-- 左侧视频与课程信息区 -->
        <section class="left-section">
          <!-- 视频播放区域 -->
          <div class="video-section">
            <div class="video-player">
              <!-- B站视频嵌入 -->
              <div class="video-container" v-if="canEmbed && !showThumbnail">
                <iframe
                  ref="bilibiliVideo"
                  :src="bilibiliEmbedUrl"
                  width="100%"
                  height="100%"
                  frameborder="0"
                  allowfullscreen
                  scrolling="no"
                  sandbox="allow-top-navigation allow-same-origin allow-forms allow-scripts allow-popups"
                  @load="onVideoLoad"
                ></iframe>
              </div>
              
              <!-- 视频缩略图（点击后加载iframe） -->
              <div class="video-placeholder" v-if="canEmbed && showThumbnail" @click="loadBilibiliVideo">
                <div class="video-overlay">
                  <el-icon class="play-icon"><VideoPlay /></el-icon>
                  <p class="play-text">点击播放课程视频</p>
                </div>
                <div class="video-thumbnail" :style="{ backgroundImage: 'url(https://picsum.photos/id/26/800/450)' }"></div>
              </div>
              <div v-if="!canEmbed" class="video-placeholder" @click="openResourceInNewTab">
                <div class="video-overlay">
                  <el-icon class="play-icon"><Link /></el-icon>
                  <p class="play-text">当前资源不支持内嵌，点击前往外部学习</p>
                </div>
                <div class="video-thumbnail" :style="{ backgroundImage: 'url(https://picsum.photos/id/160/800/450)' }"></div>
              </div>

              <div class="video-controls">
                <div class="progress-info">
                  <span>{{ currentTime }} / {{ totalTime }}</span>
                  <span class="progress-percentage">{{ videoProgress }}%</span>
                </div>
                <el-progress 
                  :percentage="videoProgress" 
                  :stroke-width="8"
                  :color="progressColor"
                  :show-text="false"
                />
                <div class="control-buttons">
                  <el-button type="text" size="small" @click="previousVideo">
                    <el-icon><ArrowLeft /></el-icon> 上一节
                  </el-button>
                  <el-button type="text" size="small" @click="nextVideo">
                    下一节 <el-icon><ArrowRight /></el-icon>
                  </el-button>
                </div>
              </div>
            </div>
          </div>

          <!-- 课程详情 -->
          <div class="course-detail">
            <div class="course-header">
              <h2>{{ currentChapter.title }}</h2>
              <div class="chapter-tags">
                <el-tag type="primary" size="small">{{ courseInfo.category }}</el-tag>
                <el-tag type="success" size="small">核心技能模块</el-tag>
                <span class="chapter-order">第{{ currentChapter.order }}章</span>
              </div>
            </div>
            
            <div class="course-content">
              <p class="course-description">
                {{ currentChapter.description }}
              </p>
              
              <div class="learning-objectives">
                <h4><el-icon><Aim /></el-icon> 学习目标</h4>
                <ul>
                  <li v-for="(objective, index) in currentChapter.objectives" :key="index">
                    <el-icon><Check /></el-icon>
                    <span>{{ objective }}</span>
                  </li>
                </ul>
              </div>
            </div>

            <!-- 操作按钮 -->
            <div class="action-buttons">
              <el-button type="default" size="small" @click="addNote">
                <el-icon><Edit /></el-icon>
                添加笔记
              </el-button>
              <el-button type="default" size="small" @click="markImportant">
                <el-icon><Star /></el-icon>
                标记重点
              </el-button>
              <el-button type="default" size="small" @click="downloadMaterial">
                <el-icon><Download /></el-icon>
                下载课件
              </el-button>
              <div class="view-count">
                <el-icon><View /></el-icon>
                <span>{{ currentChapter.views }}人正在观看</span>
              </div>
            </div>

            <!-- 笔记区域 -->
            <div class="note-section" v-if="showNoteInput">
              <div class="note-header">
                <h4><el-icon><Notebook /></el-icon> 我的笔记</h4>
                <el-button type="text" @click="showNoteInput = false">
                  <el-icon><Close /></el-icon>
                </el-button>
              </div>
              <el-input
                v-model="userNote"
                type="textarea"
                :rows="3"
                placeholder="观看视频时，记录你的学习心得和疑问。笔记会自动保存..."
                @input="autoSaveNote"
              />
              <div class="note-actions">
                <el-button type="primary" size="small" @click="saveNote">
                  <el-icon><Check /></el-icon>
                  保存笔记
                </el-button>
                <el-button type="text" size="small" @click="clearNote">
                  清空
                </el-button>
              </div>
            </div>

            <!-- 标记内容 -->
            <div class="marked-content" v-if="markedPoints.length > 0">
              <h4><el-icon><Flag /></el-icon> 标记重点</h4>
              <div class="mark-list">
                <div v-for="(mark, index) in markedPoints" :key="index" class="mark-item">
                  <div class="mark-time">
                    <el-icon><Clock /></el-icon>
                    <span>{{ mark.time }}</span>
                  </div>
                  <p class="mark-text">{{ mark.content }}</p>
                </div>
              </div>
            </div>

            <!-- 相关学习资源 -->
            <div class="related-resources">
              <h4><el-icon><Link /></el-icon> 相关学习资源</h4>
              <div class="resource-list">
                <div 
                  v-for="resource in relatedResources" 
                  :key="resource.id"
                  class="resource-card"
                  @click="openResource(resource)"
                >
                  <div class="resource-icon">
                    <el-icon><Document /></el-icon>
                  </div>
                  <div class="resource-content">
                    <h5>{{ resource.title }}</h5>
                    <div class="resource-meta">
                      <span class="resource-type">{{ resource.type }}</span>
                      <span class="resource-duration">{{ resource.duration }}</span>
                    </div>
                  </div>
                  <el-icon><ArrowRight /></el-icon>
                </div>
              </div>
            </div>
          </div>
        </section>

        <!-- 右侧侧边栏 -->
        <aside class="right-sidebar">
          <!-- 课程章节 -->
          <div class="sidebar-card chapters-card">
            <div class="card-header">
              <h3><el-icon><Tickets /></el-icon> 课程章节</h3>
              <div class="progress-badge">
                <span>{{ completedChapters }}/{{ courseChapters.length }}</span>
              </div>
            </div>
            <div class="chapters-list">
              <div 
                v-for="chapter in courseChapters" 
                :key="chapter.id"
                class="chapter-item"
                :class="{ 
                  'active': chapter.id === currentChapter.id,
                  'completed': chapter.completed
                }"
                @click="switchChapter(chapter.id)"
              >
                <div class="chapter-info">
                  <div class="chapter-status">
                    <el-icon v-if="chapter.completed"><CircleCheck /></el-icon>
                    <el-icon v-else-if="chapter.id === currentChapter.id"><VideoPlay /></el-icon>
                    <el-icon v-else><Check /></el-icon>
                  </div>
                  <div class="chapter-details">
                    <h5>{{ chapter.title }}</h5>
                    <div class="chapter-meta">
                      <span class="chapter-duration">{{ chapter.duration }}</span>
                      <el-tag v-if="chapter.type" :type="getChapterTypeTag(chapter.type)" size="small">
                        {{ chapter.type }}
                      </el-tag>
                    </div>
                  </div>
                </div>
                <div class="chapter-progress" v-if="chapter.progress > 0">
                  <el-progress 
                    :percentage="chapter.progress" 
                    :stroke-width="4"
                    :color="getProgressColor(chapter.progress)"
                    :show-text="false"
                  />
                </div>
              </div>
            </div>
          </div>

          <!-- 学习工具 -->
          <div class="sidebar-card tools-card">
            <div class="card-header">
              <h3><el-icon><SetUp /></el-icon> 学习工具</h3>
            </div>
            <div class="tools-list">
              <div 
                v-for="tool in learningTools" 
                :key="tool.id"
                class="tool-item"
                @click="openTool(tool)"
              >
                <div class="tool-icon">
                  <el-icon>
                    <component :is="tool.icon" />
                  </el-icon>
                </div>
                <div class="tool-content">
                  <h5>{{ tool.name }}</h5>
                  <p class="tool-description">{{ tool.description }}</p>
                </div>
                <div class="tool-tag" v-if="tool.tag">
                  <el-tag size="small" :type="tool.tag.type">{{ tool.tag.text }}</el-tag>
                </div>
              </div>
            </div>
          </div>

          <!-- 学习进度 -->
          <div class="sidebar-card progress-card">
            <div class="card-header">
              <h3><el-icon><DataLine /></el-icon> 学习进度</h3>
            </div>
            <div class="progress-content">
              <div class="progress-item">
                <div class="progress-info">
                  <span class="progress-label">本次完成度</span>
                  <span class="progress-value">{{ currentChapter.progress }}%</span>
                </div>
                <el-progress 
                  :percentage="currentChapter.progress" 
                  :stroke-width="6"
                  :color="progressColor"
                />
              </div>
              <div class="progress-item">
                <div class="progress-info">
                  <span class="progress-label">整体课程进度</span>
                  <span class="progress-value">{{ overallProgress }}%</span>
                </div>
                <el-progress 
                  :percentage="overallProgress" 
                  :stroke-width="6"
                  :color="getProgressColor(overallProgress)"
                />
              </div>
              <div class="learning-tips">
                <h5><el-icon><Opportunity /></el-icon> 学习建议</h5>
                <p>建议先完成基础章节，再开启实战练习。提交交互原型的练习后，可获得老师点评。</p>
                <el-button 
                  type="primary" 
                  size="small" 
                  @click="findStudyPartner"
                  class="partner-btn"
                >
                  <el-icon><User /></el-icon>
                  寻找学习伙伴
                </el-button>
              </div>
            </div>
          </div>
        </aside>
      </main>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import learningResources from '../data/learningResources.json'
import { ElMessage } from 'element-plus'
import axios from 'axios'
// 修正图标导入 - 移除了不存在的 CircleCheckOutlined
import {
  ArrowLeft,
  StarFilled,
  VideoPlay,
  ArrowRight,
  Tickets,
  CircleCheck,
  SetUp,
  Opportunity,
  DataLine,
  User,
  Edit,
  Star,
  Download,
  View,
  Notebook,
  Close,
  Check,
  Flag,
  Clock,
  Link,
  Document,
  Aim,
  Box,
  Tools,
  Notebook as NotebookIcon
} from '@element-plus/icons-vue'

const router = useRouter()
const route = useRoute()

const getLearningTraceKey = () => `learning_trace_${userInfo.value.username}`

const saveLearningTrace = (event, meta = {}) => {
  try {
    const key = getLearningTraceKey()
    const old = JSON.parse(localStorage.getItem(key) || '[]')
    const next = [{ event, meta, time: Date.now() }, ...old].slice(0, 200)
    localStorage.setItem(key, JSON.stringify(next))
  } catch {}
}

let lastSyncAt = 0
const syncLearningProgress = async (event, meta = {}) => {
  saveLearningTrace(event, meta)

  const userId = Number(localStorage.getItem('userId') || 0)
  const planId = Number(learningTask.value?.planId)
  if (!userId || !planId) return

  const now = Date.now()
  if (now - lastSyncAt < 3000 && event !== 'complete') return
  lastSyncAt = now

  const progress = Math.max(1, Math.min(100, Math.round(overallProgress.value || videoProgress.value || 0)))
  const status = progress >= 100 || event === 'complete' ? 1 : 0

  try {
    await axios.get('http://127.0.0.1:8080/updateuserplan', {
      params: {
        id: planId,
        progress,
        status
      }
    })

    await axios.post('http://127.0.0.1:8080/api/learning/trace', {
      userId,
      planId,
      taskTitle: learningTask.value?.title || '',
      eventType: event,
      progress,
      status,
      resourceUrl: learningTask.value?.resourceUrl || '',
      meta: JSON.stringify(meta || {})
    })
  } catch (e) {
    console.warn('学习进度同步失败', e)
  }
}

// 用户信息 - 完全采用测评页面的逻辑
const userInfo = ref({
  username: localStorage.getItem('username') || '张明',
  avatar: localStorage.getItem('avatar') || 'https://picsum.photos/id/1005/40/40' // 默认头像
})

// 课程信息
const courseInfo = ref({
  title: '产品原型设计实战课程',
  category: '产品原型设计',
  students: 218,
  chapters: 6,
  hours: 4.5
})

// 当前学习任务（从首页任务跳转传入）
const learningTask = ref(null)
const externalResourceUrl = ref('')
const canEmbed = ref(true)

// B站视频相关
const bilibiliVideoId = 'BV19A1YBbEh9' // 默认B站视频ID
const bilibiliEmbedUrl = computed(() => {
  if (externalResourceUrl.value && canEmbed.value) {
    return externalResourceUrl.value
  }
  return `https://player.bilibili.com/player.html?bvid=${bilibiliVideoId}&page=1&high_quality=1&danmaku=0&autoplay=0`
})
const showThumbnail = ref(true) // 初始显示缩略图，点击后加载iframe

// 当前章节
const currentChapter = ref({
  id: 3,
  order: 3,
  title: 'Axure RP 9交互组件实战',
  description: '本节学习Axure RP交互组件的使用方法，包括按钮、下拉框、单选框、复选框等，掌握组件属性设置与交互逻辑配置，为信息层级设计打下基础。',
  objectives: [
    '掌握Axure RP基础组件使用方法',
    '理解交互逻辑配置原理',
    '能够独立完成简单交互原型设计',
    '为后续高级功能学习打下基础'
  ],
  duration: '48:42',
  views: 203,
  progress: 65
})

// 视频播放
const videoProgress = ref(20.7)
const currentTime = ref('10:09')
const totalTime = ref('48:42')
const isPlaying = ref(false)

// 笔记
const userNote = ref('')
const showNoteInput = ref(false)
const markedPoints = ref([
  { time: '12:06', content: '下载组件后建议通过笔记整理配置的顺序，后续快速完成实验练习。' },
  { time: '25:30', content: '注意交互组件的状态管理，这是原型设计的关键点。' }
])

// 相关资源
const relatedResources = ref([
  { id: 1, title: 'Spring Boot 快速入门', type: '官方指南', duration: '15分钟', url: 'https://spring.io/guides/gs/spring-boot/' },
  { id: 2, title: 'Vue 3 官方文档', type: '官方文档', duration: '30分钟', url: 'https://cn.vuejs.org/guide/introduction.html' },
  { id: 3, title: 'MyBatis 中文文档', type: '技术文档', duration: '20分钟', url: 'https://mybatis.org/mybatis-3/zh_CN/index.html' }
])

// 课程章节
const courseChapters = ref([
  { id: 1, title: '产品原型设计认知基础', duration: '25:15', progress: 100, completed: true, type: '基础' },
  { id: 2, title: 'Axure RP 9的基础操作', duration: '32:11', progress: 100, completed: true, type: '基础' },
  { id: 3, title: 'Axure RP 9交互组件实战', duration: '48:42', progress: 65, completed: false, type: '实战' },
  { id: 4, title: '动态面板与状态切换', duration: '29:15', progress: 0, completed: false, type: '实战' },
  { id: 5, title: '数据交互与页面跳转', duration: '35:11', progress: 0, completed: false, type: '实战' },
  { id: 6, title: '高交互效果实战', duration: '42:30', progress: 0, completed: false, type: '进阶' }
])

// 学习工具 - 使用组件方式
const learningTools = ref([
  { id: 1, name: 'Axure RP 9 安装包', icon: Box, description: '最新版本软件安装包', tag: null },
  { id: 2, name: '操作快捷键手册', icon: Tools, description: '在线使用指南', tag: null },
  { id: 3, name: 'Axure 快速手册', icon: NotebookIcon, description: 'PDF版学习资料', tag: { type: 'success', text: '免费看' } },
  { id: 4, name: '实战问题解答', icon: Opportunity, description: '在线即时响应', tag: { type: 'info', text: '在线' } }
])

// 计算属性
const completedChapters = computed(() => {
  return courseChapters.value.filter(chapter => chapter.completed).length
})

const overallProgress = computed(() => {
  const total = courseChapters.value.reduce((sum, chapter) => sum + chapter.progress, 0)
  return Math.round(total / courseChapters.value.length)
})

const progressColor = computed(() => {
  return 'linear-gradient(90deg, #1a2980 0%, #26d0ce 100%)'
})

// 导航方法
const goBack = () => {
  router.back()
}

const gotoDashboard = () => {
  router.push('/dashboard')
}

// B站视频相关方法
const loadBilibiliVideo = () => {
  showThumbnail.value = false
  ElMessage.info('正在加载B站视频...')
  syncLearningProgress('play', { resourceUrl: learningTask.value?.resourceUrl || '' })
  // 给iframe一些时间加载
  setTimeout(() => {
    ElMessage.success('视频加载完成，可以开始学习了！')
  }, 1000)
}

const onVideoLoad = () => {
  console.log('B站视频加载完成')
  // 这里可以添加视频加载完成后的逻辑
}

// 视频相关方法
const playVideo = () => {
  isPlaying.value = !isPlaying.value
  // 模拟视频播放
  if (isPlaying.value) {
    ElMessage.info('开始播放视频')
  }
}

const previousVideo = () => {
  const currentIndex = courseChapters.value.findIndex(ch => ch.id === currentChapter.value.id)
  if (currentIndex > 0) {
    switchChapter(courseChapters.value[currentIndex - 1].id)
  }
}

const nextVideo = () => {
  const currentIndex = courseChapters.value.findIndex(ch => ch.id === currentChapter.value.id)
  if (currentIndex < courseChapters.value.length - 1) {
    switchChapter(courseChapters.value[currentIndex + 1].id)
  }
}

// 章节切换
const switchChapter = (chapterId) => {
  const prevId = currentChapter.value.id
  const chapter = courseChapters.value.find(ch => ch.id === chapterId)
  if (chapter) {
    currentChapter.value = {
      ...chapter,
      title: `第${chapter.id}章: ${chapter.title}`,
      order: chapter.id,
      views: Math.floor(Math.random() * 200) + 100,
      progress: chapter.progress || 0
    }
    // 模拟视频进度
    videoProgress.value = chapter.progress
    ElMessage.success(`切换到：${chapter.title}`)
    syncLearningProgress('switch_chapter', { chapterId, title: chapter.title, progress: chapter.progress || 0 })

    // 如果是新章节，重新显示缩略图
    if (chapterId !== prevId) {
      showThumbnail.value = true
    }
  }
}

// 笔记相关方法
const addNote = () => {
  showNoteInput.value = true
}

const markImportant = () => {
  const newMark = {
    time: currentTime.value,
    content: userNote.value || '这里记录了重要的知识点'
  }
  markedPoints.value.unshift(newMark)
  ElMessage.success('已标记重点内容')
}

const downloadMaterial = () => {
  ElMessage.success('开始下载课件材料')
}

const autoSaveNote = () => {
  // 防抖自动保存
  clearTimeout(window.noteSaveTimer)
  window.noteSaveTimer = setTimeout(() => {
    if (userNote.value.trim()) {
      localStorage.setItem(`course_note_${currentChapter.value.id}`, userNote.value)
      console.log('笔记已自动保存')
    }
  }, 1000)
}

const saveNote = () => {
  if (userNote.value.trim()) {
    localStorage.setItem(`course_note_${currentChapter.value.id}`, userNote.value)
    ElMessage.success('笔记保存成功')
    showNoteInput.value = false
  } else {
    ElMessage.warning('请输入笔记内容')
  }
}

const clearNote = () => {
  userNote.value = ''
  localStorage.removeItem(`course_note_${currentChapter.value.id}`)
}

// 资源工具方法
const openResource = (resource) => {
  const url = resource?.url || learningTask.value?.resourceUrl
  if (!url) {
    ElMessage.warning('该资源暂无可跳转链接')
    return
  }
  syncLearningProgress('open_resource', { url, title: resource?.title || learningTask.value?.title || '' })
  window.open(url, '_blank')
}

const openTool = (tool) => {
  ElMessage.info(`打开工具：${tool.name}`)
}

const findStudyPartner = () => {
  ElMessage.info('正在为您匹配学习伙伴...')
}

// 工具方法
const getProgressColor = (percentage) => {
  if (percentage >= 80) return '#67c23a'
  if (percentage >= 50) return '#e6a23c'
  if (percentage >= 20) return '#409eff'
  return '#909399'
}

const getChapterTypeTag = (type) => {
  switch(type) {
    case '基础': return 'primary'
    case '实战': return 'success'
    case '进阶': return 'warning'
    default: return 'info'
  }
}

const toEmbeddableUrl = (url) => {
  if (!url) return ''
  if (url.includes('bilibili.com/video/')) {
    const match = url.match(/\/video\/(BV[0-9A-Za-z]+)/)
    if (match?.[1]) {
      return `https://player.bilibili.com/player.html?bvid=${match[1]}&page=1&high_quality=1&danmaku=0&autoplay=0`
    }
  }
  return ''
}

const fallbackResourceByTask = (task) => {
  const title = task?.title || ''
  const desc = task?.description || ''
  const text = `${title} ${desc}`
  const textLower = text.toLowerCase()

  if (textLower.includes('axure') || text.includes('原型')) {
    return { resourceUrl: 'https://www.bilibili.com/video/BV19A1YBbEh9/', resourceType: 'video' }
  }
  if (textLower.includes('python') || text.includes('爬虫') || text.includes('数据分析') || textLower.includes('flask') || textLower.includes('django')) {
    return { resourceUrl: 'https://docs.python.org/zh-cn/3/tutorial/', resourceType: 'article' }
  }
  if (textLower.includes('vue') || text.includes('前端') || text.includes('页面') || textLower.includes('vite') || textLower.includes('javascript')) {
    return { resourceUrl: 'https://cn.vuejs.org/guide/introduction.html', resourceType: 'article' }
  }
  if (textLower.includes('java') || textLower.includes('spring') || text.includes('后端') || text.includes('接口') || textLower.includes('springboot')) {
    return { resourceUrl: 'https://spring.io/guides/gs/spring-boot/', resourceType: 'article' }
  }
  if (textLower.includes('mybatis') || textLower.includes('sql') || textLower.includes('mysql') || text.includes('数据库') || textLower.includes('redis')) {
    return { resourceUrl: 'https://mybatis.org/mybatis-3/zh_CN/index.html', resourceType: 'article' }
  }
  return { resourceUrl: 'https://www.runoob.com/', resourceType: 'article' }
}

const inferTaskDomain = (task) => {
  const text = `${task?.title || ''} ${task?.description || ''}`.toLowerCase()
  if (text.includes('python') || text.includes('flask') || text.includes('django') || text.includes('爬虫') || text.includes('数据分析')) return 'python'
  if (text.includes('vue') || text.includes('vite') || text.includes('javascript') || text.includes('前端') || text.includes('页面')) return 'frontend'
  if (text.includes('java') || text.includes('spring') || text.includes('springboot') || text.includes('后端') || text.includes('接口')) return 'backend'
  if (text.includes('mybatis') || text.includes('mysql') || text.includes('sql') || text.includes('redis') || text.includes('数据库')) return 'database'
  if (text.includes('axure') || text.includes('原型')) return 'prototype'
  return 'general'
}

const buildDomainRelatedResources = (domain, primaryUrl, taskTitle) => {
  const keyword = String(taskTitle || '').trim()
  const keywordLower = keyword.toLowerCase()

  const excelMatches = (Array.isArray(learningResources) ? learningResources : [])
    .filter(r => r && r.url)
    .filter(r => {
      const hay = `${r.name || ''} ${r.type || ''} ${r.careers || ''} ${r.skills || ''} ${r.summary || ''}`.toLowerCase()
      if (!keywordLower) return true
      // 宽松匹配：任务标题命中资源的技能/简介/名称即可
      return hay.includes(keywordLower) || keywordLower.includes(String(r.name || '').toLowerCase())
    })
    .slice(0, 4)
    .map(r => ({
      title: r.name,
      type: r.type || '学习资源',
      duration: '推荐',
      url: r.url
    }))

  const map = {
    python: [
      { title: `${taskTitle}（当前任务资源）`, type: '学习资源', duration: '推荐阅读', url: primaryUrl },
      { title: 'Python 官方教程', type: '官方文档', duration: '入门-进阶', url: 'https://docs.python.org/zh-cn/3/tutorial/' },
      { title: 'Flask 官方文档', type: '官方文档', duration: '实战开发', url: 'https://flask.palletsprojects.com/' }
    ],
    frontend: [
      { title: `${taskTitle}（当前任务资源）`, type: '学习资源', duration: '推荐阅读', url: primaryUrl },
      { title: 'Vue 3 官方文档', type: '官方文档', duration: '基础-进阶', url: 'https://cn.vuejs.org/guide/introduction.html' },
      { title: 'Vite 官方文档', type: '官方文档', duration: '工程化', url: 'https://cn.vite.dev/guide/' }
    ],
    backend: [
      { title: `${taskTitle}（当前任务资源）`, type: '学习资源', duration: '推荐阅读', url: primaryUrl },
      { title: 'Spring Boot 官方指南', type: '官方文档', duration: '快速入门', url: 'https://spring.io/guides/gs/spring-boot/' },
      { title: 'Spring MVC 参考文档', type: '官方文档', duration: 'Web开发', url: 'https://docs.spring.io/spring-framework/reference/web/webmvc.html' }
    ],
    database: [
      { title: `${taskTitle}（当前任务资源）`, type: '学习资源', duration: '推荐阅读', url: primaryUrl },
      { title: 'MyBatis 中文文档', type: '官方文档', duration: '配置与映射', url: 'https://mybatis.org/mybatis-3/zh_CN/index.html' },
      { title: 'MySQL 教程', type: '技术文档', duration: 'SQL实践', url: 'https://www.runoob.com/mysql/mysql-tutorial.html' }
    ],
    prototype: [
      { title: `${taskTitle}（当前任务资源）`, type: '学习资源', duration: '推荐观看', url: primaryUrl },
      { title: 'Axure 交互实战', type: '视频教程', duration: '实战', url: 'https://www.bilibili.com/video/BV19A1YBbEh9/' }
    ],
    general: [
      { title: `${taskTitle}（当前任务资源）`, type: '学习资源', duration: '推荐阅读', url: primaryUrl }
    ]
  }

  const list = map[domain] || map.general
  const merged = [
    ...list,
    ...excelMatches
  ]
  return merged
    .filter(item => item && item.url)
    .filter((item, idx, arr) => arr.findIndex(x => x.url === item.url) === idx)
    .map((item, idx) => ({ id: idx + 1, ...item }))
}

const syncPageByTask = (task, domain) => {
  const categoryMap = {
    python: 'Python开发',
    frontend: '前端开发',
    backend: '后端开发',
    database: '数据库开发',
    prototype: '产品原型设计',
    general: '综合学习'
  }

  const chapterTemplateMap = {
    python: [
      { id: 1, title: 'Python 基础语法与环境配置', duration: '22:10', progress: 100, completed: true, type: '基础' },
      { id: 2, title: '数据结构与函数实战', duration: '28:40', progress: 70, completed: false, type: '实战' },
      { id: 3, title: '项目练习：脚本自动化', duration: '31:20', progress: 20, completed: false, type: '进阶' }
    ],
    frontend: [
      { id: 1, title: 'Vue 组件与响应式基础', duration: '24:30', progress: 100, completed: true, type: '基础' },
      { id: 2, title: '路由与状态管理', duration: '30:15', progress: 55, completed: false, type: '实战' },
      { id: 3, title: '页面工程化与构建优化', duration: '26:40', progress: 10, completed: false, type: '进阶' }
    ],
    backend: [
      { id: 1, title: 'Spring Boot 项目初始化', duration: '20:45', progress: 100, completed: true, type: '基础' },
      { id: 2, title: 'Controller 与 Service 分层开发', duration: '33:10', progress: 65, completed: false, type: '实战' },
      { id: 3, title: '接口联调与异常处理', duration: '29:20', progress: 15, completed: false, type: '进阶' }
    ],
    database: [
      { id: 1, title: 'MySQL 与 MyBatis 快速入门', duration: '23:20', progress: 100, completed: true, type: '基础' },
      { id: 2, title: 'Mapper 映射与动态 SQL', duration: '31:30', progress: 60, completed: false, type: '实战' },
      { id: 3, title: '性能优化与索引实战', duration: '27:45', progress: 25, completed: false, type: '进阶' }
    ],
    prototype: [
      { id: 1, title: '产品原型设计认知基础', duration: '25:15', progress: 100, completed: true, type: '基础' },
      { id: 2, title: 'Axure RP 9的基础操作', duration: '32:11', progress: 100, completed: true, type: '基础' },
      { id: 3, title: 'Axure RP 9交互组件实战', duration: '48:42', progress: 65, completed: false, type: '实战' }
    ],
    general: [
      { id: 1, title: '学习目标拆解与路径规划', duration: '18:30', progress: 100, completed: true, type: '基础' },
      { id: 2, title: '任务执行与成果记录', duration: '24:10', progress: 50, completed: false, type: '实战' },
      { id: 3, title: '阶段复盘与优化', duration: '19:20', progress: 10, completed: false, type: '进阶' }
    ]
  }

  const objectivesMap = {
    python: ['掌握 Python 核心语法与函数封装', '完成一个数据处理小练习', '理解脚本自动化基本流程', '输出可复用代码片段'],
    frontend: ['掌握 Vue 组件化开发模式', '理解路由与状态协作机制', '完成页面功能联调', '优化前端构建与加载体验'],
    backend: ['掌握接口分层与请求流程', '完成核心业务接口开发', '理解异常处理与返回规范', '保证前后端联调可用'],
    database: ['掌握 SQL 查询与更新语句', '理解 MyBatis 映射配置', '完成典型 CRUD 场景', '掌握索引与慢查询优化思路'],
    prototype: ['掌握 Axure 组件与交互配置', '完成页面结构与流程设计', '实现关键交互效果', '输出可演示原型成果'],
    general: ['明确阶段学习目标', '拆解任务并执行', '记录学习过程与问题', '形成阶段复盘结果']
  }

  const selectedChapters = chapterTemplateMap[domain] || chapterTemplateMap.general
  courseChapters.value = selectedChapters

  const activeChapter = selectedChapters.find(ch => !ch.completed) || selectedChapters[0]

  courseInfo.value = {
    ...courseInfo.value,
    title: task?.title || '学习课程',
    category: categoryMap[domain] || '综合学习',
    chapters: selectedChapters.length,
    hours: (selectedChapters.reduce((acc, ch) => acc + Number((ch.duration || '0:0').split(':')[0]), 0) / 60).toFixed(1)
  }

  currentChapter.value = {
    ...currentChapter.value,
    id: activeChapter.id,
    order: activeChapter.id,
    title: task?.title || activeChapter.title,
    duration: activeChapter.duration,
    progress: activeChapter.progress,
    description: task?.description || `${activeChapter.title}，围绕当前学习任务进行分步实践。`,
    objectives: objectivesMap[domain] || objectivesMap.general
  }

  videoProgress.value = activeChapter.progress || 0
}

const inferResourceTypeByUrl = (url = '') => {
  if (url.includes('bilibili.com')) return 'video'
  return 'article'
}

const loadCurrentTask = () => {
  const fromQuery = {
    id: route.query.taskId,
    title: route.query.title,
    planId: route.query.planId,
    resourceUrl: route.query.resourceUrl,
    resourceType: route.query.resourceType
  }

  const hasQueryTask = Boolean(fromQuery.id || fromQuery.title || fromQuery.resourceUrl)

  const cacheKey = `current_learning_task_${userInfo.value.username}`
  const cached = JSON.parse(localStorage.getItem(cacheKey) || 'null')
  const task = hasQueryTask ? fromQuery : cached

  if (task && task.title) {
    const fallback = fallbackResourceByTask(task)
    const resolvedResourceUrl = fallback.resourceUrl
    const finalType = fallback.resourceType

    learningTask.value = { ...task, resourceUrl: resolvedResourceUrl, resourceType: finalType }

    const domain = inferTaskDomain(learningTask.value)
    syncPageByTask(learningTask.value, domain)

    // 回写缓存，保证后续进入继续学习页仍一致
    localStorage.setItem(cacheKey, JSON.stringify(learningTask.value))

    // 相关资源与任务领域严格对齐
    relatedResources.value = buildDomainRelatedResources(domain, resolvedResourceUrl, task.title)

    const emb = toEmbeddableUrl(resolvedResourceUrl)
    if (emb) {
      externalResourceUrl.value = emb
      canEmbed.value = true
    } else {
      canEmbed.value = false
      externalResourceUrl.value = ''
    }
  }
}

const openResourceInNewTab = () => {
  const url = learningTask.value?.resourceUrl
  if (!url) {
    ElMessage.warning('当前任务未配置学习资源链接')
    return
  }
  syncLearningProgress('open_primary_resource', { url, title: learningTask.value?.title || '' })
  window.open(url, '_blank')
}

// 初始化
onMounted(() => {
  loadCurrentTask()
  syncLearningProgress('enter_task', { taskTitle: learningTask.value?.title || '' })
  // 恢复笔记
  const savedNote = localStorage.getItem(`course_note_${currentChapter.value.id}`)
  if (savedNote) {
    userNote.value = savedNote
  }
})
</script>

<style scoped>
.learning-page {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  background: linear-gradient(135deg, #f8fafc 0%, #e8f4ff 100%);
}

/* 简化头部样式 */
.learning-header {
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
  position: relative;
}

/* 左侧区域 */
.header-left {
  display: flex;
  align-items: center;
  gap: 16px;
}

/* 返回按钮 */
.back-btn {
  width: 40px;
  height: 40px;
  padding: 0;
  border: none;
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  color: white !important;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  box-shadow: 0 4px 12px rgba(26, 41, 128, 0.15);
  flex-shrink: 0;
}

.back-btn:hover {
  transform: translateX(-2px) scale(1.05);
  box-shadow: 0 6px 20px rgba(26, 41, 128, 0.25);
}

.back-btn:active {
  transform: translateX(0) scale(0.98);
}

.back-btn .el-icon {
  font-size: 18px;
  font-weight: bold;
}

/* Logo区域 */
.logo-section {
  display: flex;
  align-items: center;
  gap: 12px;
  padding-left: 8px;
  border-left: 1px solid rgba(26, 41, 128, 0.1);
}

.logo-icon {
  color: #1a2980;
  font-size: 28px;
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
  filter: drop-shadow(0 2px 4px rgba(26, 41, 128, 0.2));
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

/* 右侧用户信息 */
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

/* 学习中心主容器 */
.learning-container {
  flex: 1;
  max-width: 1400px;
  margin: 0 auto;
  width: 100%;
  padding: 0 20px 40px;
}

/* 页面头部 */
.page-header {
  margin: 30px 0;
  text-align: center;
}

.page-header h1 {
  font-size: 32px;
  font-weight: 800;
  margin-bottom: 12px;
  color: #1a2980;
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.header-stats {
  display: flex;
  justify-content: center;
  gap: 40px;
}

.stat-item {
  display: flex;
  flex-direction: column;
  align-items: center;
}

.stat-number {
  font-size: 28px;
  font-weight: 700;
  color: #1a2980;
  margin-bottom: 4px;
}

.stat-label {
  font-size: 14px;
  color: #666;
}

/* 主体内容布局 */
.main-content {
  display: flex;
  gap: 24px;
  margin-bottom: 40px;
}

.left-section {
  flex: 3;
}

.right-sidebar {
  flex: 1;
  min-width: 300px;
}

/* 视频播放区域 */
.video-section {
  margin-bottom: 24px;
}

.video-player {
  background: white;
  border-radius: 16px;
  overflow: hidden;
  box-shadow: 0 8px 32px rgba(26, 41, 128, 0.08);
}

/* B站视频容器 */
.video-container {
  position: relative;
  width: 100%;
  height: 450px;
  background: #000;
}

.video-container iframe {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
}

.video-placeholder {
  position: relative;
  height: 450px;
  cursor: pointer;
  overflow: hidden;
}

.video-thumbnail {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background-size: cover;
  background-position: center;
  transition: transform 0.3s;
}

.video-placeholder:hover .video-thumbnail {
  transform: scale(1.05);
}

.video-overlay {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(26, 41, 128, 0.3);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: white;
  z-index: 1;
}

.play-icon {
  font-size: 60px;
  margin-bottom: 16px;
  filter: drop-shadow(0 4px 8px rgba(0, 0, 0, 0.3));
}

.play-text {
  font-size: 18px;
  font-weight: 500;
  text-shadow: 0 2px 4px rgba(0, 0, 0, 0.3);
}

.video-controls {
  padding: 20px;
  background: white;
}

.progress-info {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
  font-size: 14px;
  color: #666;
}

.progress-percentage {
  font-weight: 600;
  color: #1a2980;
}

:deep(.el-progress-bar__outer) {
  border-radius: 10px;
  background-color: rgba(26, 41, 128, 0.08);
}

:deep(.el-progress-bar__inner) {
  border-radius: 10px;
}

.control-buttons {
  display: flex;
  justify-content: space-between;
  margin-top: 16px;
}

.control-buttons .el-button {
  color: #1a2980;
  font-weight: 500;
}

/* 课程详情 */
.course-detail {
  background: white;
  border-radius: 16px;
  padding: 30px;
  box-shadow: 0 8px 32px rgba(26, 41, 128, 0.08);
}

.course-header {
  margin-bottom: 24px;
  padding-bottom: 20px;
  border-bottom: 1px solid rgba(26, 41, 128, 0.1);
}

.course-header h2 {
  font-size: 24px;
  font-weight: 700;
  color: #1a2980;
  margin-bottom: 12px;
}

.chapter-tags {
  display: flex;
  align-items: center;
  gap: 12px;
}

.chapter-order {
  font-size: 14px;
  color: #666;
  font-weight: 500;
}

.course-content {
  margin-bottom: 24px;
}

.course-description {
  font-size: 16px;
  line-height: 1.6;
  color: #666;
  margin-bottom: 20px;
}

.learning-objectives h4 {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
  font-weight: 600;
  color: #1a2980;
  margin-bottom: 12px;
}

.learning-objectives ul {
  list-style: none;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.learning-objectives li {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  font-size: 14px;
  color: #666;
}

.learning-objectives .el-icon {
  color: #26d0ce;
  margin-top: 2px;
  flex-shrink: 0;
}

/* 操作按钮 */
.action-buttons {
  display: flex;
  gap: 12px;
  margin-bottom: 24px;
  padding: 20px;
  background: rgba(26, 41, 128, 0.03);
  border-radius: 12px;
  border: 1px solid rgba(26, 41, 128, 0.1);
}

.action-buttons .el-button {
  flex-shrink: 0;
}

.view-count {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 6px;
  color: #666;
  font-size: 14px;
}

.view-count .el-icon {
  color: #1a2980;
}

/* 笔记区域 */
.note-section {
  margin-bottom: 24px;
  padding: 20px;
  background: rgba(26, 41, 128, 0.02);
  border-radius: 12px;
  border: 1px solid rgba(26, 41, 128, 0.1);
}

.note-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.note-header h4 {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
  font-weight: 600;
  color: #1a2980;
  margin: 0;
}

.note-header .el-icon {
  color: #26d0ce;
}

.note-actions {
  display: flex;
  gap: 12px;
  margin-top: 12px;
}

/* 标记内容 */
.marked-content {
  margin-bottom: 24px;
}

.marked-content h4 {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
  font-weight: 600;
  color: #1a2980;
  margin-bottom: 16px;
}

.marked-content .el-icon {
  color: #e6a23c;
}

.mark-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.mark-item {
  padding: 16px;
  background: white;
  border-radius: 12px;
  border: 1px solid rgba(230, 162, 60, 0.2);
  box-shadow: 0 2px 8px rgba(230, 162, 60, 0.1);
}

.mark-time {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 14px;
  font-weight: 600;
  color: #e6a23c;
  margin-bottom: 8px;
}

.mark-text {
  font-size: 14px;
  line-height: 1.5;
  color: #666;
  margin: 0;
}

/* 相关学习资源 */
.related-resources {
  margin-bottom: 24px;
}

.related-resources h4 {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
  font-weight: 600;
  color: #1a2980;
  margin-bottom: 16px;
}

.related-resources .el-icon {
  color: #67c23a;
}

.resource-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.resource-card {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 16px;
  background: white;
  border-radius: 12px;
  border: 1px solid rgba(26, 41, 128, 0.1);
  cursor: pointer;
  transition: all 0.3s;
}

.resource-card:hover {
  transform: translateX(4px);
  box-shadow: 0 4px 16px rgba(26, 41, 128, 0.1);
  border-color: #1a2980;
}

.resource-icon {
  width: 40px;
  height: 40px;
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.resource-icon .el-icon {
  color: white;
  font-size: 20px;
}

.resource-content {
  flex: 1;
}

.resource-content h5 {
  font-size: 14px;
  font-weight: 600;
  color: #1a2980;
  margin-bottom: 4px;
}

.resource-meta {
  display: flex;
  gap: 12px;
  font-size: 12px;
  color: #666;
}

.resource-type {
  background: rgba(26, 41, 128, 0.08);
  padding: 2px 8px;
  border-radius: 4px;
}

/* 侧边栏卡片通用样式 */
.sidebar-card {
  background: white;
  border-radius: 16px;
  padding: 20px;
  margin-bottom: 24px;
  box-shadow: 0 8px 32px rgba(26, 41, 128, 0.08);
  border: 1px solid rgba(26, 41, 128, 0.05);
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  padding-bottom: 16px;
  border-bottom: 1px solid rgba(26, 41, 128, 0.1);
}

.card-header h3 {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
  font-weight: 700;
  color: #1a2980;
  margin: 0;
}

.card-header .el-icon {
  color: #1a2980;
}

.progress-badge {
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  color: white;
  padding: 4px 12px;
  border-radius: 12px;
  font-size: 12px;
  font-weight: 600;
}

.tips-count {
  font-size: 12px;
  color: rgba(26, 41, 128, 0.6);
  font-weight: 500;
}

.card-content {
  padding: 16px 20px;
}

/* 章节列表样式 */
.chapters-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.chapter-item {
  padding: 16px;
  border-radius: 12px;
  border: 1px solid rgba(26, 41, 128, 0.1);
  cursor: pointer;
  transition: all 0.3s;
}

.chapter-item:hover {
  border-color: #1a2980;
  box-shadow: 0 4px 12px rgba(26, 41, 128, 0.1);
}

.chapter-item.active {
  border-color: #1a2980;
  background: rgba(26, 41, 128, 0.03);
  box-shadow: 0 4px 16px rgba(26, 41, 128, 0.08);
}

.chapter-item.completed {
  border-color: rgba(102, 194, 58, 0.3);
  background: rgba(102, 194, 58, 0.02);
}

.chapter-info {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  margin-bottom: 12px;
}

.chapter-status {
  flex-shrink: 0;
  margin-top: 2px;
}

.chapter-item.active .chapter-status .el-icon {
  color: #1a2980;
}

.chapter-item.completed .chapter-status .el-icon {
  color: #67c23a;
}

.chapter-details {
  flex: 1;
}

.chapter-details h5 {
  font-size: 14px;
  font-weight: 600;
  color: #1a2980;
  margin-bottom: 6px;
  line-height: 1.4;
}

.chapter-meta {
  display: flex;
  align-items: center;
  gap: 8px;
}

.chapter-duration {
  font-size: 12px;
  color: #666;
}

/* 学习工具 */
.tools-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.tool-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px;
  border-radius: 12px;
  border: 1px solid rgba(26, 41, 128, 0.1);
  cursor: pointer;
  transition: all 0.3s;
}

.tool-item:hover {
  transform: translateX(4px);
  border-color: #1a2980;
  box-shadow: 0 4px 12px rgba(26, 41, 128, 0.1);
}

.tool-icon {
  width: 40px;
  height: 40px;
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.tool-icon .el-icon {
  color: white;
  font-size: 20px;
}

.tool-content {
  flex: 1;
}

.tool-content h5 {
  font-size: 14px;
  font-weight: 600;
  color: #1a2980;
  margin-bottom: 4px;
}

.tool-description {
  font-size: 12px;
  color: #666;
  margin: 0;
}

.tool-tag {
  flex-shrink: 0;
}

/* 学习进度 */
.progress-content {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.progress-item {
  margin-bottom: 4px;
}

.progress-info {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.progress-label {
  font-size: 14px;
  color: #666;
}

.progress-value {
  font-size: 16px;
  font-weight: 700;
  color: #1a2980;
}

.learning-tips {
  margin-top: 16px;
  padding: 16px;
  background: rgba(26, 41, 128, 0.03);
  border-radius: 12px;
  border: 1px solid rgba(26, 41, 128, 0.1);
}

.learning-tips h5 {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  font-weight: 600;
  color: #1a2980;
  margin-bottom: 8px;
}

.learning-tips h5 .el-icon {
  color: #e6a23c;
}

.learning-tips p {
  font-size: 13px;
  line-height: 1.5;
  color: #666;
  margin-bottom: 12px;
}

.partner-btn {
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  border: none;
}

/* 响应式设计 */
@media (max-width: 1024px) {
  .main-content {
    flex-direction: column;
  }
  
  .right-sidebar {
    width: 100%;
  }
  
  .video-container,
  .video-placeholder {
    height: 400px;
  }
}

@media (max-width: 768px) {
  .learning-container {
    padding: 0 16px 30px;
  }
  
  .page-header h1 {
    font-size: 24px;
  }
  
  .video-container,
  .video-placeholder {
    height: 300px;
  }
  
  .header-stats {
    gap: 24px;
  }
  
  .stat-number {
    font-size: 22px;
  }
  
  .action-buttons {
    flex-wrap: wrap;
  }
  
  .view-count {
    margin-left: 0;
    width: 100%;
    justify-content: center;
    margin-top: 12px;
  }
}

@media (max-width: 480px) {
  .header-content {
    padding: 0 12px;
  }
  
  .logo-text-group {
    display: none;
  }
  
  .logo-section {
    border-left: none;
    padding-left: 0;
  }
  
  .user-info {
    padding: 6px 12px;
  }
  
  .username {
    font-size: 13px;
  }
  
  .video-container,
  .video-placeholder {
    height: 250px;
  }
  
  .play-icon {
    font-size: 40px;
  }
  
  .play-text {
    font-size: 14px;
  }
}
</style>