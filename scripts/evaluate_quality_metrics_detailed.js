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

function arraySetEqual(a, b) {
  const sa = toSet(a);
  const sb = toSet(b);
  if (sa.size !== sb.size) return false;
  for (const x of sa) {
    if (!sb.has(x)) return false;
  }
  return true;
}

function scalarEqual(a, b) {
  return norm(a) === norm(b);
}

function compareField(pred, truth) {
  if (Array.isArray(truth) || Array.isArray(pred)) {
    return arraySetEqual(pred, truth);
  }
  return scalarEqual(pred, truth);
}

function round2(n) {
  return Math.round(n * 100) / 100;
}

function evaluateSample(sample) {
  const keySkills = Array.isArray(sample.keySkills) ? sample.keySkills : [];
  const truthMatched = toSet(sample.truthMatchedSkills);
  const predMatched = toSet(sample.predMatchedSkills);

  let skillCorrect = 0;
  for (const ks of keySkills) {
    const k = norm(ks);
    const t = truthMatched.has(k);
    const p = predMatched.has(k);
    if (t === p) skillCorrect++;
  }
  const skillTotal = keySkills.length;
  const skillAccuracy = skillTotal ? (skillCorrect / skillTotal) * 100 : 0;

  const truthProfile = sample.profileTruth || {};
  const predProfile = sample.profilePred || {};
  const fields = Object.keys(truthProfile);
  let profileCorrect = 0;
  const profileMismatches = [];

  for (const f of fields) {
    const ok = compareField(predProfile[f], truthProfile[f]);
    if (ok) profileCorrect++;
    else {
      profileMismatches.push({
        field: f,
        pred: predProfile[f],
        truth: truthProfile[f]
      });
    }
  }
  const profileTotal = fields.length;
  const profileAccuracy = profileTotal ? (profileCorrect / profileTotal) * 100 : 0;

  return {
    sampleId: sample.sampleId,
    targetJob: sample.targetJob,
    keySkillEvidence: {
      keySkills,
      predMatchedSkills: sample.predMatchedSkills || [],
      truthMatchedSkills: sample.truthMatchedSkills || []
    },
    keySkillResult: {
      correct: skillCorrect,
      total: skillTotal,
      accuracy: round2(skillAccuracy)
    },
    profileResult: {
      correct: profileCorrect,
      total: profileTotal,
      accuracy: round2(profileAccuracy),
      mismatches: profileMismatches
    }
  };
}

function evaluateAll(samples) {
  const details = samples.map(evaluateSample);

  const skillCorrectSum = details.reduce((s, d) => s + d.keySkillResult.correct, 0);
  const skillTotalSum = details.reduce((s, d) => s + d.keySkillResult.total, 0);
  const profileCorrectSum = details.reduce((s, d) => s + d.profileResult.correct, 0);
  const profileTotalSum = details.reduce((s, d) => s + d.profileResult.total, 0);

  const keySkillAccuracy = skillTotalSum ? (skillCorrectSum / skillTotalSum) * 100 : 0;
  const portraitAccuracy = profileTotalSum ? (profileCorrectSum / profileTotalSum) * 100 : 0;

  const failed = details.filter(
    (d) => d.keySkillResult.accuracy < 80 || d.profileResult.accuracy <= 90
  );

  return {
    generatedAt: new Date().toISOString(),
    sampleSize: details.length,
    metricDefinition: {
      keySkillMatchAccuracy: "正确匹配标签数 / 关键技能总数 ×100%",
      portraitKeyInfoAccuracy: "正确字段数 / 关键字段总数 ×100%",
      passRule: "关键技能>=80 且 画像关键信息>90"
    },
    aggregate: {
      keySkill: {
        correct: skillCorrectSum,
        total: skillTotalSum,
        accuracy: round2(keySkillAccuracy)
      },
      portrait: {
        correct: profileCorrectSum,
        total: profileTotalSum,
        accuracy: round2(portraitAccuracy)
      }
    },
    conclusion: {
      keySkillPass: keySkillAccuracy >= 80,
      portraitPass: portraitAccuracy > 90,
      overallPass: keySkillAccuracy >= 80 && portraitAccuracy > 90
    },
    failedSamples: failed.map((x) => ({
      sampleId: x.sampleId,
      keySkillAccuracy: x.keySkillResult.accuracy,
      portraitAccuracy: x.profileResult.accuracy
    })),
    samples: details
  };
}

function main() {
  const input = process.argv[2] || path.join(process.cwd(), "evaluation", "quality_samples_detailed_25.json");
  const output = process.argv[3] || path.join(process.cwd(), "evaluation", "quality_report_detailed_25.json");
  const samples = readJson(input);
  if (!Array.isArray(samples) || samples.length < 20) {
    throw new Error("输入必须为样本数组且样本数不少于20");
  }
  const report = evaluateAll(samples);
  fs.writeFileSync(output, JSON.stringify(report, null, 2), "utf8");
  console.log(`样本数: ${report.sampleSize}`);
  console.log(`关键技能准确率: ${report.aggregate.keySkill.accuracy}% (${report.aggregate.keySkill.correct}/${report.aggregate.keySkill.total})`);
  console.log(`画像关键信息准确率: ${report.aggregate.portrait.accuracy}% (${report.aggregate.portrait.correct}/${report.aggregate.portrait.total})`);
  console.log(`是否达标: ${report.conclusion.overallPass ? "是" : "否"}`);
  console.log(`输出: ${output}`);
}

main();
