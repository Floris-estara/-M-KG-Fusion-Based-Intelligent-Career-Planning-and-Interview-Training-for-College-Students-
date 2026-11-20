/**
 * 从 Boss 直聘完整数据集抽取 职业(careers) + 技能(skills) + 职业-技能映射(career_skills)
 * 输出 CSV 到 extracted/ 目录
 * 用法：node scripts/extract_career_skills.js
 */
const fs = require('fs');
const path = require('path');

const SRC = 'D:\\工作\\JAVAEECourseDesign\\Boss直聘招聘数据集.csv';
const OUT = path.join(__dirname, '..', 'extracted');

// ============ 技能关键词库（name=匹配词, canonical=规范名, cat=分类）============
const HARD_SKILLS = [
  // 编程语言
  ['Java', 'Java', '编程语言'], ['Python', 'Python', '编程语言'], ['Golang', 'Go', '编程语言'], ['Go', 'Go', '编程语言'],
  ['C++', 'C++', '编程语言'], ['C#', 'C#', '编程语言'], ['PHP', 'PHP', '编程语言'], ['Ruby', 'Ruby', '编程语言'],
  ['Scala', 'Scala', '编程语言'], ['Kotlin', 'Kotlin', '编程语言'], ['Swift', 'Swift', '编程语言'], ['Rust', 'Rust', '编程语言'],
  ['Shell', 'Shell', '编程语言'], ['C/C++', 'C/C++', '编程语言'],
  // 前端
  ['JavaScript', 'JavaScript', '前端技术'], ['TypeScript', 'TypeScript', '前端技术'], ['Vue', 'Vue.js', '前端技术'],
  ['React', 'React', '前端技术'], ['Angular', 'Angular', '前端技术'], ['Node.js', 'Node.js', '前端技术'],
  ['小程序', '小程序', '前端技术'], ['Flutter', 'Flutter', '前端技术'], ['HTML/CSS', 'HTML/CSS', '前端技术'], ['HTML', 'HTML/CSS', '前端技术'],
  // 后端框架
  ['Spring Cloud', 'Spring Cloud', '后端框架'], ['Spring Boot', 'Spring Boot', '后端框架'], ['Spring', 'Spring', '后端框架'],
  ['MyBatis', 'MyBatis', '后端框架'], ['Dubbo', 'Dubbo', '后端框架'], ['Netty', 'Netty', '后端框架'], ['微服务', '微服务', '后端框架'],
  // 数据库
  ['SQL Server', 'SQL Server', '数据库'], ['MySQL', 'MySQL', '数据库'], ['PostgreSQL', 'PostgreSQL', '数据库'],
  ['Oracle', 'Oracle', '数据库'], ['Redis', 'Redis', '数据库'], ['MongoDB', 'MongoDB', '数据库'],
  ['Elasticsearch', 'Elasticsearch', '数据库'], ['ClickHouse', 'ClickHouse', '数据库'], ['HBase', 'HBase', '数据库'],
  ['TiDB', 'TiDB', '数据库'], ['DB2', 'DB2', '数据库'], ['Doris', 'Doris', '数据库'], ['SQL', 'SQL', '数据库'],
  // 大数据
  ['Hadoop', 'Hadoop', '大数据'], ['HDFS', 'HDFS', '大数据'], ['Hive', 'Hive', '大数据'], ['Spark', 'Spark', '大数据'],
  ['Flink', 'Flink', '大数据'], ['Kafka', 'Kafka', '大数据'], ['ZooKeeper', 'ZooKeeper', '大数据'],
  ['RabbitMQ', 'RabbitMQ', '大数据'], ['RocketMQ', 'RocketMQ', '大数据'],
  ['数据仓库', '数据仓库', '大数据'], ['数据建模', '数据建模', '大数据'], ['数据治理', '数据治理', '大数据'],
  ['ETL', 'ETL', '大数据'], ['大数据', '大数据', '大数据'],
  // 数据分析
  ['数据分析', '数据分析', '数据分析'], ['数据挖掘', '数据挖掘', '数据分析'], ['数据可视化', '数据可视化', '数据分析'],
  ['帆软报表', '帆软报表', '数据分析'], ['BI报表', 'BI报表', '数据分析'], ['BI', 'BI报表', '数据分析'],
  // 人工智能
  ['机器学习', '机器学习', '人工智能'], ['深度学习', '深度学习', '人工智能'], ['自然语言处理', 'NLP', '人工智能'], ['NLP', 'NLP', '人工智能'],
  ['计算机视觉', '计算机视觉', '人工智能'], ['图像算法', '图像算法', '人工智能'], ['推荐算法', '推荐算法', '人工智能'],
  ['搜索算法', '搜索算法', '人工智能'], ['大模型', '大模型', '人工智能'], ['LLM', 'LLM', '人工智能'],
  ['PyTorch', 'PyTorch', '人工智能'], ['TensorFlow', 'TensorFlow', '人工智能'], ['强化学习', '强化学习', '人工智能'],
  ['知识图谱', '知识图谱', '人工智能'], ['语音识别', '语音识别', '人工智能'], ['人工智能', '人工智能', '人工智能'],
  // 运维/DevOps
  ['Kubernetes', 'Kubernetes', '运维/DevOps'], ['K8s', 'Kubernetes', '运维/DevOps'], ['Docker', 'Docker', '运维/DevOps'],
  ['Linux', 'Linux', '运维/DevOps'], ['Nginx', 'Nginx', '运维/DevOps'], ['Jenkins', 'Jenkins', '运维/DevOps'],
  ['Git', 'Git', '运维/DevOps'], ['CI/CD', 'CI/CD', '运维/DevOps'], ['Ansible', 'Ansible', '运维/DevOps'],
  ['云计算', '云计算', '运维/DevOps'], ['AWS', 'AWS', '运维/DevOps'], ['阿里云', '阿里云', '运维/DevOps'], ['腾讯云', '腾讯云', '运维/DevOps'],
  ['运维', '运维', '运维/DevOps'],
  // 测试
  ['自动化测试', '自动化测试', '测试'], ['功能测试', '功能测试', '测试'], ['接口测试', '接口测试', '测试'],
  ['性能测试', '性能测试', '测试'], ['Selenium', 'Selenium', '测试'], ['Appium', 'Appium', '测试'],
  ['JMeter', 'JMeter', '测试'], ['Postman', 'Postman', '测试'], ['测试用例', '测试用例', '测试'], ['软件测试', '软件测试', '测试'],
  // 安全
  ['网络安全', '网络安全', '安全'], ['渗透测试', '渗透测试', '安全'], ['信息安全', '信息安全', '安全'],
  ['等保', '等保', '安全'], ['攻防', '攻防', '安全'],
  // 游戏
  ['Unity', 'Unity', '游戏'], ['UE4', 'Unreal', '游戏'], ['UE5', 'Unreal', '游戏'], ['Cocos', 'Cocos', '游戏'],
  ['游戏引擎', '游戏引擎', '游戏'], ['游戏开发', '游戏开发', '游戏'],
  // 移动端
  ['Android', 'Android', '移动端'], ['iOS', 'iOS', '移动端'], ['鸿蒙', '鸿蒙', '移动端'], ['移动端', '移动端', '移动端'],
  // 嵌入式/硬件
  ['嵌入式', '嵌入式', '嵌入式/硬件'], ['单片机', '单片机', '嵌入式/硬件'], ['STM32', 'STM32', '嵌入式/硬件'],
  ['RTOS', 'RTOS', '嵌入式/硬件'], ['FPGA', 'FPGA', '嵌入式/硬件'], ['驱动开发', '驱动开发', '嵌入式/硬件'],
  // 区块链
  ['区块链', '区块链', '区块链'], ['智能合约', '智能合约', '区块链'], ['Solidity', 'Solidity', '区块链'],
  // GIS
  ['GIS', 'GIS', 'GIS'], ['ArcGIS', 'ArcGIS', 'GIS'], ['地图', 'GIS', 'GIS'],
  // 设计
  ['Figma', 'Figma', '设计'], ['UI设计', 'UI设计', '设计'], ['UX', 'UX设计', '设计'], ['Axure', 'Axure', '设计'],
  ['Photoshop', 'Photoshop', '设计'], ['Sketch', 'Sketch', '设计'], ['平面设计', '平面设计', '设计'], ['视觉设计', '视觉设计', '设计'],
  // 产品/管理
  ['产品经理', '产品经理', '产品/管理'], ['需求分析', '需求分析', '产品/管理'], ['项目管理', '项目管理', '产品/管理'],
  ['产品设计', '产品设计', '产品/管理'], ['原型设计', '原型设计', '产品/管理'],
  // 架构
  ['架构设计', '架构设计', '架构'], ['系统设计', '系统设计', '架构'], ['高并发', '高并发', '架构'],
  ['分布式', '分布式', '架构'], ['中台', '中台', '架构'],
];

