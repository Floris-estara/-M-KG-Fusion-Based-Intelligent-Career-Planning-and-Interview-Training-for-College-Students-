require('dotenv').config();
const fs = require('fs');
const path = require('path');
const XLSX = require('xlsx');

const INPUT_PATH = process.env.JD_SOURCE_PATH || 'd:\\工作\\JAVAEECourseDesign\\a13基于AI的大学生职业规划智能体-JD采样数据 (1).csv';
const OUTPUT_SKILL = process.env.JD_SKILL_CANDIDATES || 'd:\\工作\\JAVAEECourseDesign\\skill_candidates.txt';
const OUTPUT_QUALITY = process.env.JD_QUALITY_CANDIDATES || 'd:\\工作\\JAVAEECourseDesign\\quality_candidates.txt';
const OUTPUT_JSON = process.env.JD_CANDIDATES_JSON || 'd:\\工作\\JAVAEECourseDesign\\jd_candidates_summary.json';
const maxRowsArg = process.argv.find(arg => arg.startsWith('--limit='));
const maxRows = maxRowsArg ? Number(maxRowsArg.split('=')[1]) : null;

function parseCsvLine(line) {
  const result = [];
  let current = '';
  let inQuotes = false;
  for (let i = 0; i < line.length; i++) {
    const ch = line[i];
    const next = line[i + 1];
    if (ch === '"') {
      if (inQuotes && next === '"') {
        current += '"';
        i++;
      } else {
        inQuotes = !inQuotes;
      }
    } else if (ch === ',' && !inQuotes) {
      result.push(current);
      current = '';
    } else {
      current += ch;
    }
  }
  result.push(current);
  return result;
}

function parseCsv(content) {
  content = String(content || '').replace(/^\uFEFF/, '');
  const rows = [];
  let current = '';
  let inQuotes = false;
  for (let i = 0; i < content.length; i++) {
    const ch = content[i];
    const next = content[i + 1];
    if (ch === '"') {
      if (inQuotes && next === '"') {
        current += '"';
        i++;
      } else {
        inQuotes = !inQuotes;
        current += ch;
      }
    } else if ((ch === '\n' || ch === '\r') && !inQuotes) {
      if (ch === '\r' && next === '\n') i++;
      if (current.trim()) rows.push(parseCsvLine(current));
      current = '';
    } else {
      current += ch;
    }
  }
  if (current.trim()) rows.push(parseCsvLine(current));
  return rows;
}

function loadRows(filePath) {
  const ext = path.extname(filePath).toLowerCase();
  if (ext === '.xlsx' || ext === '.xls') {
    const workbook = XLSX.readFile(filePath);
    const sheet = workbook.Sheets[workbook.SheetNames[0]];
    return XLSX.utils.sheet_to_json(sheet, { defval: '' });
  }
  const raw = fs.readFileSync(filePath, 'utf8');
  const rows = parseCsv(raw);
  const header = (rows[0] || []).map(v => String(v || '').trim().replace(/^\uFEFF/, ''));
  return rows.slice(1).map(row => {
    const obj = {};
    header.forEach((key, idx) => {
      obj[key] = row[idx] || '';
    });
    return obj;
  });
}

function stripHtml(text) {
  return String(text || '')
    .replace(/<br\s*\/?>/gi, '；')
    .replace(/<[^>]+>/g, ' ')
    .replace(/&nbsp;/gi, ' ')
    .replace(/[\t\r\n]+/g, ' ')
    .replace(/\s+/g, ' ')
    .trim();
}

function inc(map, key) {
  if (!key) return;
  map.set(key, (map.get(key) || 0) + 1);
}

function splitStructuredField(text) {
  return String(text || '')
    .split(/[、,，;；|/]/)
    .map(s => s.trim())
    .filter(Boolean);
}

