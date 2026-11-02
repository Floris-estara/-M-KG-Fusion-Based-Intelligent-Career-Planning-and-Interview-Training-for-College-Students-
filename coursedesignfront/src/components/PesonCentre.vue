<template>
  <div class="person-centre-page">
    <!-- 顶部导航栏 -->
    <header class="person-header">
      <div class="header-content">
        <div class="left-section">
          <el-button 
            icon="ArrowLeft" 
            circle 
            class="back-btn"
            @click="goBack"
          >
            <el-icon><ArrowLeft /></el-icon>
          </el-button>
          <div class="logo-section">
            <el-icon size="24" color="#1a2980">
              <MagicStick />
            </el-icon>
            <div>
              <h1 class="logo-text">CogMirror</h1>
              <p class="logo-subtitle">个人中心</p>
            </div>
          </div>
        </div>

        <div class="action-buttons">
          <el-tooltip content="上传简历并生成画像" placement="bottom">
            <el-button
              type="success"
              plain
              @click="goResumePortrait"
              class="resume-btn"
            >
              <el-icon><DocumentChecked /></el-icon>
              简历建像
            </el-button>
          </el-tooltip>
          <el-tooltip content="基本信息与画像" placement="bottom">
            <el-button
              type="warning"
              plain
              @click="openBasicInfoDialog"
              class="portrait-btn"
            >
              <el-icon><Document /></el-icon>
              基本信息与画像
            </el-button>
          </el-tooltip>
          <el-tooltip content="编辑资料" placement="bottom">
            <el-button 
              type="primary" 
              plain 
              @click="editProfile"
              class="edit-btn"
            >
              <el-icon><Edit /></el-icon>
              编辑资料
            </el-button>
          </el-tooltip>
          <el-tooltip content="刷新" placement="bottom">
            <el-button 
              type="primary" 
              plain 
              @click="refreshData"
              :loading="loading"
              class="refresh-btn"
            >
              <el-icon><Refresh /></el-icon>
              刷新
            </el-button>
          </el-tooltip>
        </div>
      </div>
    </header>

    <!-- 主要内容区域 -->
    <main class="person-main" v-loading="loading">
      <div class="content-wrapper">
        <!-- 左侧个人信息卡片 -->
        <div class="left-column">
          <!-- 基础信息卡片 -->
          <el-card class="basic-info-card" shadow="hover">
            <div class="user-avatar-section">
              <el-avatar :size="120" :src="getAvatarUrl(userinfo?.avatar)" class="user-avatar">
                <span class="avatar-fallback">{{ getInitials(userinfo?.username) }}</span>
              </el-avatar>
              <div class="avatar-badge">
                <el-icon><UserFilled /></el-icon>
              </div>
              <div class="user-status">
                <el-tag type="success" effect="plain">
                  <el-icon><CircleCheck /></el-icon>
                  已认证
                </el-tag>
              </div>
            </div>
            
            <div class="user-basic-info">
              <h2 class="user-name">{{ userinfo?.username || '未设置用户名' }}</h2>
              <p class="user-id">ID: {{ userinfo?.user_id }}</p>
              
              <div class="info-grid">
                <div class="info-item">
                  <div class="info-label">
                    <el-icon><Message /></el-icon>
                    邮箱
                  </div>
                  <div class="info-value">{{ userinfo?.email || '未设置' }}</div>
                </div>
                
                <div class="info-item">
                  <div class="info-label">
                    <el-icon><Calendar /></el-icon>
                    年龄
                  </div>
                  <div class="info-value">{{ userinfo?.age || '未设置' }}</div>
                </div>
                
                <div class="info-item">
                  <div class="info-label">
                    <el-icon><User /></el-icon>
                    角色类型
                  </div>
                  <div class="info-value">{{ userinfo?.detail?.role_type || '普通用户' }}</div>
                </div>
                
                <div class="info-item">
                  <div class="info-label">
                    <el-icon><Clock /></el-icon>
                    注册时间
                  </div>
                  <div class="info-value">{{ formatDate(userinfo?.created_at) }}</div>
                </div>
              </div>
            </div>
          </el-card>

          <!-- 账户安全卡片 -->
          <el-card class="security-card" shadow="hover">
            <template #header>
              <h3 class="card-title">
                <el-icon><Lock /></el-icon>
                账户安全
              </h3>
            </template>
            
            <div class="security-list">
              <div class="security-item">
                <div class="security-info">
                  <div class="security-icon">
                    <el-icon><Key /></el-icon>
                  </div>
                  <div>
                    <h4>密码安全</h4>
                    <p>上次修改时间：3个月前</p>
                  </div>
                </div>
                <el-button type="text" @click="changePassword">修改密码</el-button>
              </div>
              
              <div class="security-item">
                <div class="security-info">
                  <div class="security-icon">
                    <el-icon><Message /></el-icon>
                  </div>
                  <div>
                    <h4>邮箱绑定</h4>
                    <p>{{ userinfo?.email || '未绑定' }}</p>
                  </div>
                </div>
                <el-button type="text" @click="changeEmail">修改邮箱</el-button>
              </div>
              
              <div class="security-item">
                <div class="security-info">
                  <div class="security-icon">
                    <el-icon><Bell /></el-icon>
                  </div>
                  <div>
                    <h4>通知设置</h4>
                    <p>学习提醒、系统通知</p>
                  </div>
                </div>
                <el-button type="text" @click="openSettings">设置</el-button>
              </div>
            </div>
          </el-card>
        </div>

        <!-- 右侧详细信息 -->
        <div class="right-column">
          <!-- 与个人画像页同步：求职意向与初步画像摘要 -->
          <el-card v-if="portraitIntakeDisplay" class="portrait-intake-card" shadow="hover">
            <template #header>
              <div class="card-header">
                <h3 class="card-title">
                  <el-icon><Reading /></el-icon>
                  求职意向与画像
                </h3>
                <el-button type="primary" link @click="goResumePortrait">
                  去个人能力画像
                </el-button>
              </div>
            </template>
            <div class="portrait-intake-body">
              <div class="portrait-intake-grid">
                <div class="portrait-field">
                  <span class="pf-label">目标职业</span>
                  <span class="pf-value">{{ portraitIntakeDisplay.targetCareer }}</span>
                </div>
                <div class="portrait-field">
                  <span class="pf-label">意向城市</span>
                  <span class="pf-value">{{ portraitIntakeDisplay.targetCity }}</span>
                </div>
                <div class="portrait-field">
                  <span class="pf-label">专业</span>
                  <span class="pf-value">{{ portraitIntakeDisplay.major }}</span>
                </div>
                <div class="portrait-field">
                  <span class="pf-label">学历意向</span>
                  <span class="pf-value">{{ portraitIntakeDisplay.education }}</span>
                </div>
                <div class="portrait-field portrait-field-wide">
                  <span class="pf-label">技能标签</span>
                  <span class="pf-value">{{ portraitIntakeDisplay.userSkills }}</span>
                </div>
                <div v-if="portraitIntakeDisplay.weeklyHours != null" class="portrait-field">
                  <span class="pf-label">每周投入(小时)</span>
                  <span class="pf-value">{{ portraitIntakeDisplay.weeklyHours }}</span>
                </div>
                <div v-if="portraitIntakeDisplay.abilityScore != null" class="portrait-field">
                  <span class="pf-label">能力综合分</span>
                  <span class="pf-value">{{ portraitIntakeDisplay.abilityScore }}</span>
                </div>
              </div>
              <p v-if="portraitIntakeDisplay.summaryLine" class="portrait-summary-line">
                {{ portraitIntakeDisplay.summaryLine }}
              </p>
            </div>
          </el-card>

          <!-- 教育背景卡片 -->
          <el-card class="education-card" shadow="hover">
            <template #header>
              <div class="card-header">
                <h3 class="card-title">
                  <el-icon><School /></el-icon>
                  教育背景
                </h3>
                <el-button type="text" @click="editEducation" :icon="Edit">
                  编辑
                </el-button>
              </div>
            </template>
            
            <div class="education-content" v-if="userinfo?.detail?.education_background">
              <div class="education-item" v-for="(edu, index) in parseEducation()" :key="index">
                <div class="education-header">
                  <div class="education-degree">
                    <el-icon><Trophy /></el-icon>
                    {{ edu.degree }}
                  </div>
                  <el-tag type="success" size="small">已毕业</el-tag>
                </div>
                <div class="education-details">
                  <div class="education-school">
                    <el-icon><OfficeBuilding /></el-icon>
                    {{ edu.school }}
                  </div>
                  <div class="education-major">
                    <el-icon><Collection /></el-icon>
                    专业：{{ edu.major }}
                  </div>
                  <div class="education-time">
                    <el-icon><Calendar /></el-icon>
                    毕业时间：{{ edu.graduation_date }}
                  </div>
                </div>
              </div>
            </div>
            
            <div class="empty-state" v-else>
              <el-icon><School /></el-icon>
              <p>暂无教育背景信息</p>
              <el-button type="text" @click="editEducation">添加教育背景</el-button>
            </div>
          </el-card>

          <!-- 实习经历卡片 -->
          <el-card class="experience-card" shadow="hover">
            <template #header>
              <div class="card-header">
                <h3 class="card-title">
                  <el-icon><Briefcase /></el-icon>
                  实习经历
                </h3>
                <el-button type="text" @click="editExperience" :icon="Edit">
                  编辑
                </el-button>
              </div>
            </template>
            
            <div class="experience-content" v-if="userinfo?.detail?.internship_experience">
              <div class="experience-item">
                <div class="experience-header">
                  <div class="experience-title">
                    <el-icon><OfficeBuilding /></el-icon>
                    {{ parseExperience().company }}
                  </div>
                  <div class="experience-time">
                    <el-icon><Clock /></el-icon>
                    {{ parseExperience().time_period }}
                  </div>
                </div>
                <div class="experience-position">
                  <el-tag type="primary" size="small">
                    <el-icon><User /></el-icon>
                    {{ parseExperience().position }}
                  </el-tag>
                </div>
                <div class="experience-desc">
                  <p>{{ parseExperience().description }}</p>
                </div>
              </div>
            </div>
            
            <div class="empty-state" v-else>
              <el-icon><Briefcase /></el-icon>
              <p>暂无实习经历信息</p>
              <el-button link @click="editExperience">添加实习经历</el-button>
            </div>
          </el-card>

          <!-- 专业技能与偏好卡片 -->
          <div class="skills-preference-grid">
            <!-- 专业技能 -->
            <el-card class="skills-card" shadow="hover">
              <template #header>
                <div class="card-header">
                  <h3 class="card-title">
                    <el-icon><Trophy /></el-icon>
                    专业技能认证
                  </h3>
                </div>
              </template>
              
              <div class="skills-content" v-if="userinfo?.detail?.professional_cert">
                <div class="skill-item">
                  <div class="skill-badge">
                    <el-icon><Aim /></el-icon>
                  </div>
                  <div class="skill-info">
                    <h4>{{ userinfo.detail.professional_cert }}</h4>
                    <p>认证机构：中国人力资源发展协会</p>
                    <div class="skill-meta">
                      <el-tag size="small" type="primary">初级认证</el-tag>
                      <span class="cert-date">2023年获得</span>
                    </div>
                  </div>
                </div>
              </div>
              
              <div class="empty-state" v-else>
                <el-icon><Trophy /></el-icon>
                <p>暂无专业技能认证</p>
                <el-button type="text" @click="addCertification">添加认证</el-button>
              </div>
            </el-card>

            <!-- 行业偏好 -->
            <el-card class="preference-card" shadow="hover">
              <template #header>
                <div class="card-header">
                  <h3 class="card-title">
                    <el-icon><Star /></el-icon>
                    行业偏好
                  </h3>
                </div>
              </template>
              
              <div class="preference-content" v-if="userinfo?.detail?.industry_preference">
                <div class="preference-tags">
                  <el-tag 
                    v-for="(industry, index) in parseIndustries()" 
                    :key="index"
                    type="primary"
                    effect="plain"
                    class="industry-tag"
                  >
                    <el-icon><Location /></el-icon>
                    {{ industry }}
                  </el-tag>
                </div>
                <p class="preference-desc">
                  根据你的教育背景和实习经历，我们推荐你关注这些行业的发展机会
                </p>
              </div>
              
              <div class="empty-state" v-else>
                <el-icon><Star /></el-icon>
                <p>暂无行业偏好设置</p>
                <el-button type="text" @click="setPreferences">设置偏好</el-button>
              </div>
            </el-card>
          </div>

          <!-- 系统信息卡片 -->
          <el-card class="system-info-card" shadow="hover">
            <template #header>
              <h3 class="card-title">
                <el-icon><Setting /></el-icon>
                系统信息
              </h3>
            </template>
            
            <div class="system-stats">
              <div class="stat-item">
                <div class="stat-icon">
                  <el-icon><Clock /></el-icon>
                </div>
                <div class="stat-content">
                  <div class="stat-value">32天</div>
                  <div class="stat-label">系统使用时长</div>
                </div>
              </div>
              
              <div class="stat-item">
                <div class="stat-icon">
                  <el-icon><DocumentChecked /></el-icon>
                </div>
                <div class="stat-content">
                  <div class="stat-value">8次</div>
                  <div class="stat-label">完成能力测评</div>
                </div>
              </div>
              
              <div class="stat-item">
                <div class="stat-icon">
                  <el-icon><Reading /></el-icon>
                </div>
                <div class="stat-content">
                  <div class="stat-value">15个</div>
                  <div class="stat-label">完成学习课程</div>
                </div>
              </div>
              
              <div class="stat-item">
                <div class="stat-icon">
                  <el-icon><Flag /></el-icon>
                </div>
                <div class="stat-content">
                  <div class="stat-value">45%</div>
                  <div class="stat-label">职业规划进度</div>
                </div>
              </div>
            </div>
          </el-card>
        </div>
      </div>
    </main>

    <!-- 底部信息 -->
    <footer class="person-footer">
      <div class="footer-content">
        <p>CogMirror 个人中心 | 数据更新时间：{{ currentTime }}</p>
        <p class="footer-note">如需修改信息，请点击相应编辑按钮或联系客服</p>
      </div>
    </footer>

    <el-dialog
      v-model="basicDialogVisible"
      title="完善基本信息"
      width="520px"
      :close-on-click-modal="false"
    >
      <el-form label-width="100px">
        <el-form-item label="教育背景" required>
          <el-input v-model="basicForm.education_background" placeholder="学历|学校|专业|毕业时间" />
        </el-form-item>
        <el-form-item label="行业偏好" required>
          <el-input v-model="basicForm.industry_preference" placeholder="行业1,行业2,行业3" />
        </el-form-item>
        <el-divider content-position="left">初步画像必填</el-divider>
        <el-form-item label="职业方向" required>
          <el-input v-model="basicForm.career_type" placeholder="如：技术类/市场类/设计类" />
        </el-form-item>
        <el-form-item label="目标岗位">
          <el-input
            v-model="basicForm.target_career"
            placeholder="用于知识图谱匹配，如：前端开发工程师（可空，将用职业匹配推荐）"
          />
        </el-form-item>
        <el-form-item label="目标城市" required>
          <el-input v-model="basicForm.target_city" placeholder="如：深圳" />
        </el-form-item>
        <el-form-item label="专业" required>
          <el-input v-model="basicForm.major" placeholder="如：计算机科学与技术" />
        </el-form-item>
        <el-form-item label="学历" required>
          <el-select v-model="basicForm.education_level" placeholder="请选择">
            <el-option label="大专" value="大专" />
            <el-option label="本科" value="本科" />
            <el-option label="硕士" value="硕士" />
            <el-option label="博士" value="博士" />
          </el-select>
        </el-form-item>
        <el-form-item label="每周投入">
          <el-input-number v-model="basicForm.weekly_hours" :min="1" :max="80" />
          <span style="margin-left:8px;color:#999;">小时</span>
        </el-form-item>
        <el-form-item label="已有技能">
          <el-input v-model="basicForm.user_skills" placeholder="技能1,技能2" />
        </el-form-item>
        <el-divider content-position="left">可选</el-divider>
        <el-form-item label="实习经历">
          <el-input v-model="basicForm.internship_experience" placeholder="公司|职位|时间|描述" />
        </el-form-item>
        <el-form-item label="专业证书">
          <el-input v-model="basicForm.professional_cert" placeholder="证书名称" />
        </el-form-item>
        <el-form-item label="简历回填">
          <el-upload
            :auto-upload="false"
            :show-file-list="true"
            :limit="1"
            accept=".pdf"
            :on-change="onResumeFileChange"
            :on-remove="onResumeFileRemove"
          >
            <template #trigger>
              <el-button>选择PDF简历</el-button>
            </template>
            <el-button
              style="margin-left: 8px"
              type="success"
              :loading="resumeFillLoading"
              @click="fillEmptyFieldsFromResume"
            >
              回填空字段
            </el-button>
            <template #tip>
              <div style="font-size:12px;color:#999;">
                可选：上传简历后仅回填当前为空的信息，不覆盖你已填写内容。
              </div>
            </template>
          </el-upload>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="basicDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="savingBasic" @click="submitBasicInfo">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import axios from 'axios'
