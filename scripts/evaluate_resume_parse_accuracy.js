const fs = require("fs");
const path = require("path");

function readJson(filePath) {
  return JSON.parse(fs.readFileSync(filePath, "utf8"));
}

function norm(v) {
  return String(v == null ? "" : v).trim().toLowerCase();
}

function toSet(arr) {
  return new Set((Array.isArray(arr) ? arr : []).map((x) => norm(x)).filter(Boolean));
}

function setEq(a, b) {
  const sa = toSet(a);
  const sb = toSet(b);
  if (sa.size !== sb.size) return false;
  for (const x of sa) if (!sb.has(x)) return false;
  return true;
}

function scalarEq(a, b) {
  return norm(a) === norm(b);
}

function round2(n) {
  return Math.round(n * 100) / 100;
}

function evaluateSample(sample) {
  const pred = sample.pred || {};
  const truth = sample.truth || {};

  const checks = [
    { field: "major", ok: scalarEq(pred.major, truth.major) },
    { field: "education", ok: scalarEq(pred.education, truth.education) },
    { field: "skills", ok: setEq(pred.skills, truth.skills) },
    { field: "certificates", ok: setEq(pred.certificates, truth.certificates) },
    { field: "internships", ok: Number(pred.internshipsCount || 0) === Number(truth.internshipsCount || 0) },
    { field: "projects", ok: Number(pred.projectsCount || 0) === Number(truth.projectsCount || 0) }
  ];

  const correct = checks.filter((x) => x.ok).length;
  const total = checks.length;

  return {
    sampleId: sample.sampleId,
    fileName: sample.fileName || "",
    correct,
    total,
    accuracy: round2((correct / total) * 100),
    checks
  };
}

function aggregate(details) {
  const byField = {};
  for (const f of ["major", "education", "skills", "certificates", "internships", "projects"]) {
    byField[f] = { correct: 0, total: 0 };
  }
  for (const d of details) {
    for (const c of d.checks) {
      byField[c.field].total += 1;
      if (c.ok) byField[c.field].correct += 1;
    }
  }
  Object.keys(byField).forEach((k) => {
    const x = byField[k];
    x.accuracy = x.total ? round2((x.correct / x.total) * 100) : 0;
  });

  const correctSum = details.reduce((s, d) => s + d.correct, 0);
  const totalSum = details.reduce((s, d) => s + d.total, 0);

  return {
    overall: {
      correct: correctSum,
      total: totalSum,
      accuracy: totalSum ? round2((correctSum / totalSum) * 100) : 0
    },
    byField
  };
}

function main() {
  const input = process.argv[2] || path.join(process.cwd(), "evaluation", "resume_parse_eval_samples_20.template.json");
  const output = process.argv[3] || path.join(process.cwd(), "evaluation", "resume_parse_eval_report.json");
  const samples = readJson(input);
  if (!Array.isArray(samples) || samples.length === 0) {
    throw new Error("输入样本不能为空数组");
  }
  const details = samples.map(evaluateSample);
  const agg = aggregate(details);
  const report = {
    generatedAt: new Date().toISOString(),
    sampleSize: samples.length,
    metricDefinition: "准确率=正确字段数/总字段数×100%，字段为 major/education/skills/certificates/internships/projects",
    ...agg,
    failedSamples: details.filter((d) => d.accuracy < 100),
    samples: details
  };
  fs.writeFileSync(output, JSON.stringify(report, null, 2), "utf8");
  console.log(`样本数: ${report.sampleSize}`);
  console.log(`总体准确率: ${report.overall.accuracy}% (${report.overall.correct}/${report.overall.total})`);
  console.log(`输出: ${output}`);
}

main();
