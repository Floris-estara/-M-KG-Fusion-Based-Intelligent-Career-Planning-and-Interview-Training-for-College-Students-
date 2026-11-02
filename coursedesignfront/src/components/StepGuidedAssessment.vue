<template>
  <div class="step-guided-assessment">
    <!-- 进度条 -->
    <div class="progress-section">
      <div class="progress-header">
        <span class="progress-label">第 {{ currentQuestion }}/5 题 - 第 {{ currentStep }}/4 步</span>
        <span class="progress-percent">{{ progressPercent }}%</span>
      </div>
      <el-progress :percentage="progressPercent" :stroke-width="8" :show-text="false" color="#1a2980" />
    </div>

    <!-- 当前步骤内容 -->
    <div class="step-content">
      <!-- 步骤1：情境选择 -->
      <div v-if="currentStep === 1" class="step-container">
        <h3 class="step-title">{{ currentQuestion === 1 ? '请选择你要完成的任务' : '任务深化' }}</h3>
        <p class="step-description">{{ stepConfig.description }}</p>
        
        <div class="options-grid">
          <div 
            v-for="(option, idx) in stepConfig.options" 
            :key="idx"
            class="option-card"
            :class="{ selected: selectedOption === idx }"
            @click="selectOption(idx)"
          >
            <div class="option-label">{{ option.label }}</div>
            <div class="option-desc">{{ option.description }}</div>
          </div>
        </div>

        <el-button type="primary" @click="nextStep" :disabled="selectedOption === null">
          继续 <el-icon><ArrowRight /></el-icon>
        </el-button>
      </div>

      <!-- 步骤2-4：混合式问题（选项+简答） -->
      <div v-else class="step-container">
        <h3 class="step-title">{{ stepConfig.title }}</h3>
        <p class="step-description">{{ stepConfig.description }}</p>

        <!-- 选项展示 -->
        <div v-if="stepConfig.type === 'mix' || stepConfig.type === 'choice'" class="options-section">
          <div class="options-grid">
            <div 
              v-for="(option, idx) in stepConfig.options" 
              :key="idx"
              class="option-card"
              :class="{ selected: selectedOptions.includes(idx) }"
              @click="toggleOption(idx)"
            >
              <div class="option-label">{{ option.label }}</div>
              <div class="option-desc">{{ option.description }}</div>
            </div>
          </div>
        </div>

        <!-- 补充输入框 -->
        <div v-if="stepConfig.type === 'mix' || stepConfig.type === 'open'" class="input-section">
          <el-input
            v-model="userSupplementInput"
            type="textarea"
            :rows="3"
            :placeholder="stepConfig.inputPlaceholder || '请补充你的想法...'"
            class="supplement-input"
          />
        </div>

        <!-- 容错提示 -->
        <div v-if="showFallback" class="fallback-section">
          <el-alert
            title="💡 需要帮助？"
            :description="fallbackTip"
            type="info"
            :closable="false"
          />
        </div>

        <!-- 操作按钮 -->
        <div class="action-buttons">
          <el-button @click="previousStep">
            <el-icon><ArrowLeft /></el-icon>上一步
          </el-button>
          <el-button type="primary" @click="submitStep" :disabled="!canSubmit">
            {{ currentStep === 4 ? '完成本题' : '下一步' }} <el-icon><ArrowRight /></el-icon>
          </el-button>
        </div>
      </div>
    </div>

    <!-- 快捷示例 -->
    <div v-if="quickExamples.length > 0" class="quick-examples">
      <span class="quick-label">💡 示例回答：</span>
      <div class="quick-buttons">
        <el-button
          v-for="(example, idx) in quickExamples"
          :key="idx"
          size="small"
          type="info"
          plain
          @click="useExample(example)"
        >
          {{ example }}
        </el-button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { ArrowRight, ArrowLeft } from '@element-plus/icons-vue'

// ============ Props & Emits ============
const props = defineProps({
  currentQuestion: { type: Number, default: 1 },
  currentStep: { type: Number, default: 1 },
  quickResult: { type: Object, default: () => ({}) }
})

const emit = defineEmits(['next-step', 'previous-step', 'submit-answer'])

