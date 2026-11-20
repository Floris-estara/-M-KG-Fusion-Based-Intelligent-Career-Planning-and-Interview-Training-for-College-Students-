const fs = require("fs");
const path = require("path");

function parseJsonArrayFile(filePath) {
  const raw = fs.readFileSync(filePath, "utf8");
  const data = JSON.parse(raw);
  if (!Array.isArray(data)) {
    throw new Error("输入文件必须是 JSON 数组");
  }
  return data;
}

function parseJsonlFile(filePath) {
  const raw = fs.readFileSync(filePath, "utf8");
  return raw
    .split(/\r?\n/)
    .map((line) => line.trim())
    .filter(Boolean)
    .map((line, idx) => {
      try {
        return JSON.parse(line);
      } catch (e) {
        throw new Error(`第 ${idx + 1} 行 JSON 解析失败: ${e.message}`);
      }
    });
}

function readSamples(filePath) {
  if (filePath.endsWith(".jsonl")) return parseJsonlFile(filePath);
  return parseJsonArrayFile(filePath);
}

function toNumber(v) {
  const n = Number(v);
  return Number.isFinite(n) ? n : null;
}

function avg(list) {
  if (!list.length) return 0;
  return Math.round(list.reduce((a, b) => a + b, 0) / list.length);
}

function ratio(part, total) {
  if (!total) return 0;
  return Math.round((part / total) * 100);
}

function evaluate(samples, thresholds) {
  const valid = samples
    .map((s, idx) => ({
      sampleId: s.sampleId || `sample_${idx + 1}`,
      keySkillMatchAccuracy: toNumber(s.keySkillMatchAccuracy),
      portraitKeyInfoAccuracy: toNumber(s.portraitKeyInfoAccuracy),
      note: s.note || ""
    }))
    .filter((s) => s.keySkillMatchAccuracy !== null && s.portraitKeyInfoAccuracy !== null);

  if (!valid.length) {
    throw new Error("没有有效样本。每条样本都必须包含 keySkillMatchAccuracy 和 portraitKeyInfoAccuracy");
  }

  const keyAvg = avg(valid.map((x) => x.keySkillMatchAccuracy));
  const portraitAvg = avg(valid.map((x) => x.portraitKeyInfoAccuracy));
  const keyPassCount = valid.filter((x) => x.keySkillMatchAccuracy >= thresholds.keySkillMatchAccuracy).length;
  const portraitPassCount = valid.filter((x) => x.portraitKeyInfoAccuracy >= thresholds.portraitKeyInfoAccuracy).length;

  return {
    generatedAt: new Date().toISOString(),
    sampleSize: valid.length,
    thresholds,
    metrics: {
      keySkillMatchAccuracyAvg: keyAvg,
      portraitKeyInfoAccuracyAvg: portraitAvg,
      keySkillMatchPassRate: ratio(keyPassCount, valid.length),
      portraitKeyInfoPassRate: ratio(portraitPassCount, valid.length)
    },
    conclusion: {
      keySkillMatchAccuracyPass: keyAvg >= thresholds.keySkillMatchAccuracy,
      portraitKeyInfoAccuracyPass: portraitAvg >= thresholds.portraitKeyInfoAccuracy
    },
    failedSamples: valid
      .filter(
        (x) =>
          x.keySkillMatchAccuracy < thresholds.keySkillMatchAccuracy ||
          x.portraitKeyInfoAccuracy < thresholds.portraitKeyInfoAccuracy
      )
      .map((x) => ({
        sampleId: x.sampleId,
        keySkillMatchAccuracy: x.keySkillMatchAccuracy,
        portraitKeyInfoAccuracy: x.portraitKeyInfoAccuracy,
        note: x.note
      }))
  };
}

function main() {
  const inputArg = process.argv[2] || path.join(process.cwd(), "evaluation", "quality_samples.example.json");
  const outArg = process.argv[3] || path.join(process.cwd(), "evaluation", "quality_report.json");
  const thresholds = {
    keySkillMatchAccuracy: Number(process.env.KEY_SKILL_THRESHOLD || 80),
    portraitKeyInfoAccuracy: Number(process.env.PORTRAIT_INFO_THRESHOLD || 90)
  };

  const samples = readSamples(inputArg);
  const report = evaluate(samples, thresholds);
  fs.mkdirSync(path.dirname(outArg), { recursive: true });
  fs.writeFileSync(outArg, JSON.stringify(report, null, 2), "utf8");
  console.log(`评估完成: 样本数 ${report.sampleSize}`);
  console.log(`关键技能匹配准确率均值: ${report.metrics.keySkillMatchAccuracyAvg}`);
  console.log(`画像关键信息准确率均值: ${report.metrics.portraitKeyInfoAccuracyAvg}`);
  console.log(`输出文件: ${outArg}`);
}

main();