import {
  // 导航图标
  ArrowLeft,
  MagicStick,
  Edit,
  Refresh,
  
  // 用户信息图标
  UserFilled,
  Message,
  Calendar,
  User,
  Clock,
  CircleCheck,
  
  // 安全图标
  Lock,
  Key,
  Bell,
  
  // 教育图标
  School,
  Trophy,
  OfficeBuilding,
  Collection,
  
  // 职业图标
  Briefcase,
  
  // 技能图标
  Aim,
  Star,
  Location,
  
  // 系统图标
  Setting,
  Document,
  DocumentChecked,
  Reading,
  Flag
} from '@element-plus/icons-vue'

const router = useRouter()
/** 与 UserBasicPortraitIntake / server.js 画像服务一致 */
const NODE_PORTRAIT_API = import.meta.env.VITE_NODE_API_URL || 'http://127.0.0.1:3000'
const userinfo = ref(null)
const loading = ref(false)
const currentTime = computed(() => new Date().toLocaleDateString('zh-CN'))
const basicDialogVisible = ref(false)
const savingBasic = ref(false)
const resumeFillLoading = ref(false)
const resumeFillFile = ref(null)
const basicForm = ref({
  education_background: '',
  internship_experience: '',
  professional_cert: '',
  industry_preference: '',
  career_type: '',
  target_career: '',
  target_city: '',
  major: '',
  education_level: '本科',
  weekly_hours: 10,
  user_skills: ''
})