const SOFT_SKILLS = [
  ['沟通能力', '沟通能力'], ['团队协作', '团队协作'], ['团队合作', '团队协作'], ['责任心', '责任心'],
  ['认真负责', '责任心'], ['抗压能力', '抗压能力'], ['学习能力', '学习能力'], ['执行力', '执行力'],
  ['逻辑思维', '逻辑思维'], ['分析能力', '分析能力'], ['表达能力', '表达能力'], ['协调能力', '协调能力'],
  ['创新能力', '创新能力'], ['动手能力', '动手能力'], ['问题解决', '问题解决能力'], ['稳定性', '稳定性'],
  ['主动性', '主动性'], ['领导力', '领导力'], ['自驱力', '自驱力'], ['组织能力', '组织能力'], ['时间管理', '时间管理'],
];

// ============ CSV 解析 ============
function parseCSV(text) {
  const rows = []; let row = [], cur = '', inQ = false;
  for (let i = 0; i < text.length; i++) {
    const c = text[i];
    if (inQ) { if (c === '"') { if (text[i + 1] === '"') { cur += '"'; i++; } else inQ = false; } else cur += c; }
    else { if (c === '"') inQ = true; else if (c === ',') { row.push(cur); cur = ''; } else if (c === '\n') { row.push(cur); rows.push(row); row = []; cur = ''; } else if (c !== '\r') cur += c; }
  }
  if (cur !== '' || row.length) { row.push(cur); rows.push(row); }
  return rows;
}

