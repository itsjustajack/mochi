/* Character maker: make, check, fix, card round trip, project seeding. */
'use strict';
var CM = require('../src/charmaker.js'), J = require('../src/generator.js'), PRESETS = require('../src/presets.js');
var fails = 0, passes = 0;
function ok(c, m) { if (c) passes++; else { fails++; console.log('  FAIL: ' + m); } }
var descs = ['A grumpy but loyal starship mechanic named Vex who slowly learns to trust the new crew member.',
  'Ruth is a shy librarian in a haunted library', 'a flirty barista, slow burn romance', 'A cheerful dungeon guide with a big sword',
  'A cold detective working a murder case', 'a kind teacher at a small village school', 'Someone who is hard to describe really'];
ok(CM.make('short').error, 'short input refused');
descs.forEach(function (d) {
  for (var v = 0; v < 4; v++) {
    var c = CM.make(d, v);
    ok(!c.error && c.checks.every(function (x) { return x.ok; }), d + ' v' + v + ': passes own checks');
    ok(PRESETS.some(function (p) { return p.id === c.preset; }), d + ': preset exists (' + c.preset + ')');
    var r = CM.check(JSON.stringify(CM.cardV3(c)));
    ok(r.card && r.card.name === c.name && r.allOk, d + ': V3 card reads back and passes: ' + JSON.stringify(r.checks.filter(function (x) { return !x.ok; })));
    var p = CM.seedProject(PRESETS.filter(function (x) { return x.id === c.preset; })[0].make(), c);
    ok(p.meta.character === c.name && p.card.name === c.name, d + ': seeds project');
    J.compile(p);
  }
});
ok(CM.make(descs[0]).name === 'Vex', 'named X'); ok(CM.make(descs[1]).name === 'Ruth', 'leading name');
ok(CM.make(descs[2]).preset === 'slowburn', 'romance -> slowburn');
var bad = 'CHAR is a knight who guards the gate. {{User}} walks in. <user> waves.';
var r = CM.check(bad); ok(!r.allOk, 'bad text fails');
var fixed = CM.autofix(bad); ok(fixed.indexOf('{{user}}') !== -1 && fixed.indexOf('{{char}}') !== -1 && !/\{\{User\}\}|<user>|\bCHAR\b/.test(fixed) && /Limited/.test(fixed), 'autofix text: ' + fixed);
var jf = CM.autofix(JSON.stringify({ spec: 'chara_card_v2', data: { name: 'Bo', description: 'CHAR is tall', first_mes: 'Hi USER', tags: ['Male'] } }));
var jc = CM.parseCard(jf); ok(jc && jc.tags[0] === 'Limited' && jc.personality === '{{char}} is tall' && jc.first_mes === 'Hi {{user}}', 'autofix card');
ok(CM.parseCard('{"char_name":"Old","char_persona":"x","char_greeting":"hey"}').first_mes === 'hey', 'old-style card');
ok(CM.parseCard('not json') === null, 'non-json');
var vx = CM.make(descs[0]);
['[Wants(', '[Needs(', '[Limit(', '[Arc(', '[Says(', '[Never says('].forEach(function (f) { ok(vx.personality.indexOf(f) !== -1, 'has ' + f); });
var sr = CM.check('{{char}} speaks barely above a whisper. Tags: Limited, Limitless. {{user}}');
ok(sr.checks.some(function (x) { return x.id === 'slop' && !x.ok; }) && sr.checks.some(function (x) { return x.id === 'both' && !x.ok; }), 'slop and both-tags flagged');
console.log('maker: ' + passes + ' passed, ' + fails + ' failed');
if (fails) process.exit(1);