const parseJsonSafe = (raw) => {
  if (raw == null || raw === '') return null
  try {
    return typeof raw === 'string' ? JSON.parse(raw) : raw
  } catch {
    return null
  }
}

/** 与个人画像页（UserProfile）解析逻辑对齐，用于「我的」展示同步字段 */
const portraitIntakeDisplay = computed(() => {
  const p = userinfo.value?.portrait
  if (!p?.portrait_id) return null
  const trait = parseJsonSafe(p.personality_trait) || {}
  const ca = parseJsonSafe(p.comprehensive_analysis) || {}
  const ds = parseJsonSafe(p.development_suggestion) || {}
  const init = ca.initialPortrait || ds.initialPortrait || {}
  const bi = init.basicInfo || {}
  const ps = init.portraitSummary
  let summaryLine = ''
  if (typeof ps === 'string') summaryLine = ps
  else if (ps && typeof ps === 'object') summaryLine = ps.summary || ps.overview || ps.text || ''
  if (!summaryLine && typeof ds.summary === 'string') summaryLine = ds.summary
  const tc = trait.targetCareer || bi.targetCareer || ''
  const tcity = trait.targetCity || bi.targetCity || ''
  const maj = trait.major || bi.major || ''
  const skillsArr = Array.isArray(trait.userSkills) ? trait.userSkills : []
  const skillsStr = skillsArr.length ? skillsArr.join('、') : (trait.userSkills || '—')
  return {
    targetCareer: tc || '—',
    targetCity: tcity || '—',
    major: maj || '—',
    education: trait.education || bi.education || '—',
    weeklyHours: trait.weeklyHours ?? bi.weeklyHours ?? null,
    userSkills: skillsStr,
    abilityScore: typeof p.ability_score === 'number' ? p.ability_score : null,
    summaryLine
  }
})

