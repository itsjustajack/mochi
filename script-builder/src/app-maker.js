/* JSB app: Character maker.  Describe a character in a sentence and get the
   finished Janitor AI boxes, or paste one you have and get it checked and
   fixed.  Saved characters stay on this device.  Then turn any character into
   a script project in one tap. */
(function (A) {
  'use strict';
  var h = A.h, panel = A.panel, CM = window.JSBCM;
  var KEY = 'jsb.chars.v1';
  function loadChars() { try { var x = JSON.parse(A.lsGet(KEY) || '[]'); return x && x.map ? x : []; } catch (e) { return []; } }
  function storeChars(list) { return A.lsSet(KEY, JSON.stringify(list.slice(0, 60))); }

  function checklist(checks) {
    return h('div', { class: 'items' }, checks.map(function (c) {
      var ok = c.ok;
      return h('div', { class: 'find ' + (ok ? 'info' : 'warn') }, [
        h('span', { class: 'tag ' + (ok ? 'ok' : 'bad'), text: ok ? '✓' : '✕' }),
        h('div', { class: 'fm', text: c.text || c.label }), h('span'),
        !ok && c.fix ? h('div', { class: 'fh', text: 'How to fix: ' + c.fix }) : null
      ]);
    }));
  }
  function box(title, sub, text) {
    var pre = h('pre', { class: 'code', style: { whiteSpace: 'pre-wrap' }, text: text });
    return h('div', { class: 'codebox' }, [h('div', { class: 'cbh' }, [h('b', { text: title }), sub ? h('span', { class: 'tag', text: sub }) : null, h('span', { class: 'spacer' }),
      h('button', { class: 'btn primary sm', type: 'button', text: 'Copy', onclick: function () { A.copy(text, title); } })]), pre]);
  }
  function toScript(c) {
    var pr = A.PRESETS.filter(function (x) { return x.id === c.preset; })[0] || A.PRESETS.filter(function (x) { return x.id === 'companion'; })[0];
    var np = CM.seedProject(pr.make(), c);
    A.newProject(np, { preset: '', source: 'character' });
    A.go('quick');
    A.toast('Made a ' + pr.title + ' script project for ' + c.name + '. Your other projects are in My projects.');
  }
  function saveChar(c) {
    var list = loadChars().filter(function (x) { return x.name !== c.name; });
    var keep = {}; ['name', 'personality', 'scenario', 'first_mes', 'mes_example', 'tags', 'setting', 'traits', 'preset', 'desc'].forEach(function (k) { keep[k] = c[k]; });
    keep.saved = Date.now();
    list.unshift(keep);
    A.toast(storeChars(list) ? 'Saved ' + c.name + ' to My characters' : 'This view cannot keep saved characters. Use Save character file instead.');
  }

  function result(c, st) {
    var wrap = h('div', { style: { display: 'flex', flexDirection: 'column', gap: '14px', minWidth: '0' } });
    wrap.appendChild(h('p', { class: 'muted', text: 'Each box matches a box on Janitor AI\'s Create a Character page. Tap Copy, then paste it into that box.' }));
    CM.fields(c).forEach(function (f) { wrap.appendChild(box(f.label, 'paste into: ' + f.where, f.text)); });
    wrap.appendChild(h('div', { class: 'row' }, [
      h('button', { class: 'btn primary', type: 'button', text: 'Make a script for ' + c.name, onclick: function () { toScript(c); } }),
      h('button', { class: 'btn', type: 'button', text: 'Save to My characters', onclick: function () { saveChar(c); A.rerender(true); } }),
      h('button', { class: 'btn', type: 'button', text: 'Save character file (.json)', onclick: function () { A.save(CM.fileName(c), JSON.stringify(CM.cardV3(c), null, 2), { type: 'application/json' }); } }),
      st ? h('button', { class: 'btn ghost', type: 'button', text: 'Make another version', onclick: function () { st.variant++; st.c = CM.make(st.desc, st.variant); A.rerender(true); } }) : null
    ]));
    wrap.appendChild(h('p', { class: 'muted', text: 'The .json file is a Character Card V3, the portable format SillyTavern and card converters read. "Make a script" opens a new script project of the right kind (' + c.preset + ') with the name and Card blocks filled in.' }));
    if (c.checks) wrap.appendChild(panel('Did it pass the checks?', checklist(c.checks), 'Personality size: about ' + c.tokens + ' tokens (word-count estimate). Janitor AI keeps personality under 2,500 permanent tokens.'));
    return wrap;
  }

  A.views.maker = function () {
    var st = A.ui.maker || (A.ui.maker = { tab: 'make', desc: '', variant: 0, c: null, fix: '', fixed: '' });
    var view = h('div', { class: 'view wide' });
    view.appendChild(h('div', { class: 'head' }, h('div', { class: 't' }, [h('h1', { text: 'Character maker' }),
      h('p', { class: 'lede', text: 'Type one or two plain sentences, tap one button, and get a finished Janitor AI character: written, checked and ready to paste. It runs on this device from proven templates. Nothing you type leaves your phone.' })])));
    var tabs = [['make', 'Make a character'], ['fix', 'Check & fix a character'], ['saved', 'My characters (' + loadChars().length + ')']];
    view.appendChild(h('div', { class: 'tabs', role: 'tablist' }, tabs.map(function (t) {
      return h('button', { class: 'tab', type: 'button', role: 'tab', 'aria-selected': st.tab === t[0] ? 'true' : 'false', text: t[1], onclick: function () { st.tab = t[0]; A.rerender(true); } });
    })));

    if (st.tab === 'make') {
      var ta = h('textarea', { rows: 4, placeholder: 'e.g. A grumpy but loyal starship mechanic named Vex who slowly learns to trust the new crew member.', 'aria-label': 'Describe your character' });
      ta.value = st.desc;
      ta.addEventListener('input', function () { st.desc = ta.value; });
      var err = h('div');
      function go() {
        st.desc = ta.value; st.variant = 0;
        var c = CM.make(st.desc, 0);
        if (c.error) { err.innerHTML = ''; err.appendChild(h('div', { class: 'banner warn', text: c.error })); return; }
        st.c = c; A.rerender(true);
      }
      view.appendChild(panel('Describe your character', [ta, err, h('div', { class: 'row' }, [h('button', { class: 'btn primary', type: 'button', text: 'Make my character', onclick: go }),
        st.c ? h('button', { class: 'btn ghost', type: 'button', text: 'Start over', onclick: function () { st.c = null; st.desc = ''; A.rerender(true); } }) : null])],
        'That is the only box. Say who they are, their job and how they act. Name them ("named Mara") or the maker picks a name. It also picks the setting, two traits, the safe Limited tag, and which kind of script fits.'));
      if (st.c) view.appendChild(result(st.c, st));
    } else if (st.tab === 'fix') {
      var fx = h('textarea', { rows: 10, placeholder: 'Paste the personality text, a whole character, or a character card .json', 'aria-label': 'Character to check' });
      fx.value = st.fix;
      fx.addEventListener('input', function () { st.fix = fx.value; });
      var out = h('div', { style: { display: 'flex', flexDirection: 'column', gap: '12px' } });
      function run() {
        st.fix = fx.value; out.innerHTML = '';
        if (String(st.fix).replace(/\s/g, '').length < 20) { out.appendChild(h('div', { class: 'banner warn', text: 'Paste your character text first, then tap Check.' })); return; }
        var r = CM.check(st.fix);
        if (r.card) out.appendChild(h('div', { class: 'banner ok', text: 'Read a character card for ' + r.card.name + '.' }));
        out.appendChild(checklist(r.checks));
        if (r.allOk) out.appendChild(h('div', { class: 'banner ok', text: 'This character passes every check. It is ready to paste into Janitor AI.' }));
        else out.appendChild(h('div', { class: 'row' }, [h('button', { class: 'btn primary', type: 'button', text: 'Fix the easy ones for me', onclick: function () {
          st.fixed = CM.autofix(st.fix); run();
        } })]));
        if (st.fixed) {
          out.appendChild(box('Your fixed character', 'copy it back', st.fixed));
          out.appendChild(h('p', { class: 'muted', text: 'Auto-fix swaps bare or mistyped CHAR / USER for {{char}} / {{user}}, adds a Limited tag if missing and tidies spacing. Wording problems still need your words; the notes above say what to add.' }));
        }
        if (r.card) out.appendChild(h('div', { class: 'row' }, [
          h('button', { class: 'btn', type: 'button', text: 'Show as Janitor boxes', onclick: function () { st.c = r.card; st.c.checks = null; st.tab = 'make'; A.rerender(); } }),
          h('button', { class: 'btn', type: 'button', text: 'Make a script for ' + r.card.name, onclick: function () { toScript(r.card); } })
        ]));
      }
      view.appendChild(panel('Paste your character', [fx, h('div', { class: 'row' }, [
        h('button', { class: 'btn primary', type: 'button', text: 'Check my character', onclick: function () { st.fixed = ''; run(); } }),
        h('button', { class: 'btn', type: 'button', text: 'Open a card file…', onclick: function () { A.pickFile('.json,application/json,text/plain', function (f) { var t = ''; try { t = new TextDecoder('utf-8').decode(f.bytes); } catch (e) {} st.fix = t; st.fixed = ''; A.rerender(true); }); } })
      ])], 'Looks for the common problems: missing tags, wrong placeholders, no first message, speaking for {{user}}, and text that is too long.'));
      view.appendChild(out);
      if (st.fix) setTimeout(run, 0);
    } else {
      var list = loadChars();
      if (!list.length) view.appendChild(panel('My characters', h('p', { class: 'muted', text: 'Nothing saved yet. Make a character and tap Save to My characters. They stay on this device only.' })));
      list.forEach(function (c, i) {
        view.appendChild(h('section', { class: 'panel' }, [h('h3', { text: c.name }), h('p', { class: 'sub', text: (c.setting ? c.setting + ' · ' : '') + (c.tags || []).join(', ') }),
          h('div', { class: 'row' }, [
            h('button', { class: 'btn primary sm', type: 'button', text: 'Open', onclick: function () { c.checks = null; c.tokens = CM.estTokens(c.personality); st.c = c; st.tab = 'make'; A.rerender(); } }),
            h('button', { class: 'btn sm', type: 'button', text: 'Make a script', onclick: function () { toScript(c); } }),
            h('button', { class: 'btn sm', type: 'button', text: 'Save file', onclick: function () { A.save(CM.fileName(c), JSON.stringify(CM.cardV3(c), null, 2), { type: 'application/json' }); } }),
            h('button', { class: 'btn ghost sm', type: 'button', text: 'Delete', onclick: function () { if (!window.confirm || window.confirm('Delete ' + c.name + '?')) { var l = loadChars(); l.splice(i, 1); storeChars(l); A.rerender(true); } } })
          ])]));
      });
    }
    return view;
  };
})(App);