// ============ 职位名规范化 ============
const VARIANT_MAP = {
  // 前端
  '前端开发工程师': '前端开发工程师', '前端开发': '前端开发工程师', 'web前端': '前端开发工程师', '前端工程师': '前端开发工程师', 'JavaScript': '前端开发工程师',
  // 后端
  '后端开发工程师': '后端开发工程师', '后端开发': '后端开发工程师', '后端工程师': '后端开发工程师', '后端研发工程师': '后端开发工程师', '资深后端开发工程师': '后端开发工程师',
  // Java
  'Java开发工程师': 'Java开发工程师', 'java开发': 'Java开发工程师', 'Java后端开发工程师': 'Java开发工程师', 'Java': 'Java开发工程师', 'java': 'Java开发工程师',
  // 全栈
  '全栈开发工程师': '全栈开发工程师', '全栈工程师': '全栈开发工程师',
  // 测试
  '测试工程师': '测试工程师', '软件测试工程师': '测试工程师', '功能测试': '测试工程师', '自动化测试工程师': '测试工程师', '自动化测试': '测试工程师',
  '硬件测试工程师': '测试工程师', '硬件测试': '测试工程师', '游戏测试工程师': '测试工程师', '游戏测试': '测试工程师',
  '测试开发工程师': '测试开发工程师', '测试开发': '测试开发工程师',
  // 数据
  '数据开发工程师': '数据开发工程师', '数据开发': '数据开发工程师', '数据工程师': '数据开发工程师', '数据采集': '数据开发工程师',
  '大数据开发工程师': '大数据开发工程师', '高级大数据开发工程师': '大数据开发工程师', '大数据开发': '大数据开发工程师',
  '数据仓库工程师': '数据仓库工程师', '数据仓库开发工程师': '数据仓库工程师', '数据仓库': '数据仓库工程师',
  '数据架构师': '数据架构师', '大数据架构师': '数据架构师', '大数据平台架构师': '数据架构师',
  '数据治理工程师': '数据治理工程师', '数据治理': '数据治理工程师', '数据治理专家': '数据治理工程师',
  '数据挖掘工程师': '数据挖掘工程师', '数据挖掘': '数据挖掘工程师',
  '数据标注/AI训练师': '数据标注/AI训练师', '机器人数据采集': '数据标注/AI训练师',
  '数据分析师': '数据分析师', 'python数据分析师': '数据分析师', '数据分析': '数据分析师',
  // 算法
  '算法工程师': '算法工程师', '规控算法工程师': '算法工程师', '自动驾驶算法工程师': '算法工程师', '自动驾驶系统工程师': '算法工程师',
  'SLAM算法工程师': '算法工程师', 'slam算法工程师': '算法工程师', '机器人slam算法工程师': '算法工程师',
  '大模型算法工程师': '大模型算法工程师', '大模型算法': '大模型算法工程师',
  '机器学习工程师': '机器学习工程师', '机器学习算法工程师': '机器学习工程师', '机器学习': '机器学习工程师',
  'NLP算法工程师': 'NLP算法工程师', '自然语言处理算法工程师': 'NLP算法工程师', '自然语言处理算法': 'NLP算法工程师',
  '推荐算法工程师': '推荐算法工程师', '推荐算法专家': '推荐算法工程师', '高级推荐算法工程师': '推荐算法工程师', '推荐算法': '推荐算法工程师',
  '图像算法工程师': '图像算法工程师', '图像算法': '图像算法工程师',
  '搜索算法工程师': '搜索算法工程师', '搜索算法专家': '搜索算法工程师', '搜索算法': '搜索算法工程师',
  '语音算法工程师': '语音算法工程师', '语音算法': '语音算法工程师', '语音算法实习生': '语音算法工程师',
  '深度学习': '深度学习工程师',
  // 运维/网络/系统
  '运维工程师': '运维工程师', '运维开发工程师': '运维开发工程师',
  '网络安全工程师': '网络安全工程师', '网络安全运维工程师': '网络安全工程师', '渗透测试工程师': '网络安全工程师', '网络安全': '网络安全工程师',
  '网络工程师': '网络工程师', '高级网络工程师': '网络工程师', '中级网络工程师': '网络工程师',
  '系统工程师': '系统工程师', '系统管理员': '系统工程师',
  '架构师': '架构师', '系统架构师': '架构师',
  // 语言
  'PHP开发工程师': 'PHP开发工程师', 'PHP工程师': 'PHP开发工程师', 'PHP': 'PHP开发工程师', 'php开发工程师': 'PHP开发工程师',
  'Golang开发工程师': 'Golang开发工程师', 'golang开发工程师': 'Golang开发工程师', 'go开发工程师': 'Golang开发工程师', 'Golang工程师': 'Golang开发工程师', 'Go开发工程师': 'Golang开发工程师', 'golang开发': 'Golang开发工程师',
  'Python开发工程师': 'Python开发工程师', 'python开发工程师': 'Python开发工程师', 'Python': 'Python开发工程师',
  '.NET开发工程师': '.NET开发工程师', '.NET工程师': '.NET开发工程师', '.NET': '.NET开发工程师',
  'C/C++开发工程师': 'C/C++开发工程师', 'C/C++': 'C/C++开发工程师',
  // 移动
  'iOS开发工程师': 'iOS开发工程师', 'ios开发工程师': 'iOS开发工程师', '高级ios开发工程师': 'iOS开发工程师', 'iOS': 'iOS开发工程师',
  'Android开发工程师': 'Android开发工程师', '安卓开发工程师': 'Android开发工程师', 'Android': 'Android开发工程师',
  '鸿蒙开发工程师': '鸿蒙开发工程师', '鸿蒙开发': '鸿蒙开发工程师',
  // 游戏
  '游戏开发工程师': '游戏开发工程师', 'Cocos游戏开发工程师': '游戏开发工程师', 'cocos开发工程师': '游戏开发工程师', 'cocos游戏开发': '游戏开发工程师',
  'UE4技术美术': '游戏开发工程师', 'UE4地编': '游戏开发工程师', '技术美术': '游戏开发工程师', '游戏开发': '游戏开发工程师',
  // 爬虫
  '爬虫工程师': '爬虫工程师', '高级爬虫工程师': '爬虫工程师', 'python爬虫工程师': '爬虫工程师',
  // GIS
  'GIS开发工程师': 'GIS开发工程师', 'GIS工程师': 'GIS开发工程师', 'gis开发工程师': 'GIS开发工程师',
  // 区块链
  '区块链工程师': '区块链工程师', '区块链开发工程师': '区块链工程师', '区块链': '区块链工程师',
  // 其他
  '项目经理': '项目经理', '软件项目经理': '项目经理',
  '高性能计算工程师': '高性能计算工程师',
  '音视频开发工程师': '音视频开发工程师', '语音/视频/图形开发': '音视频开发工程师',
  '光伏系统工程师': '光伏系统工程师',
  'DBA': 'DBA',
  '嵌入式工程师': '嵌入式工程师', '嵌入式': '嵌入式工程师',
  '产品经理': '产品经理',
  // 补充剩余变体
  'Java后端开发': 'Java开发工程师', '服务端开发工程师': '后端开发工程师', 'web服务端开发工程师': '后端开发工程师',
  'python后端开发工程师': '后端开发工程师', '后端服务端开发': '后端开发工程师',
  '数据库工程师': 'DBA', '数据库运维工程师': 'DBA', '数据库管理员': 'DBA',
  '安全工程师': '网络安全工程师',
  'unity3d游戏开发工程师': '游戏开发工程师', 'cocos小游戏开发工程师': '游戏开发工程师', 'unity3d游戏开发': '游戏开发工程师',
  '功能测试工程师': '测试工程师', 'Web前端': '前端开发工程师', 'web前端开发工程师': '前端开发工程师',
  '嵌入式软件工程师': '嵌入式工程师', '嵌入式硬件工程师': '嵌入式工程师',
};

