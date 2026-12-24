const fs = require('fs');
const vm = require('vm');
const assert = require('assert');
const cfg = require('./defaults.json');
const java = fs.readFileSync('android-job-scout/src/main/java/com/example/jobscout/Defaults.java', 'utf8');
function strings(s) { return [...s.matchAll(/"((?:[^"\\]|\\.)*)"/g)].map(m => JSON.parse('"' + m[1] + '"')); }
function javaList(name) {
  const match = java.match(new RegExp('c\\.' + name + '\\.addAll\\(Arrays\\.asList\\(([\\s\\S]*?)\\)\\);'));
  assert(match, 'missing ' + name); return strings(match[1]);
}
assert.deepStrictEqual(javaList('directions'), Array.from(cfg.directionKeywords));
assert.deepStrictEqual(javaList('cardExclusions'), Array.from(cfg.cardPassWords));
assert.deepStrictEqual(javaList('hrStatuses'), Array.from(cfg.hrActiveStatus));
const groups = [...java.matchAll(/add\(c,(\d+),([^;]*?)\);/g)].map(m => ({ weight: Number(m[1]), words: strings(m[2]) }));
assert.strictEqual(groups.length, cfg.bonusKeywords.length);
groups.forEach((g,i) => { assert.strictEqual(g.weight, cfg.bonusKeywords[i].weight); assert.deepStrictEqual(g.words, [cfg.bonusKeywords[i].name, ...cfg.bonusKeywords[i].aliases]); });
const screening = fs.readFileSync('android-job-scout/src/main/java/com/example/jobscout/Screening.java','utf8');
for (const [field, value] of [['minSalary',cfg.minDailySalary],['maxDays',cfg.maxDaysPerWeek],['maxMonths',cfg.maxMonths],['bonusThreshold',cfg.bonusThreshold]]) assert(new RegExp(field + '\\s*=\\s*' + value + '(?:\\D|$)').test(screening),field);
assert.strictEqual(cfg.detailPassEnabled, false);
assert(java.includes('c.detailExclusions.addAll(c.cardExclusions)'));
console.log('Default parity: numeric limits, 3 word lists, 19 weighted groups and detail exclusion default passed');