// ============ 状态管理 ============
const selectedOption = ref(null)
const selectedOptions = ref([])
const userSupplementInput = ref('')
const showFallback = ref(false)
const answerQuality = ref('medium') // high/medium/low

// ============ 步骤配置（示例：技术类情境A） ============
const stepConfigs = {
  1: {
    1: {
      title: '请选择你要完成的任务',
      description: '基于你的技术类倾向，选择一个任务开始深度测评',
      type: 'choice',
      options: [
        {
          label: '情境A（技术方向）',
          description: '3天完成销售趋势数据可视化页面（目标用户：业务同事）',
          value: 'tech_sales_viz'
        },
        {
          label: '情境B（通用方向）',
          description: '2天策划部门团建（预算8000元，20人）',
          value: 'general_team_build'
        }
      ]
    },
    2: {
      title: '你认为这个可视化页面的核心目标是什么？',
      description: '选择一个主要目标，可补充额外想法',
      type: 'mix',
      options: [
        { label: 'A. 数据准确展示', description: '确保数据无误', value: 'accuracy' },
        { label: 'B. 操作简单易懂', description: '用户易上手', value: 'simplicity' },
        { label: 'C. 图表美观直观', description: '视觉效果好', value: 'beauty' }
      ],
      inputPlaceholder: '补充你的额外目标（可选）',
      fallback: {
        tip: '没关系！推荐选A（数据准确展示），这是数据可视化的基础。你是否认同？'
      }
    },
    3: {
      title: '第一步行动是什么？',
      description: '选择你倾向的行动方式，并说明理由',
      type: 'mix',
      options: [
        { label: 'A. 联系业务同事确认数据字段', description: '确保数据符合需求', value: 'confirm_data' },
        { label: 'B. 用Figma画简单原型', description: '确定图表布局', value: 'prototype' },
        { label: 'C. 整理销售数据表格', description: '提前处理数据格式', value: 'prepare_data' }
      ],
      inputPlaceholder: '说明你选择的理由（如选A，理由是确保数据符合需求）',
      fallback: {
        tip: '选A可确保数据符合需求，避免后续返工。你是否同意这个建议？'
      }
    },
    4: {
      title: '你认为完成这个任务最大的挑战是什么？',
      description: '选择一个主要挑战，并说明如何应对',
      type: 'mix',
      options: [
        { label: 'A. 数据不准确', description: '数据质量问题', value: 'data_quality' },
        { label: 'B. 图表不直观', description: '可视化效果不佳', value: 'visualization' },
        { label: 'C. 时间不够用', description: '时间压力', value: 'time_pressure' }
      ],
      inputPlaceholder: '说明你的应对方案（如选A，方案是与业务部确认数据来源）',
      fallback: {
        tip: '常见挑战是数据准确性。你可以通过与业务部确认数据来源来应对。'
      }
    }
  }
}

// ============ 计算属性 ============
const progressPercent = computed(() => {
  return Math.round(((props.currentQuestion - 1) * 4 + props.currentStep) / 20 * 100)
})

const stepConfig = computed(() => {
  return stepConfigs[props.currentQuestion]?.[props.currentStep] || {}
})

const quickExamples = computed(() => {
  // 根据当前步骤返回示例
  if (props.currentStep === 2) {
    return ['选A，核心目标是数据准确展示', '选B和C，操作简单且美观']
  } else if (props.currentStep === 3) {
    return ['选A，先确认数据字段避免返工', '选B，用原型确定布局']
  }
  return []
})

const canSubmit = computed(() => {
  if (props.currentStep === 1) {
    return selectedOption.value !== null
  }
  // 步骤2-4：至少选一个选项或输入补充内容
  return selectedOptions.value.length > 0 || userSupplementInput.value.trim().length > 0
})

// ============ 方法 ============
const selectOption = (idx) => {
  selectedOption.value = idx
  showFallback.value = false
}

const toggleOption = (idx) => {
  const index = selectedOptions.value.indexOf(idx)
  if (index > -1) {
    selectedOptions.value.splice(index, 1)
  } else {
    selectedOptions.value.push(idx)
  }
  showFallback.value = false
}

const useExample = (example) => {
  userSupplementInput.value = example
}

