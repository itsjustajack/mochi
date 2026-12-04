/* ==========================================================================
   JanitorAI Script Builder: build from a prompt
   Plain words in ("a horror bot named Mara with a sanity meter, dice and
   memory"), a finished script project out.  Keyword rules only: no AI,
   no network.  Pure; runs in the browser and in Node (for tests).
   ========================================================================== */
(function (root, factory) {
  if (typeof module === 'object' && module.exports) module.exports = factory(require('./generator.js'), require('./presets.js'));
  else root.JSBPROMPT = factory(root.JSB, root.JSB_PRESETS);
})(typeof self !== 'undefined' ? self : this, function (J, PRESETS) {
  'use strict';
  function preset(id) { for (var i = 0; i < PRESETS.length; i++) if (PRESETS[i].id === id) return PRESETS[i]; return null; }

  /* Which kind of bot the prompt describes; first match wins. */
  var KINDS = [
    ['horror', /horror|haunt|ghost|creepy|scary|sanity|dread|demon|monster/],
    ['mystery', /mystery|detective|murder|clue|crime|investigat|whodunn?it/],
    ['dungeon', /rpg|dungeon|adventure|quest|\bhp\b|health|gold|loot|combat|battle|inventory/],
    ['trio', /group|several characters|multiple characters|\bcast\b|ensemble|\btrio\b|three characters|party of/],
    ['slowburn', /romance|romantic|slow ?burn|love|dating|crush|affection/],
    ['tavern', /fantasy|tavern|kingdom|magic|world ?building|whole world|everything|every feature|all features/],
    ['companion', /./]
  ];
  /* Feature words -> module ids. */
  var FEATURES = [
    ['time', /time of day|\btime\b|clock|morning|night|season|weekend|day and night/],
    ['memory', /memory|remember|recall|recap|forget/],
    ['emotions', /mood|emotion|feeling|sad|angry|happy|reads? (?:my|your|the user'?s?) (?:mood|tone)/],
    ['states', /react|state|flustered|compliment|insult|apolog/],
    ['scoring', /meter|affection|trust|sanity|relationship|bond|corruption|reputation|points?\b/],
    ['stats', /\bhp\b|health|gold|money|stats?\b|inventory|\bdays?\b|level|\bxp\b|keeps? score/],
    ['ensemble', /group|cast|several characters|multiple characters|ensemble|npcs?|side characters?/],
    ['lorebook', /lore|world|places?|locations?|wiki|facts|setting details/],
    ['pacing', /pacing|chapters?|story arc|plot|foreshadow|story moves|progress(?:ion)?|events? over time|slow ?burn/],
    ['random', /dice|roll|\bd20\b|\bd6\b|random|chance|surprise|luck/],
    ['ambient', /ambien|atmosphere|weather|background details?|immersi/],
    ['style', /slop|clich|better writing|writing style|prose|purple prose/],
    ['rules', /\bif\b.*\bthen\b|rules?\b|when .* then/]
  ];
  var NEG = /\b(?:no|without|not|don'?t want|skip|turn off)\s+(?:any\s+|the\s+|a\s+)?([a-z ]{2,30})/g;

  function pickName(p) {
    var m = p.match(/(?:named|called|name is|name's|name (?:her|him|them|it))\s+([A-Z][a-zA-Z'\-]+(?:\s[A-Z][a-zA-Z'\-]+)?)/);
    return m ? m[1] : '';
  }

  /* build(prompt) -> { project, kind, on: [module ids], off: [...], name } or { error } */
  function build(prompt) {
    var raw = String(prompt || '').replace(/\s+/g, ' ').replace(/^\s+|\s+$/g, '');
    if (raw.length < 4) return { error: 'Type what you want the script to do, in plain words.' };
    var d = raw.toLowerCase().replace(/[’‘]/g, "'");
    var kind = 'companion';
    for (var i = 0; i < KINDS.length; i++) if (KINDS[i][1].test(d)) { kind = KINDS[i][0]; break; }
    var p = preset(kind).make();
    var full = preset('tavern').make();
    /* Things the person said NOT to include. */
    var neg = [], m;
    NEG.lastIndex = 0;
    while ((m = NEG.exec(d))) neg.push(m[1]);
    function banned(id) {
      for (var k = 0; k < FEATURES.length; k++) if (FEATURES[k][0] === id) for (var n = 0; n < neg.length; n++) if (FEATURES[k][1].test(neg[n])) return true;
      return false;
    }
    var stripped = d.replace(NEG, ' ');
    var asked = [];
    FEATURES.forEach(function (f) {
      var id = f[0];
      if (banned(id)) { p.modules[id].enabled = false; return; }
      if (f[1].test(stripped)) {
        asked.push(id);
        if (!p.modules[id].enabled) {
          /* Borrow a fully set-up version of this feature from the every-feature example. */
          p.modules[id] = JSON.parse(JSON.stringify(full.modules[id]));
          p.modules[id].enabled = true;
        }
      }
    });
    /* "only X" / "just X": keep only what was asked for. */
    if (/\b(?:only|just)\b/.test(stripped) && asked.length) J.MODULE_IDS.forEach(function (id) { if (asked.indexOf(id) === -1) p.modules[id].enabled = false; });
    var name = pickName(raw);
    if (name) {
      p.meta.character = name;
      if (p.card) p.card.name = name;
    }
    p.meta.title = (name ? name + ': ' : '') + raw.slice(0, 60) + (raw.length > 60 ? '…' : '');
    p.meta.notes = 'Built from the prompt: ' + raw;
    /* Drop if-then rules that lean on a feature that is now off. */
    if (p.modules.rules.enabled && J.analyze) {
      var bad = J.analyze(p, J.compile(p)).filter(function (f) { return f.level === 'error' && f.module === 'rules'; })
        .map(function (f) { var mm = /Rule "([^"]+)"/.exec(f.message); return mm && mm[1]; });
      p.modules.rules.list = (p.modules.rules.list || []).filter(function (r) { return bad.indexOf(r.name) === -1; });
      if (!p.modules.rules.list.length) p.modules.rules.enabled = false;
    }
    var on = J.MODULE_IDS.filter(function (id) { return p.modules[id].enabled; });
    if (!on.length) { p.modules.memory = preset('companion').make().modules.memory; p.modules.memory.enabled = true; on = ['memory']; }
    return { project: p, kind: kind, on: on, asked: asked, name: name };
  }
  /* Change a pasted script instead of starting over.
     opts.mode 'keep': keep every feature it has; only what the words ask changes.
     opts.mode 'add':  opts.on is the exact list of features to have (ticked boxes); typed words only rename. */
  function buildFrom(base, prompt, opts) {
    opts = opts || {};
    var p = J.normalize(JSON.parse(JSON.stringify(base)));
    var full = preset('tavern').make();
    var d = String(prompt || '').toLowerCase().replace(/[\u2019\u2018]/g, "'");
    var neg = [], m;
    NEG.lastIndex = 0;
    while ((m = NEG.exec(d))) neg.push(m[1]);
    var stripped = d.replace(NEG, ' ');
    function turnOn(id) {
      if (p.modules[id].enabled) return;
      if (!hasContent(p.modules[id])) p.modules[id] = JSON.parse(JSON.stringify(full.modules[id]));
      p.modules[id].enabled = true;
    }
    if (opts.mode === 'add' && opts.on) J.MODULE_IDS.forEach(function (id) { if (opts.on.indexOf(id) !== -1) turnOn(id); else p.modules[id].enabled = false; });
    var asked = [], exact = opts.mode === 'add' && opts.on;
    /* "Add what I pick": the ticks are the exact list, typed words never add or remove features. */
    if (!exact) FEATURES.forEach(function (f) {
      var id = f[0];
      for (var n = 0; n < neg.length; n++) if (f[1].test(neg[n])) { p.modules[id].enabled = false; return; }
      if (d && f[1].test(stripped)) { asked.push(id); turnOn(id); }
    });
    var name = pickName(String(prompt || ''));
    if (name) { p.meta.character = name; if (p.card) p.card.name = name; }
    if (p.modules.rules.enabled && J.analyze) {
      var bad = J.analyze(p, J.compile(p)).filter(function (f) { return f.level === 'error' && f.module === 'rules'; })
        .map(function (f) { var mm = /Rule "([^"]+)"/.exec(f.message); return mm && mm[1]; });
      p.modules.rules.list = (p.modules.rules.list || []).filter(function (r) { return bad.indexOf(r.name) === -1; });
    }
    var on = J.MODULE_IDS.filter(function (id) { return p.modules[id].enabled; });
    var before = J.MODULE_IDS.filter(function (id) { return base.modules && base.modules[id] && base.modules[id].enabled; });
    return { project: p, on: on, added: on.filter(function (id) { return before.indexOf(id) === -1; }), removed: before.filter(function (id) { return on.indexOf(id) === -1; }), name: name };
  }
  /* A feature with its own lists filled in (lore entries, meters...) keeps them when switched on again. */
  function hasContent(mod) {
    for (var k in mod) if (k !== 'enabled' && Object.prototype.toString.call(mod[k]) === '[object Array]' && mod[k].length) return true;
    return false;
  }
  /* Which features a script has and which it is missing. */
  function inventory(project) {
    var has = [], missing = [];
    J.MODULE_IDS.forEach(function (id) { (project.modules[id] && project.modules[id].enabled ? has : missing).push(id); });
    return { has: has, missing: missing };
  }

  return { build: build, buildFrom: buildFrom, inventory: inventory, KINDS: KINDS, FEATURES: FEATURES };
});