const inferCareerTypeByTarget = (targetCareer) => {
  const t = String(targetCareer || '')
  if (!t) return ''
  if (/开发|算法|数据|测试|运维|工程师|前端|后端|java|python/i.test(t)) return '技术类'
  if (/市场|销售|商务|品牌|增长/i.test(t)) return '市场类'
  if (/设计|交互|视觉|产品设计/i.test(t)) return '设计类'
  if (/运营|项目|实施|客服|活动/i.test(t)) return '运营类'
  if (/管理|主管|经理|总监/i.test(t)) return '管理类'
  return ''
}

// 获取用户信息（详情 + 画像，与个人画像页写入的数据一致）
const fetchUserInfo = async () => {
  loading.value = true
  try {
    const username = localStorage.getItem('username') || '忽悠'

    const [detailRes, portraitRes] = await Promise.all([
      axios.get('http://127.0.0.1:8080/getuserdetailbyusername', { params: { username } }),
      axios.get('http://127.0.0.1:8080/getuserportraitbyusername', { params: { username } })
    ])

    if (detailRes.data.code === 0) {
      userinfo.value = { ...detailRes.data.data }
      if (portraitRes.data?.code === 0 && portraitRes.data.data) {
        userinfo.value.portrait = portraitRes.data.data.portrait || null
      }
    } else {
      ElMessage.error(detailRes.data.msg || '获取用户信息失败')
    }
  } catch (error) {
    console.error('请求失败：', error)
    ElMessage.error('网络请求失败，请检查连接')
  } finally {
    loading.value = false
  }
}

// 数据解析方法
const parseEducation = () => {
  const eduStr = userinfo.value?.detail?.education_background
  if (!eduStr) return []
  
  try {
    // 解析格式：学历|学校|专业|毕业时间
    const parts = eduStr.split('|')
    return [{
      degree: parts[0] || '未知学历',
      school: parts[1] || '未知学校',
      major: parts[2] || '未知专业',
      graduation_date: parts[3] || '未知时间'
    }]
  } catch {
    return [{
      degree: '未知学历',
      school: '未知学校',
      major: '未知专业',
      graduation_date: '未知时间'
    }]
  }
}