function normalizeTitle(raw) {
  let t = (raw || '').trim();
  t = t.replace(/[（(【\[].*?[）)】\]]/g, ''); // 去括号内容
  t = t.replace(/(急聘|诚聘|高薪|双休|大厂|上市|线下面试|提升自身价值的平台|接受无经验)/g, '');
  t = t.replace(/\s+/g, '').trim();
  if (!t) return '';
  // 剥掉等级前缀
  t = t.replace(/^(高级|资深|中级|初级|助理|见习|首席)/, '');
  // 剥掉尾部杂词
  t = t.replace(/(实习生|专员|岗)$/, '');
  t = t.replace(/[，,、/·]$/, '');
  if (VARIANT_MAP[t]) t = VARIANT_MAP[t];
  return t;
}

// ============ 技能抽取（最长优先 + 区间占用，避免 Java 命中 JavaScript）============
function extractSkills(text, keywordList) {
  const found = new Set();
  const sorted = keywordList.slice().sort((a, b) => b[0].length - a[0].length);
  const consumed = [];
  for (const [kw, canonical] of sorted) {
    let idx = text.indexOf(kw);
    while (idx !== -1) {
      const overlap = consumed.some(([s, e]) => idx < e && idx + kw.length > s);
      if (!overlap) { found.add(canonical); consumed.push([idx, idx + kw.length]); }
      idx = text.indexOf(kw, idx + 1);
    }
  }
  return [...found];
}

