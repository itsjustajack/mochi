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
/* Changing a pasted script. */
var IO = require('../src/io.js'), fs = require('fs');
var pasted = IO.detect({ text: fs.readFileSync(__dirname + '/fixtures/old-hand-written-script.js', 'utf8'), name: 'x.js' }).project;
var inv = B.inventory(pasted);
ok(inv.has.join() === 'time,memory,emotions,lorebook', 'inventory has ' + inv.has);
var keep = B.buildFrom(pasted, '', { mode: 'keep' });
ok(keep.on.join() === inv.has.join() && !keep.added.length && !keep.removed.length, 'keep changes nothing');
ok(JSON.stringify(keep.project.modules.lorebook.entries) === JSON.stringify(J.normalize(pasted).modules.lorebook.entries), 'keep keeps lore');
var keep2 = B.buildFrom(pasted, 'add a sanity meter but no time of day', { mode: 'keep' });
ok(keep2.added.join() === 'scoring' && keep2.removed.join() === 'time', 'keep + words: ' + keep2.added + ' / ' + keep2.removed);
var add = B.buildFrom(pasted, 'also dice', { mode: 'add', on: ['memory', 'lorebook', 'stats'] });
ok(add.on.join() === 'memory,stats,lorebook', 'add picks exactly, words ignored: ' + add.on);
var add2 = B.buildFrom(pasted, 'context.chat time of day remember memory dice weather stats named Mara', { mode: 'add', on: ['memory'] });
ok(add2.on.join() === 'memory' && add2.name === 'Mara', 'add mode: pasted/typed words never add the full list: ' + add2.on);
[keep, keep2, add, add2].forEach(function (r, i) { var o = J.compile(r.project); acorn.parse(o.code, { ecmaVersion: 5 }); ok(!J.analyze(r.project, o).some(function (f) { return f.level === 'error'; }), 'edit ' + i + ' clean'); });
console.log('prompt: ' + passes + ' passed, ' + fails + ' failed');
if (fails) process.exit(1);