const parseExperience = () => {
  const expStr = userinfo.value?.detail?.internship_experience
  if (!expStr) return {}
  
  try {
    // 解析格式：公司|职位|时间|描述
    const parts = expStr.split('|')
    return {
      company: parts[0] || '未知公司',
      position: parts[1] || '未知职位',
      time_period: parts[2] || '未知时间',
      description: parts[3] || '无详细描述'
    }
  } catch {
    return {
      company: '未知公司',
      position: '未知职位',
      time_period: '未知时间',
      description: '无详细描述'
    }
  }
}

const parseIndustries = () => {
  const industries = userinfo.value?.detail?.industry_preference
  if (!industries) return []
  
  try {
    // 解析格式：行业1,行业2,行业3
    return industries.split(',').map(item => item.trim()).filter(item => item)
  } catch {
    return []
  }
}

// 工具方法
const getAvatarUrl = (avatarPath) => {
  if (!avatarPath) return ''
  if (avatarPath.startsWith('http')) return avatarPath
  // 这里可以根据你的实际路径进行调整
  return `http://127.0.0.1:8080${avatarPath}`
}

const getInitials = (username) => {
  if (!username) return 'U'
  return username.charAt(0).toUpperCase()
}

const formatDate = (dateString) => {
  if (!dateString) return '未知时间'
  try {
    const date = new Date(dateString)
    return date.toLocaleDateString('zh-CN')
  } catch {
    return '未知时间'
  }
}

// 交互方法
const goBack = () => {
  router.back()
}

const goResumePortrait = () => {
  router.push('/userprofile')
}


const editProfile = () => {
  openBasicInfoDialog()
}

const openBasicInfoDialog = () => {
  if (!userinfo.value) {
    ElMessage.warning('请先刷新用户信息')
    return
  }
  basicForm.value = {
    education_background: userinfo.value?.detail?.education_background || '',
    internship_experience: userinfo.value?.detail?.internship_experience || '',
    professional_cert: userinfo.value?.detail?.professional_cert || '',
    industry_preference: userinfo.value?.detail?.industry_preference || '',
    career_type: userinfo.value?.portrait?.personality_trait ? (JSON.parse(userinfo.value.portrait.personality_trait || '{}')?.quickCareerType || '') : '',
    target_career: userinfo.value?.portrait?.personality_trait ? (JSON.parse(userinfo.value.portrait.personality_trait || '{}')?.targetCareer || '') : '',
    target_city: userinfo.value?.portrait?.personality_trait ? (JSON.parse(userinfo.value.portrait.personality_trait || '{}')?.targetCity || '') : '',
    major: userinfo.value?.portrait?.personality_trait ? (JSON.parse(userinfo.value.portrait.personality_trait || '{}')?.major || '') : '',
    education_level: userinfo.value?.portrait?.personality_trait ? (JSON.parse(userinfo.value.portrait.personality_trait || '{}')?.education || '本科') : '本科',
    weekly_hours: userinfo.value?.portrait?.personality_trait ? (JSON.parse(userinfo.value.portrait.personality_trait || '{}')?.weeklyHours || 10) : 10,
    user_skills: userinfo.value?.portrait?.personality_trait ? ((JSON.parse(userinfo.value.portrait.personality_trait || '{}')?.userSkills || []).join(',')) : ''
  }
  basicDialogVisible.value = true
}

const onResumeFileChange = (file) => {
  resumeFillFile.value = file?.raw || null
}

const onResumeFileRemove = () => {
  resumeFillFile.value = null
}

const fillEmptyFieldsFromResume = async () => {
  const userId = userinfo.value?.user_id
  if (!userId) {
    ElMessage.warning('未检测到用户ID，请刷新后重试')
    return
  }
  if (!resumeFillFile.value) {
    ElMessage.warning('请先选择PDF简历')
    return
  }
  if (!basicForm.value.target_city) {
    ElMessage.warning('请先填写目标城市，再执行简历回填')
    return
  }

  resumeFillLoading.value = true
  try {
    const fd = new FormData()
    fd.append('resume', resumeFillFile.value)
    fd.append('userId', String(userId))
    fd.append('quickCareerType', basicForm.value.career_type || '')
    fd.append('targetCareer', basicForm.value.target_career || '')
    fd.append('targetCity', basicForm.value.target_city || '')
    fd.append('major', basicForm.value.major || '')
    fd.append('education', basicForm.value.education_level || '')
    fd.append('weeklyHours', String(basicForm.value.weekly_hours || 10))
    fd.append('userSkills', basicForm.value.user_skills || '')

    const { data } = await axios.post(`${NODE_PORTRAIT_API}/api/portrait/init-with-resume`, fd, {
      headers: { 'Content-Type': 'multipart/form-data' },
      timeout: 90000
    })
    if (data.code !== 0) throw new Error(data.msg || '简历回填失败')

    const merged = data?.data?.mergedProfile || {}
    const resumeFacts = data?.data?.initialPortrait?.resumeFacts || {}
    const mergedSkills = Array.isArray(merged.userSkills) ? merged.userSkills : []
    const certs = Array.isArray(resumeFacts.certificates) ? resumeFacts.certificates : []

    if (!basicForm.value.target_career && merged.targetCareer) basicForm.value.target_career = merged.targetCareer
    if (!basicForm.value.major && merged.major) basicForm.value.major = merged.major
    if (!basicForm.value.education_level && merged.education) basicForm.value.education_level = merged.education
    if (!basicForm.value.user_skills && mergedSkills.length) basicForm.value.user_skills = mergedSkills.join(',')
    if (!basicForm.value.professional_cert && certs.length) basicForm.value.professional_cert = certs.join(',')
    if (!basicForm.value.internship_experience && resumeFacts.internshipSummary) {
      basicForm.value.internship_experience = `简历提取|实习经历|待补充|${resumeFacts.internshipSummary}`
    }
    if (!basicForm.value.career_type && merged.targetCareer) {
      const inferred = inferCareerTypeByTarget(merged.targetCareer)
      if (inferred) basicForm.value.career_type = inferred
    }

    ElMessage.success('已根据简历回填空字段，可继续完善后保存')
  } catch (e) {
    ElMessage.error(e.message || '简历回填失败')
  } finally {
    resumeFillLoading.value = false
  }
}