// ============ 薪资解析 ============
function parseSalary(raw) {
  const s = (raw || '').replace(/·\d+薪/g, '').replace(/\s/g, '');
  const m = s.match(/(\d+)-(\d+)([kK万])/);
  if (m) {
    let a = Number(m[1]), b = Number(m[2]);
    if (m[3] === '万') { a *= 10; b *= 10; }
    return { min: a, max: b };
  }
  const single = s.match(/(\d+)([kK])/);
  if (single) return { min: Number(single[1]), max: Number(single[1]) };
  return null;
}

// ============ 主流程 ============
const rows = parseCSV(fs.readFileSync(SRC, 'utf8'));
const h = rows[0].map((s) => s.replace(/^\uFEFF/, ''));
const data = rows.slice(1);
const ti = h.indexOf('职位名称'), si = h.indexOf('技能要求'), ii = h.indexOf('公司行业'), pi = h.indexOf('薪资');

// 统计：career -> { count, skills:{name:count}, salaries:[], industry:{} }
const careerMap = new Map();
for (const r of data) {
  const title = normalizeTitle(r[ti]);
  if (!title) continue;
  const skillText = (r[si] || '');
  const hard = extractSkills(skillText, HARD_SKILLS);
  const soft = extractSkills(skillText, SOFT_SKILLS.map(([n, c]) => [n, c]));
  const sal = parseSalary(r[pi]);
  const ind = (r[ii] || '').trim();

  let c = careerMap.get(title);
  if (!c) { c = { count: 0, skills: new Map(), salaries: [], industry: {} }; careerMap.set(title, c); }
  c.count++;
  for (const s of hard) c.skills.set(s, (c.skills.get(s) || 0) + 1);
  for (const s of soft) c.skills.set(s, (c.skills.get(s) || 0) + 1);
  if (sal) c.salaries.push(sal);
  if (ind) c.industry[ind] = (c.industry[ind] || 0) + 1;
}