const evaluateAnswerQuality = () => {
  const supplementLength = userSupplementInput.value.trim().length
  if (supplementLength >= 20 && selectedOptions.value.length > 0) {
    answerQuality.value = 'high'
  } else if (supplementLength >= 10 || selectedOptions.value.length > 0) {
    answerQuality.value = 'medium'
  } else {
    answerQuality.value = 'low'
  }
}

const nextStep = () => {
  if (props.currentStep < 4) {
    emit('next-step')
    resetStepState()
  } else {
    // 第4步完成后，进入下一题
    emit('next-step')
    resetStepState()
  }
}

const previousStep = () => {
  if (props.currentStep > 1) {
    emit('previous-step')
    resetStepState()
  }
}

const submitStep = () => {
  evaluateAnswerQuality()

  // 容错检查
  if (answerQuality.value === 'low') {
    showFallback.value = true
    ElMessage.warning('请补充更多细节，或选择一个选项继续')
    return
  }

  // 收集答案
  const answer = {
    step: props.currentStep,
    selectedOptions: selectedOptions.value.map(idx => stepConfig.value.options[idx].value),
    supplement: userSupplementInput.value,
    quality: answerQuality.value
  }

  emit('submit-answer', answer)
  nextStep()
}

const resetStepState = () => {
  selectedOption.value = null
  selectedOptions.value = []
  userSupplementInput.value = ''
  showFallback.value = false
  answerQuality.value = 'medium'
}

// ============ 监听 ============
watch(() => props.currentStep, () => {
  resetStepState()
})
</script>

<style scoped lang="scss">
.step-guided-assessment {
  padding: 24px;
  background: white;
  border-radius: 12px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);

  .progress-section {
    margin-bottom: 32px;

    .progress-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 12px;

      .progress-label {
        font-size: 16px;
        font-weight: 600;
        color: #1a2980;
      }

      .progress-percent {
        font-size: 14px;
        color: #666;
      }
    }
  }

  .step-content {
    margin-bottom: 32px;

    .step-container {
      .step-title {
        font-size: 20px;
        color: #333;
        margin-bottom: 12px;
        font-weight: 600;
      }

      .step-description {
        font-size: 14px;
        color: #666;
        margin-bottom: 24px;
        line-height: 1.6;
      }

      .options-section {
        margin-bottom: 24px;

        .options-grid {
          display: grid;
          grid-template-columns: repeat(auto-fit, minmax(250px, 1fr));
          gap: 12px;

          .option-card {
            border: 2px solid #e8f4ff;
            border-radius: 12px;
            padding: 16px;
            cursor: pointer;
            transition: all 0.3s;
            background: #fafbfc;

            &:hover {
              border-color: #1a2980;
              transform: translateY(-2px);
              box-shadow: 0 4px 12px rgba(26, 41, 128, 0.1);
            }

            &.selected {
              border-color: #1a2980;
              background: linear-gradient(135deg, #1a2980 0%, #26d0ce 100%);
              color: white;

              .option-label,
              .option-desc {
                color: white;
              }
            }

            .option-label {
              font-size: 16px;
              font-weight: 600;
              color: #333;
              margin-bottom: 8px;
            }

            .option-desc {
              font-size: 13px;
              color: #666;
              line-height: 1.5;
            }
          }
        }
      }

      .input-section {
        margin-bottom: 24px;

        .supplement-input {
          border-radius: 8px;
        }
      }

      .fallback-section {
        margin-bottom: 24px;
      }

      .action-buttons {
        display: flex;
        gap: 12px;
        justify-content: flex-end;
      }
    }
  }

  .quick-examples {
    padding: 16px;
    background: #f8fafc;
    border-radius: 8px;
    border-left: 4px solid #26d0ce;

    .quick-label {
      font-size: 14px;
      font-weight: 600;
      color: #1a2980;
      margin-right: 12px;
    }

    .quick-buttons {
      display: flex;
      gap: 8px;
      flex-wrap: wrap;
      margin-top: 12px;

      .el-button {
        font-size: 12px;
      }
    }
  }
}

@media (max-width: 768px) {
  .step-guided-assessment {
    padding: 16px;

    .step-content .step-container .options-section .options-grid {
      grid-template-columns: 1fr;
    }
  }
}
</style>