const submitBasicInfo = async () => {
  if (!basicForm.value.education_background || !basicForm.value.industry_preference || !basicForm.value.career_type || !basicForm.value.target_city || !basicForm.value.major || !basicForm.value.education_level) {
    ElMessage.warning('教育背景、行业偏好、职业方向、目标城市、专业、学历为必填')
    return
  }
  savingBasic.value = true
  try {
    const userId = userinfo.value?.user_id
    const payload = {
      user_id: userId,
      role_type: userinfo.value?.detail?.role_type || '用户',
      education_background: basicForm.value.education_background,
      internship_experience: basicForm.value.internship_experience,
      professional_cert: basicForm.value.professional_cert,
      industry_preference: basicForm.value.industry_preference,
      generate_graph_portrait: false
    }
    const { data } = await axios.post('http://127.0.0.1:8080/updateUserDetail', payload)
    if (data.code !== 0) throw new Error(data.msg || '保存失败')

    const userSkillArr = (basicForm.value.user_skills || '').split(',').map(s => s.trim()).filter(Boolean)
    const portraitPayload = {
      user_id: userId,
      career_type: basicForm.value.career_type,
      target_career: (basicForm.value.target_career || '').trim(),
      target_city: basicForm.value.target_city,
      major: basicForm.value.major,
      education_level: basicForm.value.education_level,
      weekly_hours: Number(basicForm.value.weekly_hours || 10),
      user_skills: userSkillArr
    }
    const portraitRes = await axios.post('http://127.0.0.1:8080/updateUserAndPortrait', portraitPayload)
    if (portraitRes.data.code !== 0) throw new Error(portraitRes.data.msg || '基础画像字段保存失败')

    const uname = (localStorage.getItem('username') || userinfo.value?.username || '').trim()
    let recommendedCareer = ''
    if (uname) {
      const matchRes = await axios.get('http://127.0.0.1:8080/getCareerMatchByUsername', { params: { username: uname } })
      const list = matchRes.data?.data || []
      const top = Array.isArray(list) ? list[0] : null
      recommendedCareer = top?.top1Job || ''
    }

    const targetCareerForGraph =
      (basicForm.value.target_career || '').trim() ||
      recommendedCareer ||
      `${basicForm.value.career_type}相关岗位`

    const graphRes = await axios.post(
      `${NODE_PORTRAIT_API}/api/portrait/init-basic`,
      {
        userId,
        quickCareerType: basicForm.value.career_type,
        targetCareer: targetCareerForGraph,
        targetCity: basicForm.value.target_city,
        major: basicForm.value.major,
        education: basicForm.value.education_level,
        weeklyHours: Number(basicForm.value.weekly_hours || 10),
        userSkills: userSkillArr
      },
      { timeout: 120000 }
    )
    if (graphRes.data?.code !== 0) {
      throw new Error(graphRes.data?.msg || '知识图谱初步画像生成失败，请确认 Node 服务(3000)与 Neo4j 已启动')
    }

    const initialPortrait = graphRes.data?.data?.initialPortrait
    const ev = initialPortrait?.graphEvidence
    const summary = initialPortrait?.portraitSummary || {}

    const detailResp = uname
      ? await axios.get('http://127.0.0.1:8080/getuserdetailbyusername', { params: { username: uname } })
      : { data: { data: { detail: userinfo.value?.detail } } }
    const detail = detailResp.data?.data?.detail || userinfo.value?.detail || null
    const gapScore = Number(ev?.skillGapScore ?? ev?.skill_gap_score ?? 0)

    await axios.post('http://127.0.0.1:8080/updateUserAndPortrait', {
      user_id: userId,
      career_type: basicForm.value.career_type,
      target_career: initialPortrait?.basicInfo?.targetCareer || targetCareerForGraph,
      target_city: basicForm.value.target_city,
      major: basicForm.value.major,
      education_level: basicForm.value.education_level,
      weekly_hours: Number(basicForm.value.weekly_hours || 10),
      user_skills: userSkillArr,
      ability_score: Math.max(20, 100 - gapScore),
      personality_trait: JSON.stringify({
        quickCareerType: basicForm.value.career_type,
        targetCareer: initialPortrait?.basicInfo?.targetCareer || targetCareerForGraph,
        targetCity: basicForm.value.target_city,
        major: basicForm.value.major,
        education: basicForm.value.education_level,
        userSkills: userSkillArr,
        weeklyHours: Number(basicForm.value.weekly_hours || 10)
      }),
      development_suggestion: JSON.stringify({ summary, graphEvidence: ev }),
      comprehensive_analysis: JSON.stringify({ initialPortrait })
    })

    ElMessage.success('保存成功，已生成知识图谱初步画像并同步到档案')
    basicDialogVisible.value = false
    await fetchUserInfo()
  } catch (e) {
    ElMessage.error(e.message || '保存失败')
  } finally {
    savingBasic.value = false
  }
}

const refreshData = () => {
  fetchUserInfo()
  ElMessage.success('数据已刷新')
}

const changePassword = () => {
  ElMessageBox.prompt('请输入新密码', '修改密码', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    inputType: 'password'
  }).then(({ value }) => {
    if (value) {
      ElMessage.success('密码修改成功（演示功能）')
    }
  })
}

