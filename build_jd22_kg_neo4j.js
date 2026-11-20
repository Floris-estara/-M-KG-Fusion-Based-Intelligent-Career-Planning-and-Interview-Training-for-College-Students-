/**
 * JD 岗位知识图谱（Job / City / SkillTag / Major …），以岗位 code 为唯一键；name 可重复。
 * 写入 searchTitle 供 server.js 精确匹配；完成后运行 npm run bridge:kg 与（可选）MySQL 迁移。
 */
require('dotenv').config();
const fs=require('fs'),path=require('path'),neo4j=require('neo4j-driver'),XLSX=require('xlsx');
const graphNorm = require('./neo4j_graph_utils');
const DC='d:\\工作\\JAVAEECourseDesign\\a13基于AI的大学生职业规划智能体-JD采样数据 (1).csv',DX='d:\\工作\\JAVAEECourseDesign\\data22.xlsx';
const SOURCE=process.env.JD_SOURCE_PATH||(fs.existsSync(DX)?DX:DC),URI=process.env.NEO4J_URI||'bolt://localhost:7687',USER=process.env.NEO4J_USER||'neo4j',PWD=process.env.NEO4J_PASSWORD||'neo4j123456';
const RESET=process.argv.includes('--reset'),LIM=(process.argv.find(a=>a.startsWith('--limit='))||'').split('=')[1];
const SK=['Java','Python','JavaScript','JS','Vue','Vue.js','React','HTML','CSS','MySQL','Oracle','SQL','Spring Boot','Spring','Redis','Docker','Linux','Git','C','C++','C#','Go','Android','iOS','测试','自动化测试','功能测试','接口测试','数据库','数据分析','机器学习','深度学习','NLP','计算机视觉','CAD','PLM','MES','AUTOSAR','CAN','HPLC','NGS','ArcGIS','CASS','COBOL','VB.NET'];
const QK=['沟通能力','团队协作','团队合作','责任心','认真负责','抗压能力','学习能力','执行力','逻辑思维','分析能力','表达能力','协调能力','创新能力','动手能力','严谨细致','细心','主动性','合作精神','问题解决','稳定性','人际关系','分享精神','服务意识','自驱力'];
const nz=t=>String(t).replace(/[一二三四五六七八九十]/g,s=>({一:'1',二:'2',三:'3',四:'4',五:'5',六:'6',七:'7',八:'8',九:'9',十:'10'})[s]||s),d=a=>[...new Set(a.filter(Boolean))],sp=t=>String(t||'').split(/[、,，;；|/]/).map(s=>s.trim()).filter(Boolean),html=t=>String(t||'').replace(/<br\s*\/?>/gi,'；').replace(/<[^>]+>/g,' ').replace(/&nbsp;/gi,' ').replace(/[\t\r\n]+/g,' ').replace(/\s+/g,' ').trim();
function pl(l){let r=[],c='',q=false;for(let i=0;i<l.length;i++){let ch=l[i],n=l[i+1];if(ch==='"'){if(q&&n==='"'){c+='"';i++;}else q=!q}else if(ch===','&&!q){r.push(c);c='';}else c+=ch}r.push(c);return r}
function pc(x){x=String(x||'').replace(/^\uFEFF/,'');let r=[],c='',q=false;for(let i=0;i<x.length;i++){let ch=x[i],n=x[i+1];if(ch==='"'){if(q&&n==='"'){c+='"';i++;}else{q=!q;c+=ch}}else if((ch==='\n'||ch==='\r')&&!q){if(ch==='\r'&&n==='\n')i++;if(c.trim())r.push(pl(c));c=''}else c+=ch}if(c.trim())r.push(pl(c));return r}
function load(f){let e=path.extname(f).toLowerCase();if(e==='.xlsx'||e==='.xls'){let wb=XLSX.readFile(f);return XLSX.utils.sheet_to_json(wb.Sheets[wb.SheetNames[0]],{defval:''})}let rows=pc(fs.readFileSync(f,'utf8')),h=(rows[0]||[]).map(v=>String(v||'').trim().replace(/^\uFEFF/,''));return rows.slice(1).map(row=>Object.fromEntries(h.map((k,i)=>[k,row[i]||''])))}
function ns(v){v=String(v||'').trim().replace(/^熟悉|^掌握|^精通|^了解|^使用/,'').replace(/开发经验|项目经验|相关经验/g,'').trim();return({JS:'JavaScript',Vue:'Vue.js','Vue2':'Vue.js','Vue3':'Vue.js',HTML:'HTML/CSS',CSS:'HTML/CSS',SQL:'SQL/数据库',数据库:'SQL/数据库',SpringBoot:'Spring Boot','SpringMVC':'Spring MVC','Node':'Node.js','NodeJS':'Node.js','NodeJs':'Node.js','Golang':'Go','Mysql':'MySQL','Postgre':'PostgreSQL','Oracle DB':'Oracle','Redis缓存':'Redis','AI':'人工智能','ML':'机器学习','NLP':'自然语言处理','CV':'计算机视觉','PyTorch':'Pytorch','TensorFlow':'Tensorflow','Docker容器':'Docker'})[v]||v}
function nq(v){return String(v||'').replace(/^良好的?|^较强的?|^较好的?|^优秀的?|^具备|^具有|^较强|^良好/,'').replace(/团队合作|合作精神|团队协作能力/g,'团队协作').replace(/认真负责|责任意识/g,'责任心').replace(/表达能力|协调能力|交流能力/g,'沟通能力').replace(/严谨细致|严谨性/g,'细心').replace(/问题解决|解决问题能力/g,'问题解决能力').replace(/学习主动性|主动学习能力/g,'学习能力').replace(/自我驱动|自我驱动力/g,'自驱力').replace(/抗压性/g,'抗压能力').trim()}
const nm=v=>String(v||'').replace(/等相关专业|相关专业|及相关专业|等专业|专业背景/g,'').replace(/、|,|，/g,'/').trim();
function mc(v){v=String(v||'');if(/计算机科学与技术|软件工程|网络工程|信息安全/.test(v))return'计算机类';if(/电子信息工程|通信工程/.test(v))return'电子信息类';if(/自动化/.test(v))return'自动化类';if(/临床医学|口腔医学|药学/.test(v))return'医学类';return'其他专业类'}
function cat(n){n=String(n||'');if(/前端|后端|Java|开发|全栈|软件|测试|运维|算法|AI|数据/.test(n))return'IT/互联网';if(/医生|医学|检验|药|护理|康复/.test(n))return'医疗健康';if(/科研|研究员/.test(n))return'科研';if(/实施|技术支持|售前|售后/.test(n))return'实施/技术支持';if(/产品|运营|市场|商务/.test(n))return'产品/运营/市场';return'其他'}
function eks(t){t=html(t);let f=[];for(let k of SK)if(new RegExp(k.replace(/[.*+?^${}()|[\]\\]/g,'\\$&'),'i').test(t))f.push(k);return d(f.map(ns))}
function ekq(t){t=html(t);let f=[];for(let k of QK)if(t.includes(k))f.push(k);return d(f.map(nq))}
function eps(t){t=html(t);let r=[],ps=[/(?:熟悉|掌握|精通|了解|使用)([^；。]{1,20}?)(?:语言|框架|工具|软件|数据库|平台|规范|协议)/g,/([A-Za-z][A-Za-z0-9.+#\-]{1,25})/g];for(let p of ps){let m;while((m=p.exec(t))!==null){let x=ns((m[1]||m[0]||'').trim());if(x.length>=2&&x.length<=30)r.push(x)}}return d(r)}
const epq=t=>d((((html(t).match(/[\u4e00-\u9fa5]{2,12}(?:能力|意识|精神|素养|素质|心态|作风)/g))||[]).map(nq)));
function edu(t,r){let s=String(r['学历要求']||r['要求学历']||r['学历']||'').trim();if(s)return s;t=html(t);if(/博士(研究生)?/i.test(t))return'博士';if(/硕士(研究生)?/i.test(t))return'硕士';if(/本科|学士|大学本科/i.test(t))return'本科';if(/大专|专科/i.test(t))return'大专';if(/中专|中技/i.test(t))return'中专/中技';return'未明确'}
function exp(t,r){let s=String(r['经验要求']||r['工作经验']||r['经验']||'').trim();if(s)return s;t=html(t);let m=t.match(/([一二三四五六七八九十0-9]+)年以上/);if(m)return`${nz(m[1])}年以上`;m=t.match(/([一二三四五六七八九十0-9]+)-([一二三四五六七八九十0-9]+)年/);if(m)return`${nz(m[1])}-${nz(m[2])}年`;m=t.match(/([0-9]+)年工作经验/);if(m)return`${m[1]}年经验`;if(/经验不限|不限经验|无经验|应届|校招|实习生|接受应届/.test(t))return'经验不限/应届';return'未明确'}
const sal=r=>{let s=String(r['薪资范围']||r['薪资']||'').trim();return s?s.replace(/\s+/g,''):'未明确'};
function loc(t){t=String(t||'').trim();if(!t)return{city:'未知城市',district:'未知地区',full:'未知城市-未知地区'};let[c,d]=t.split('-');c=(c||'').replace(/\s+/g,'').trim()||'未知城市';d=(d&&String(d).trim()&&d!=='None')?String(d).replace(/\s+/g,'').trim():'未知地区';return{city:c,district:d,full:`${c}-${d}`}}
const skl=(dt,r)=>d([...sp(r['要求技能']||r['技能要求']||r['技能']).map(ns),...sp(r['要求工具']||r['工具要求']||r['工具']).map(ns),...eks(dt),...eps(dt)]),qly=(dt,r)=>d([...sp(r['要求软素质']||r['软素质要求']||r['软素质']).map(nq),...ekq(dt),...epq(dt)]),mjr=(dt,r)=>d([...sp(r['要求专业']||r['专业要求']||r['专业']).map(nm),...(((html(dt).match(/[\u4e00-\u9fa5/]{2,16}相关专业/g))||[]).map(nm))]);

/** 证书名规范化（去空格、截断过长） */
function ncert(v){let t=String(v||'').replace(/\s+/g,'').replace(/证书$/,'证').trim();return t.length>36?t.slice(0,36):t}

/**
 * 从 JD 文本挖掘证书/资格要求（与 a13 CSV「岗位详情」字段配合）
 * 覆盖：常见资格关键词、日语/英语等级、行业认证、regex 抓取「××证」等
 */
function ekc(dt){
  const h=html(dt);if(!h)return[];
  const out=new Set();
  const push=(x)=>{const n=ncert(x);if(n&&n.length>=2&&n.length<=40)out.add(n)};
  const builtin=[
    '英语四级','英语六级','专业四级','专业八级','CET-4','CET-6','TEM-4','TEM-8',
    '雅思','托福','GRE','GMAT','BEC',
    '日语N1','日语N2','日语N3','日语N4','日语N5','JLPT','日语能力',
    '大学英语四级','大学英语六级',
    '普通话证书','普通话等级','教师资格证','教师资格',
    '计算机等级','计算机二级','计算机三级','软考','系统集成项目管理工程师','信息系统项目管理师',
    'PMP','ACP','NPDP',
    '注册会计师','CPA','税务师','证券从业资格','基金从业资格','银行从业资格','期货从业资格',
    '法律职业资格','律师执业证','司法考试',
    '建造师','一级建造师','二级建造师','造价工程师','监理工程师','注册安全工程师',
    '执业医师资格证','执业药师资格证','护士执业证','医师资格证',
    '驾驶证','机动车驾驶证',
    '电工证','特种作业操作证','登高证','焊工证',
    'HCIE','HCNP','HCIP','CCIE','CCNP','CCNA','RHCE','RHCSA','OCP','OCA',
    'Oracle认证','思科认证','华为认证',
    '测绘资质','测绘工程师',
    '健康证','食品健康证',
    '毕业证','学位证','学信网','双证',
    'ISO9001内审员','内审员资格'
  ];
  for(const k of builtin){if(h.includes(k)||new RegExp(k.replace(/[.*+?^${}()|[\]\\]/g,'\\$&'),'i').test(h))push(k);}
  let m;const reN=/日语\s*N\s*([1-5])/gi;while((m=reN.exec(h))!==null)push('日语N'+m[1]);
  if(/CET[-\s]?4|四级(?!级口)/i.test(h))push('英语四级/CET-4');
  if(/CET[-\s]?6|六级(?!级口)/i.test(h))push('英语六级/CET-6');
  if(/资格认证|持证上岗|须持有|需持有|必须持有|要求持有/.test(h)&&out.size===0)push('岗位提及持证/资格要求');
  const bad=/保证书|说明书|合同|协议|承诺函|责任书|告知书|知情同意/;
  const reZ=/([\u4e00-\u9fa5A-Za-z0-9·\-\.]{2,18}证)(?:书)?/g;while((m=reZ.exec(h))!==null){if(!bad.test(m[1]))push(m[1]);}
  if(/通过[^。；]{0,20}(?:IT|Oracle|SQLserver|思科|华为)[^。；]{0,12}(?:认证|资格)/.test(h))push('行业资格认证（文本提及）');
  return d([...out].map(ncert)).slice(0, 24);
}

/**
 * 实习能力/实习相关要求维度（非评分，为可查询标签）
 */
function ein(dt){
  const h=html(dt);if(!h)return[];
  const tags=[];
  const add=(x)=>{if(x&&!tags.includes(x))tags.push(x)};
  if(/全职实习|顶岗实习|实习\s*\d+\s*个月|实习期|实习至少|实习不少于|可实习\s*\d+|实习\s*6\s*个月|实习\s*3\s*个月/.test(h))add('明确实习时长或实习期');
  if(/招实习生|实习岗位|实习职位|实习招聘|实习生岗位|招(?:纳)?实习/.test(h))add('招聘实习生/实习岗');
  if(/实习经历|实习经验|有\s*\d+\s*(?:段)?实习|相关实习|企业实习|项目实习/.test(h))add('要求具备实习或实践经历');
  if(/在校实习|在校生|寒假实习|暑假实习|日常实习/.test(h))add('面向在校生实习');
  if(/转正实习|实习转正|优秀实习生转正/.test(h))add('实习可转正');
  if(/应届|校招|应届生|毕业生|202[3-9]\s*届|毕业(?:于)?\s*20/.test(h)&&!/实习经历|实习经验/.test(h))add('应届/校招相关');
  if(/无经验|经验不限|不限经验|接受应届|欢迎应届|有无经验均可/.test(h)&&!/实习经历|实习经验|实习经历优先/.test(h))add('无强制实习/经验要求');
  return tags.slice(0,12);
}
async function constraints(s){
  const stmts=[
    'CREATE CONSTRAINT job_code_unique IF NOT EXISTS FOR (j:Job) REQUIRE j.code IS UNIQUE',
    'CREATE CONSTRAINT location_full_unique IF NOT EXISTS FOR (l:Location) REQUIRE l.fullName IS UNIQUE',
    'CREATE CONSTRAINT city_name_unique IF NOT EXISTS FOR (c:City) REQUIRE c.name IS UNIQUE',
    'CREATE CONSTRAINT category_name_unique IF NOT EXISTS FOR (c:JobCategory) REQUIRE c.name IS UNIQUE',
    'CREATE CONSTRAINT skill_name_unique IF NOT EXISTS FOR (s:SkillTag) REQUIRE s.name IS UNIQUE',
    'CREATE CONSTRAINT quality_name_unique IF NOT EXISTS FOR (q:Quality) REQUIRE q.name IS UNIQUE',
    'CREATE CONSTRAINT major_name_unique IF NOT EXISTS FOR (m:Major) REQUIRE m.name IS UNIQUE',
    'CREATE CONSTRAINT major_category_name_unique IF NOT EXISTS FOR (m:MajorCategory) REQUIRE m.name IS UNIQUE',
    'CREATE CONSTRAINT education_name_unique IF NOT EXISTS FOR (e:Education) REQUIRE e.name IS UNIQUE',
    'CREATE CONSTRAINT experience_name_unique IF NOT EXISTS FOR (e:Experience) REQUIRE e.name IS UNIQUE',
    'CREATE CONSTRAINT salary_name_unique IF NOT EXISTS FOR (s:SalaryRange) REQUIRE s.name IS UNIQUE',
    'CREATE CONSTRAINT certificate_name_unique IF NOT EXISTS FOR (c:Certificate) REQUIRE c.name IS UNIQUE',
    'CREATE CONSTRAINT internship_req_name_unique IF NOT EXISTS FOR (i:InternshipRequirement) REQUIRE i.name IS UNIQUE',
    'CREATE INDEX job_name_idx IF NOT EXISTS FOR (j:Job) ON (j.name)',
    'CREATE INDEX job_search_title_idx IF NOT EXISTS FOR (j:Job) ON (j.searchTitle)',
    'CREATE INDEX city_name_idx IF NOT EXISTS FOR (c:City) ON (c.name)',
    'CREATE INDEX major_name_idx IF NOT EXISTS FOR (m:Major) ON (m.name)'
  ];
  for(const q of stmts){try{await s.run(q)}catch(e){console.warn('[KG约束/索引]',(e.message||'').slice(0,120))}}
}
async function merge(s,j){
  const searchTitle=graphNorm.normalizeJobSearchTitle(j.jobName);
  await s.run('MERGE (n:Job {code:$code}) SET n.name=$jobName,n.displayName=$jobName,n.searchTitle=$searchTitle,n.company=$company,n.industry=$industry,n.sourceUrl=$sourceUrl,n.description=$description',{...j,searchTitle});await s.run('MERGE (l:Location {fullName:$fullLocation}) SET l.name=$fullLocation,l.displayName=$fullLocation,l.city=$city,l.district=$district WITH l MATCH (j:Job {code:$code}) MERGE (j)-[:LOCATED_IN]->(l)',j);await s.run('MERGE (c:City {name:$city}) SET c.displayName=$city WITH c MATCH (j:Job {code:$code}) MERGE (j)-[:IN_CITY]->(c)',j);await s.run('MERGE (c:JobCategory {name:$jobCategory}) SET c.displayName=$jobCategory WITH c MATCH (j:Job {code:$code}) MERGE (j)-[:BELONGS_TO]->(c)',j);await s.run('MERGE (e:Education {name:$education}) SET e.displayName=$education WITH e MATCH (j:Job {code:$code}) MERGE (j)-[:REQUIRES_EDUCATION]->(e)',j);await s.run('MERGE (e:Experience {name:$experience}) SET e.displayName=$experience WITH e MATCH (j:Job {code:$code}) MERGE (j)-[:REQUIRES_EXPERIENCE]->(e)',j);await s.run('MERGE (x:SalaryRange {name:$salary}) SET x.displayName=$salary WITH x MATCH (j:Job {code:$code}) MERGE (j)-[:OFFERS_SALARY]->(x)',j);
for(let skill of j.skills){await s.run('MERGE (x:SkillTag {name:$skill}) SET x.displayName=$skill WITH x MATCH (j:Job {code:$code}) MERGE (j)-[r:REQUIRES_SKILL]->(x) SET r.freq=coalesce(r.freq,0)+1',{code:j.code,skill});await s.run('MATCH (c:JobCategory {name:$jobCategory}) MERGE (x:SkillTag {name:$skill}) SET x.displayName=$skill MERGE (c)-[r:NEEDS_SKILL]->(x) SET r.freq=coalesce(r.freq,0)+1',{jobCategory:j.jobCategory,skill});await s.run('MATCH (c:City {name:$city}) MERGE (x:SkillTag {name:$skill}) SET x.displayName=$skill MERGE (c)-[r:HOT_SKILL]->(x) SET r.freq=coalesce(r.freq,0)+1',{city:j.city,skill})}
for(let quality of j.qualities){await s.run('MERGE (x:Quality {name:$quality}) SET x.displayName=$quality WITH x MATCH (j:Job {code:$code}) MERGE (j)-[r:REQUIRES_QUALITY]->(x) SET r.freq=coalesce(r.freq,0)+1',{code:j.code,quality});await s.run('MATCH (c:JobCategory {name:$jobCategory}) MERGE (x:Quality {name:$quality}) SET x.displayName=$quality MERGE (c)-[r:NEEDS_QUALITY]->(x) SET r.freq=coalesce(r.freq,0)+1',{jobCategory:j.jobCategory,quality});await s.run('MATCH (c:City {name:$city}) MERGE (x:Quality {name:$quality}) SET x.displayName=$quality MERGE (c)-[r:HOT_QUALITY]->(x) SET r.freq=coalesce(r.freq,0)+1',{city:j.city,quality})}
for(let major of j.majors){let majorCategory=mc(major);await s.run('MERGE (x:Major {name:$major}) SET x.displayName=$major WITH x MATCH (j:Job {code:$code}) MERGE (j)-[r:REQUIRES_MAJOR]->(x) SET r.freq=coalesce(r.freq,0)+1',{code:j.code,major});await s.run('MERGE (mc:MajorCategory {name:$majorCategory}) SET mc.displayName=$majorCategory WITH mc MERGE (x:Major {name:$major}) SET x.displayName=$major MERGE (x)-[:BELONGS_TO_MAJOR_CATEGORY]->(mc)',{major,majorCategory});await s.run('MATCH (c:JobCategory {name:$jobCategory}) MERGE (x:Major {name:$major}) SET x.displayName=$major MERGE (c)-[r:NEEDS_MAJOR]->(x) SET r.freq=coalesce(r.freq,0)+1',{jobCategory:j.jobCategory,major});await s.run('MATCH (c:JobCategory {name:$jobCategory}) MERGE (mc:MajorCategory {name:$majorCategory}) SET mc.displayName=$majorCategory MERGE (c)-[r:NEEDS_MAJOR_CATEGORY]->(mc) SET r.freq=coalesce(r.freq,0)+1',{jobCategory:j.jobCategory,majorCategory})}
for(let cert of j.certificates||[]){if(!cert)continue;await s.run('MERGE (x:Certificate {name:$cert}) SET x.displayName=$cert WITH x MATCH (j:Job {code:$code}) MERGE (j)-[r:REQUIRES_CERTIFICATE]->(x) SET r.freq=coalesce(r.freq,0)+1',{code:j.code,cert:String(cert).trim()});await s.run('MATCH (c:JobCategory {name:$jobCategory}) MERGE (x:Certificate {name:$cert}) SET x.displayName=$cert MERGE (c)-[r:NEEDS_CERTIFICATE]->(x) SET r.freq=coalesce(r.freq,0)+1',{jobCategory:j.jobCategory,cert:String(cert).trim()});await s.run('MATCH (c:City {name:$city}) MERGE (x:Certificate {name:$cert}) SET x.displayName=$cert MERGE (c)-[r:HOT_CERTIFICATE]->(x) SET r.freq=coalesce(r.freq,0)+1',{city:j.city,cert:String(cert).trim()})}
for(let ir of j.internshipProfiles||[]){if(!ir)continue;await s.run('MERGE (x:InternshipRequirement {name:$name}) SET x.displayName=$name WITH x MATCH (j:Job {code:$code}) MERGE (j)-[r:REQUIRES_INTERNSHIP_PROFILE]->(x) SET r.freq=coalesce(r.freq,0)+1',{code:j.code,name:String(ir).trim()});await s.run('MATCH (c:JobCategory {name:$jobCategory}) MERGE (x:InternshipRequirement {name:$name}) SET x.displayName=$name MERGE (c)-[r:NEEDS_INTERNSHIP_PROFILE]->(x) SET r.freq=coalesce(r.freq,0)+1',{jobCategory:j.jobCategory,name:String(ir).trim()});await s.run('MATCH (c:City {name:$city}) MERGE (x:InternshipRequirement {name:$name}) SET x.displayName=$name MERGE (c)-[r:HOT_INTERNSHIP_PROFILE]->(x) SET r.freq=coalesce(r.freq,0)+1',{city:j.city,name:String(ir).trim()})}}
(async()=>{let rows=load(SOURCE).slice(0,LIM?Number(LIM):undefined),driver=neo4j.driver(URI,neo4j.auth.basic(USER,PWD));await driver.verifyConnectivity();let s=driver.session({defaultAccessMode:neo4j.session.WRITE});try{await constraints(s);if(RESET)await s.run('MATCH (n) WHERE n:Job OR n:Location OR n:City OR n:JobCategory OR n:SkillTag OR n:Quality OR n:Major OR n:MajorCategory OR n:Education OR n:Experience OR n:SalaryRange OR n:Certificate OR n:InternshipRequirement DETACH DELETE n');let c=0;for(let row of rows){let code=String(row['岗位编码']||row['job_code']||row['岗位ID']||'').trim(),jobName=String(row['岗位名称']||row['岗位']||row['job_name']||'').trim();if(!code||!jobName)continue;let dt=html(row['岗位详情']||row['岗位描述']||row['JD']||''),l=loc(row['地址']||row['工作地点']||row['地点']||'');await merge(s,{code,jobName,fullLocation:l.full,city:l.city,district:l.district,jobCategory:cat(jobName),salary:sal(row),education:edu(dt,row),experience:exp(dt,row),company:String(row['公司名称']||row['公司']||'').trim(),industry:String(row['所属行业']||row['行业']||'').trim(),sourceUrl:String(row['岗位来源地址']||row['url']||'').trim(),description:dt,skills:skl(dt,row),qualities:qly(dt,row),majors:mjr(dt,row),certificates:ekc(dt),internshipProfiles:ein(dt)});c++}await s.run('MATCH (n) WHERE n:Job OR n:Location OR n:City OR n:JobCategory OR n:SkillTag OR n:Quality OR n:Major OR n:MajorCategory OR n:Education OR n:Experience OR n:SalaryRange OR n:Certificate OR n:InternshipRequirement SET n.name=coalesce(n.name,n.displayName)');console.log('JD 图谱聚合增强完成 ✅');console.log(`导入岗位数量: ${c}`);console.log(`数据源: ${SOURCE}`)}catch(e){console.error('JD 图谱聚合增强失败 ❌',e.message);process.exit(1)}finally{await s.close();await driver.close()}})();