function extractEnglishTechTokens(text) {
  const matches = stripHtml(text).match(/[A-Za-z][A-Za-z0-9.+#\-]{1,30}/g) || [];
  const stop = new Set(['and', 'or', 'the', 'with', 'for', 'of', 'to', 'you', 'we', 'api', 'web']);
  return matches
    .map(t => t.trim())
    .filter(t => !stop.has(t.toLowerCase()))
    .filter(t => /[A-Z]/.test(t) || /\d/.test(t) || ['java', 'python', 'mysql', 'oracle', 'linux', 'docker', 'redis', 'spring', 'vue', 'react'].includes(t.toLowerCase()));
}

function extractSkillPhrases(text) {
  const cleaned = stripHtml(text);
  const patterns = [
    /(?:熟悉|掌握|精通|了解|使用|负责)([^；。]{2,24}?)(?:开发|设计|实现|部署|测试|运维|维护|分析|建模|搭建|优化)/g,
    /(?:熟悉|掌握|精通|了解)([^；。]{1,20}?)(?:语言|框架|工具|软件|数据库|平台|规范|协议)/g,
    /([A-Za-z][A-Za-z0-9.+#\-]{1,20})/g
  ];
  const results = [];
  for (const pattern of patterns) {
    let m;
    while ((m = pattern.exec(cleaned)) !== null) {
      const phrase = (m[1] || m[0] || '').trim();
      if (phrase.length >= 2 && phrase.length <= 30) results.push(phrase);
    }
  }
  return results;
}

function extractQualityPhrases(text) {
  const cleaned = stripHtml(text);
  const matches = cleaned.match(/[\u4e00-\u9fa5]{2,12}(?:能力|意识|精神|素养|素质|心态|作风)/g) || [];
  const extra = [];
  const patterns = [
    /(?:具备|具有|拥有|保持)([^；。]{2,16}?)(?:能力|意识|精神|素养|素质)/g,
    /(?:工作|做事)([^；。]{1,10}?)(?:认真|细致|负责|严谨)/g
  ];
  for (const p of patterns) {
    let m;
    while ((m = p.exec(cleaned)) !== null) {
      extra.push((m[1] || '').trim());
    }
  }
  return [...matches, ...extra].filter(Boolean);
}

function normalizeSkill(token) {
  const map = {
    JS: 'JavaScript',
    Vue: 'Vue.js',
    HTML: 'HTML/CSS',
    CSS: 'HTML/CSS',
    Mysql: 'MySQL',
    Redis: 'Redis',
    Docker: 'Docker',
    Linux: 'Linux',
    Java: 'Java',
    Python: 'Python',
    Spring: 'Spring',
    'SpringBoot': 'Spring Boot',
    'Spring Boot': 'Spring Boot',
    Oracle: 'Oracle',
    React: 'React'
  };
  const t = String(token || '').trim();
  return map[t] || t;
}

function normalizeQuality(token) {
  return String(token || '')
    .replace(/^良好的?/, '')
    .replace(/^较强的?/, '')
    .replace(/^较好的?/, '')
    .replace(/^优秀的?/, '')
    .replace(/^具备/, '')
    .trim();
}

function sortMap(map, min = 2) {
  return [...map.entries()]
    .filter(([, count]) => count >= min)
    .sort((a, b) => b[1] - a[1] || a[0].localeCompare(b[0], 'zh-CN'));
}

function writeList(filePath, title, list) {
  const lines = [title, ...list.map(([k, v]) => `${k}\t${v}`)];
  fs.writeFileSync(filePath, lines.join('\n'), 'utf8');
}

function main() {
  const rows = loadRows(INPUT_PATH).slice(0, maxRows || undefined);
  const skillMap = new Map();
  const qualityMap = new Map();

  for (const row of rows) {
    const detail = stripHtml(row['岗位详情'] || row['岗位描述'] || row['JD'] || '');
    const structuredSkills = splitStructuredField(row['要求技能'] || row['技能要求'] || row['技能']);
    const structuredTools = splitStructuredField(row['要求工具'] || row['工具要求'] || row['工具']);
    const structuredQualities = splitStructuredField(row['要求软素质'] || row['软素质要求'] || row['软素质']);
    const majors = splitStructuredField(row['要求专业'] || row['专业要求'] || row['专业']);

    structuredSkills.map(normalizeSkill).forEach(s => inc(skillMap, s));
    structuredTools.map(normalizeSkill).forEach(s => inc(skillMap, s));
    majors.map(normalizeSkill).forEach(s => inc(skillMap, s));
    structuredQualities.map(normalizeQuality).forEach(q => inc(qualityMap, q));

    extractEnglishTechTokens(detail).map(normalizeSkill).forEach(s => inc(skillMap, s));
    extractSkillPhrases(detail).map(normalizeSkill).forEach(s => inc(skillMap, s));
    extractQualityPhrases(detail).map(normalizeQuality).forEach(q => inc(qualityMap, q));
  }

  const skills = sortMap(skillMap, 3);
  const qualities = sortMap(qualityMap, 3);

  writeList(OUTPUT_SKILL, 'skill\tfreq', skills);
  writeList(OUTPUT_QUALITY, 'quality\tfreq', qualities);
  fs.writeFileSync(OUTPUT_JSON, JSON.stringify({ input: INPUT_PATH, rowCount: rows.length, skills, qualities }, null, 2), 'utf8');

  console.log('候选词挖掘完成 ✅');
  console.log(`输入文件: ${INPUT_PATH}`);
  console.log(`处理行数: ${rows.length}`);
  console.log(`技能候选: ${skills.length}`);
  console.log(`软素质候选: ${qualities.length}`);
  console.log(`输出: ${OUTPUT_SKILL}`);
  console.log(`输出: ${OUTPUT_QUALITY}`);
}

main();