const changeEmail = () => {
  ElMessageBox.prompt('请输入新邮箱', '修改邮箱', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    inputPattern: /.+@.+/,
    inputErrorMessage: '邮箱格式不正确'
  }).then(({ value }) => {
    if (value) {
      ElMessage.success('邮箱修改成功（演示功能）')
    }
  })
}

const openSettings = () => {
  ElMessage.info('通知设置功能开发中...')
}

const editEducation = () => {
  ElMessage.info('编辑教育背景功能开发中...')
}

const editExperience = () => {
  ElMessage.info('编辑实习经历功能开发中...')
}

const addCertification = () => {
  ElMessage.info('添加认证功能开发中...')
}

const setPreferences = () => {
  ElMessage.info('设置行业偏好功能开发中...')
}

onMounted(() => {
  fetchUserInfo()
})
</script>

<style scoped>
/* 保持与之前页面一致的配色方案 */
.person-centre-page {
  min-height: 100vh;
  background: linear-gradient(135deg, #f8fafc 0%, #e8f4ff 100%);
}

/* 顶部导航栏 */
.person-header {
  background: white;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.1);
  position: sticky;
  top: 0;
  z-index: 1000;
  width: 100%;
}

.header-content {
  max-width: 1400px;
  margin: 0 auto;
  padding: 0 20px;
  height: 70px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.left-section {
  display: flex;
  align-items: center;
  gap: 20px;
}

.back-btn {
  width: 40px;
  height: 40px;
  display: flex;
  align-items: center;
  justify-content: center;
  border: 1px solid #dcdfe6;
  color: #606266;
  background: white;
  transition: all 0.3s;
}

.back-btn:hover {
  color: #1a2980;
  border-color: #1a2980;
  background: rgba(26, 41, 128, 0.05);
}

.back-btn .el-icon {
  font-size: 18px;
}

.logo-section {
  display: flex;
  align-items: center;
  gap: 12px;
}

.logo-text {
  margin: 0;
  font-size: 18px;
  font-weight: bold;
  color: #1a2980;
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.logo-subtitle {
  margin: 2px 0 0 0;
  font-size: 12px;
  color: #666;
}

.action-buttons {
  display: flex;
  align-items: center;
  gap: 12px;
}

.portrait-btn,
.edit-btn,
.refresh-btn {
  border-color: #1a2980;
  color: #1a2980;
}

.resume-btn {
  border-color: #059669;
  color: #059669;
}

.resume-btn:hover {
  background: rgba(5, 150, 105, 0.1);
}

.portrait-btn {
  border-color: #d97706;
  color: #d97706;
}

.portrait-btn:hover {
  background: rgba(217, 119, 6, 0.1);
}

.edit-btn:hover,
.refresh-btn:hover {
  background: rgba(26, 41, 128, 0.1);
}

/* 主要内容区域 */
.person-main {
  max-width: 1400px;
  margin: 0 auto;
  padding: 24px 20px 80px;
  box-sizing: border-box;
}

.content-wrapper {
  display: grid;
  grid-template-columns: 1fr 2fr;
  gap: 24px;
}

.left-column {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.right-column {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

/* 卡片通用样式 */
:deep(.el-card) {
  border-radius: 20px !important;
  border: none !important;
}

:deep(.el-card__header) {
  border-bottom: 1px solid #f0f0f0 !important;
  padding: 20px 24px !important;
  background: white !important;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.card-title {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: #333;
  display: flex;
  align-items: center;
  gap: 8px;
}

/* 基础信息卡片 */
.basic-info-card :deep(.el-card__body) {
  padding: 30px !important;
  text-align: center;
}

.user-avatar-section {
  position: relative;
  margin: 0 auto 24px;
  display: inline-block;
}

.user-avatar {
  border: 4px solid rgba(26, 41, 128, 0.1);
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  color: white;
  font-size: 36px;
  font-weight: bold;
}

.avatar-fallback {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  height: 100%;
}

.avatar-badge {
  position: absolute;
  bottom: 8px;
  right: 8px;
  width: 36px;
  height: 36px;
  border-radius: 50%;
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  font-size: 18px;
  border: 3px solid white;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
}

.user-status {
  margin-top: 12px;
}

.user-basic-info {
  text-align: center;
}

.user-name {
  margin: 0 0 8px 0;
  font-size: 24px;
  font-weight: bold;
  color: #1a2980;
}

.user-id {
  margin: 0 0 24px 0;
  color: #666;
  font-size: 14px;
}

.info-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
  text-align: left;
}

.info-item {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.info-label {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  color: #666;
}

.info-label .el-icon {
  color: #1a2980;
}

.info-value {
  font-size: 15px;
  font-weight: 500;
  color: #333;
  word-break: break-all;
}

/* 安全卡片 */
.security-card :deep(.el-card__body) {
  padding: 20px !important;
}

.security-list {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.security-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px;
  border-radius: 12px;
  background: #fafafa;
  transition: all 0.3s;
}

.security-item:hover {
  background: #f5f7fa;
  transform: translateX(4px);
}

.security-info {
  display: flex;
  align-items: center;
  gap: 16px;
}

.security-icon {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  background: linear-gradient(135deg, rgba(26, 41, 128, 0.1) 0%, rgba(38, 208, 206, 0.1) 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  color: #1a2980;
  font-size: 20px;
}

.security-info h4 {
  margin: 0 0 4px 0;
  font-size: 14px;
  font-weight: 500;
  color: #333;
}

.security-info p {
  margin: 0;
  font-size: 12px;
  color: #666;
}

/* 求职意向与画像（与个人画像页同步） */
.portrait-intake-card {
  margin-bottom: 24px;
}

.portrait-intake-card :deep(.el-card__body) {
  padding: 20px 24px !important;
}

.portrait-intake-body {
  text-align: left;
}

.portrait-intake-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px 20px;
}

.portrait-field {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.portrait-field-wide {
  grid-column: 1 / -1;
}

.pf-label {
  font-size: 12px;
  color: #888;
}

.pf-value {
  font-size: 15px;
  font-weight: 500;
  color: #1a2980;
  word-break: break-all;
}

.portrait-summary-line {
  margin: 16px 0 0;
  padding: 12px 14px;
  font-size: 13px;
  line-height: 1.6;
  color: #555;
  background: #f5f9ff;
  border-radius: 10px;
  border-left: 3px solid #26d0ce;
}

/* 教育背景卡片 */
.education-card :deep(.el-card__body) {
  padding: 24px !important;
}

.education-content {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.education-item {
  padding: 20px;
  border-radius: 16px;
  background: linear-gradient(135deg, rgba(26, 41, 128, 0.05) 0%, rgba(38, 208, 206, 0.05) 100%);
  transition: all 0.3s;
}

.education-item:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(26, 41, 128, 0.1);
}

.education-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.education-degree {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 18px;
  font-weight: 600;
  color: #1a2980;
}

.education-details {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.education-school,
.education-major,
.education-time {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  color: #666;
}

.education-school .el-icon {
  color: #1a2980;
}

/* 实习经历卡片 */
.experience-card :deep(.el-card__body) {
  padding: 24px !important;
}

.experience-item {
  padding: 20px;
  border-radius: 16px;
  background: linear-gradient(135deg, rgba(26, 41, 128, 0.05) 0%, rgba(38, 208, 206, 0.05) 100%);
  transition: all 0.3s;
}

.experience-item:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(26, 41, 128, 0.1);
}

.experience-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.experience-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 18px;
  font-weight: 600;
  color: #1a2980;
}

.experience-time {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 14px;
  color: #666;
}

.experience-position {
  margin-bottom: 12px;
}

.experience-desc p {
  margin: 0;
  font-size: 14px;
  color: #666;
  line-height: 1.6;
}

/* 技能与偏好网格 */
.skills-preference-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 24px;
}

.skills-card :deep(.el-card__body),
.preference-card :deep(.el-card__body) {
  padding: 20px !important;
}

.skill-item {
  display: flex;
  align-items: flex-start;
  gap: 16px;
}

.skill-badge {
  width: 56px;
  height: 56px;
  border-radius: 14px;
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  font-size: 24px;
  flex-shrink: 0;
}

.skill-info {
  flex: 1;
}

.skill-info h4 {
  margin: 0 0 8px 0;
  font-size: 16px;
  font-weight: 600;
  color: #333;
}

.skill-info p {
  margin: 0 0 12px 0;
  font-size: 13px;
  color: #666;
}

.skill-meta {
  display: flex;
  align-items: center;
  gap: 12px;
}

.cert-date {
  font-size: 12px;
  color: #999;
}

.preference-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 16px;
}

.industry-tag {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 6px 12px;
  border-radius: 16px;
  font-size: 13px;
}

.preference-desc {
  margin: 0;
  font-size: 13px;
  color: #666;
  line-height: 1.5;
}

/* 系统信息卡片 */
.system-info-card :deep(.el-card__body) {
  padding: 20px !important;
}

.system-stats {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 20px;
}

.stat-item {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 16px;
  border-radius: 12px;
  background: #fafafa;
  transition: all 0.3s;
}

.stat-item:hover {
  background: #f5f7fa;
  transform: translateY(-2px);
}

.stat-icon {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  background: linear-gradient(135deg, rgba(26, 41, 128, 0.1) 0%, rgba(38, 208, 206, 0.1) 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  color: #1a2980;
  font-size: 20px;
  flex-shrink: 0;
}

.stat-content {
  flex: 1;
}

.stat-value {
  font-size: 20px;
  font-weight: bold;
  color: #1a2980;
  margin-bottom: 4px;
}

.stat-label {
  font-size: 12px;
  color: #666;
}

/* 空状态样式 */
.empty-state {
  text-align: center;
  padding: 40px 20px;
  color: #999;
}

.empty-state .el-icon {
  font-size: 48px;
  margin-bottom: 16px;
  color: #dcdfe6;
}

.empty-state p {
  margin: 0 0 16px 0;
  font-size: 14px;
}

/* 底部信息 */
.person-footer {
  background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
  color: white;
  padding: 24px 20px;
  text-align: center;
}

.footer-content {
  max-width: 1400px;
  margin: 0 auto;
}

.footer-content p {
  margin: 0;
  opacity: 0.9;
  font-size: 14px;
}

.footer-note {
  margin-top: 8px !important;
  opacity: 0.7;
  font-size: 13px;
}

/* 响应式设计 */
@media (max-width: 1200px) {
  .content-wrapper {
    grid-template-columns: 1fr;
  }
  
  .skills-preference-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 768px) {
  .header-content {
    flex-direction: column;
    height: auto;
    padding: 16px 20px;
    gap: 16px;
  }
  
  .left-section {
    width: 100%;
    justify-content: space-between;
  }
  
  .action-buttons {
    width: 100%;
    justify-content: space-between;
  }
  
  .action-buttons .el-button {
    flex: 1;
  }
  
  .info-grid {
    grid-template-columns: 1fr;
  }
  
  .system-stats {
    grid-template-columns: 1fr;
  }
  
  .person-footer {
    display: none;
  }
}

@media (max-width: 480px) {
  .education-header,
  .experience-header {
    flex-direction: column;
    align-items: flex-start;
    gap: 8px;
  }
  
  .card-header {
    flex-direction: column;
    align-items: flex-start;
    gap: 8px;
  }
  
  .stat-item {
    flex-direction: column;
    text-align: center;
  }
  
  .person-main {
    padding-bottom: 100px;
  }
}
</style>