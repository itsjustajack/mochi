/* Build from a prompt: keyword rules -> valid ES5 scripts. */
'use strict';
var B = require('../src/prompt.js'), J = require('../src/generator.js'), acorn = require('acorn');
var fails = 0, passes = 0;
function ok(c, m) { if (c) passes++; else { fails++; console.log('  FAIL: ' + m); } }
function has(r, id) { return r.on.indexOf(id) !== -1; }
ok(B.build('hi').error, 'too short refused');
var cases = [
  ['A horror bot named Mara with a sanity meter, dice rolls and memory', 'horror', ['scoring', 'random', 'memory'], []],
  ['romance with an affection meter but no time of day', 'slowburn', ['scoring'], ['time']],
  ['an rpg with hp, gold and dice', 'dungeon', ['stats', 'random'], []],
  ['just memory and mood', 'companion', ['memory', 'emotions'], ['time', 'states', 'style']],
  ['a cozy friend who remembers me', 'companion', ['memory'], []],
  ['a detective mystery with clues and chapters, without lore', 'mystery', ['pacing'], ['lorebook']],
  ['a group of three characters with a lorebook', 'trio', ['ensemble', 'lorebook'], []],
  ['fantasy world with everything', 'tavern', ['lorebook', 'ensemble'], []]
];
cases.forEach(function (c) {
  var r = B.build(c[0]);
  ok(r.kind === c[1], c[0] + ': kind ' + r.kind);
  c[2].forEach(function (id) { ok(has(r, id), c[0] + ': has ' + id); });
  c[3].forEach(function (id) { ok(!has(r, id), c[0] + ': not ' + id); });
  var out = J.compile(r.project);
  try { acorn.parse(out.code, { ecmaVersion: 5 }); ok(true); } catch (e) { ok(false, c[0] + ': ES5 ' + e.message); }
  ok(J.analyze(r.project, out).filter(function (f) { return f.level === 'error'; }).length === 0, c[0] + ': no analyzer errors');
});
ok(B.build(cases[0][0]).name === 'Mara', 'name');
console.log('prompt: ' + passes + ' passed, ' + fails + ' failed');
if (fails) process.exit(1);