// 取职业（按岗位数，设门槛砍掉长尾噪音）
const MIN_COUNT = 15;
const sortedCareers = [...careerMap.entries()]
  .filter(([, c]) => c.count >= MIN_COUNT)
  .sort((a, b) => b[1].count - a[1].count);

// 汇总技能表
const skillSet = new Map(); // canonical -> { type, cat }
const allHard = new Map(HARD_SKILLS.map(([, c, cat]) => [c, { type: '硬技能', cat }]));
const allSoft = new Map(SOFT_SKILLS.map(([, c]) => [c, { type: '软技能', cat: '通用素质' }]));
for (const [title, c] of sortedCareers) {
  for (const s of c.skills.keys()) {
    if (allHard.has(s)) skillSet.set(s, allHard.get(s));
    else if (allSoft.has(s)) skillSet.set(s, allSoft.get(s));
    else skillSet.set(s, { type: '硬技能', cat: '其他' });
  }
}

// 生成 CSV
function esc(v) { v = String(v ?? ''); return /[",\n]/.test(v) ? '"' + v.replace(/"/g, '""') + '"' : v; }
function writeCsv(name, header, lines) {
  const content = [header.join(',')].concat(lines.map((l) => l.map(esc).join(','))).join('\n');
  fs.mkdirSync(OUT, { recursive: true });
  fs.writeFileSync(path.join(OUT, name), '\uFEFF' + content, 'utf8');
  console.log(`写出 ${name}: ${lines.length} 行`);
}

// careers.csv
const careersLines = sortedCareers.map(([title, c], i) => {
  const topInd = Object.entries(c.industry).sort((a, b) => b[1] - a[1])[0]?.[0] || '';
  const trend = c.count >= 150 ? '高速增长' : c.count >= 50 ? '稳定发展' : '一般';
  let salRange = '';
  if (c.salaries.length) {
    const mins = c.salaries.map((s) => s.min).sort((a, b) => a - b);
    const maxs = c.salaries.map((s) => s.max).sort((a, b) => a - b);
    const mid = (a) => a[Math.floor(a.length / 2)];
    salRange = `${mid(mins)}k-${mid(maxs)}k`;
  }
  return [i + 1, title, topInd, `负责${title}相关工作`, salRange, trend];
});
writeCsv('careers.csv', ['id', 'career_name', 'industry', 'description', 'salary_range', 'demand_trend'], careersLines);

// skills.csv
const skillsLines = [...skillSet.entries()].map(([name, meta], i) => [i + 1, name, meta.type, meta.cat, `${name}相关能力`]);
writeCsv('skills.csv', ['id', 'skill_name', 'skill_type', 'category', 'description'], skillsLines);

// career_skills.csv（重要度按技能在该职业出现的占比映射 3高/2中/1低）
const skillId = new Map([...skillSet.keys()].map((n, i) => [n, i + 1]));
let csLines = [];
for (const [title] of sortedCareers) {
  const c = careerMap.get(title);
  const total = c.count;
  const careerId = careersLines.findIndex((l) => l[1] === title) + 1;
  const ranked = [...c.skills.entries()].sort((a, b) => b[1] - a[1]).slice(0, 12);
  for (const [s, freq] of ranked) {
    const ratio = freq / total;
    const importance = ratio >= 0.5 ? 3 : ratio >= 0.25 ? 2 : 1;
    csLines.push([careerId, skillId.get(s), importance, importance === 3 ? '熟练' : importance === 2 ? '掌握' : '了解']);
  }
}
writeCsv('career_skills.csv', ['career_id', 'skill_id', 'importance', 'required_proficiency'], csLines);

console.log(`\n完成：职业 ${careersLines.length}、技能 ${skillSet.size}、映射 ${csLines.length}`);
