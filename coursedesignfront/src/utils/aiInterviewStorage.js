/**
 * AI 模拟面试：历史记录与报告快照（本地 localStorage，按用户名隔离）
 */

export function getInterviewHistoryKey () {
  const u = localStorage.getItem('username') || 'guest'
  return `ai_interview_history_${u}`
}

export function hasInterviewDimensionScores (report) {
  if (!report || typeof report !== 'object') return false
  const nums = [report.communicationScore, report.logicScore, report.technicalScore]
  return nums.every((x) => typeof x === 'number' && Number.isFinite(x))
}

/**
 * 当前登录用户（按 username 的历史链）最新一场已落盘的面试报告。
 * 不使用全局 interviewReport，避免串用户或过期残留。
 */
export function getLatestInterviewReportBundle () {
  const history = listInterviewHistory()
  for (const row of history) {
    if (!row?.sessionId) continue
    const report = loadReportBySessionId(row.sessionId)
    if (report && hasInterviewDimensionScores(report)) {
      return { report, sessionId: row.sessionId, meta: row }
    }
  }
  return null
}

export function saveInterviewReportSnapshot (sessionId, reportObj, meta = {}) {
  if (!sessionId || !reportObj) return
  const rawUid = meta.userId ?? reportObj.userId ?? (typeof localStorage !== 'undefined' ? localStorage.getItem('userId') : null)
  let resolvedUserId = reportObj.userId
  if (rawUid != null && rawUid !== '') {
    const n = Number(rawUid)
    resolvedUserId = Number.isFinite(n) ? n : rawUid
  }
  const full = {
    ...reportObj,
    sessionId,
    userId: resolvedUserId,
    questionCount: meta.questionCount ?? reportObj.questionCount,
    duration: meta.duration ?? reportObj.duration,
    savedAt: Date.now()
  }
  try {
    localStorage.setItem(`ai_interview_report_${sessionId}`, JSON.stringify(full))
  } catch (e) {
    console.warn('saveInterviewReportSnapshot', e)
  }
}

export function appendInterviewHistory (entry) {
  const k = getInterviewHistoryKey()
  let arr = []
  try {
    arr = JSON.parse(localStorage.getItem(k) || '[]')
    if (!Array.isArray(arr)) arr = []
  } catch {
    arr = []
  }
  const row = {
    sessionId: entry.sessionId,
    interviewType: entry.interviewType || '综合',
    targetPosition: entry.targetPosition || '',
    personality: entry.personality || '专业导师',
    totalScore: entry.totalScore != null ? Number(entry.totalScore) : null,
    duration: entry.duration,
    questionCount: entry.questionCount,
    createdAt: entry.createdAt || Date.now()
  }
  const next = [row, ...arr.filter((e) => e && e.sessionId !== row.sessionId)].slice(0, 50)
  try {
    localStorage.setItem(k, JSON.stringify(next))
  } catch (e) {
    console.warn('appendInterviewHistory', e)
  }
}

export function listInterviewHistory () {
  try {
    const raw = JSON.parse(localStorage.getItem(getInterviewHistoryKey()) || '[]')
    return Array.isArray(raw) ? raw : []
  } catch {
    return []
  }
}

export function loadReportBySessionId (sessionId) {
  if (!sessionId) return null
  try {
    const raw = localStorage.getItem(`ai_interview_report_${sessionId}`)
    return raw ? JSON.parse(raw) : null
  } catch {
    return null
  }
}
