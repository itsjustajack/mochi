/* JSB app: the one-box page.  Type what you want, tap Build, copy the script.
   This is the whole app for most people; everything else sits behind
   "More tools" at the bottom. */
(function (A) {
  'use strict';
  var h = A.h, B = window.JSBPROMPT, J = A.JSB;
  var NAMES = { time: 'time of day', memory: 'memory', emotions: 'mood reading', states: 'reactions', scoring: 'meters', stats: 'stats (HP, gold...)',
    ensemble: 'several characters', lorebook: 'world facts', pacing: 'story pacing', random: 'dice and surprises', ambient: 'atmosphere', style: 'anti-cliche writing', rules: 'if-then rules' };

  /* Does the box hold a pasted script (or a builder project), not a request? */
  function asScript(text) {
    if (!/context\s*\.\s*(character|chat)|function\s*\(|\bvar\s+\w+\s*=/.test(text) || text.length < 80) return null;
    try {
      var d = window.JSBIO.detect({ text: text, name: 'pasted.js' });
      return d && d.project ? d : null;
    } catch (e) { return null; }
  }

  A.views.build = function () {
    var st = A.ui.build || (A.ui.build = { text: '', done: false, msg: '', script: null, mode: 'keep', pick: null });
    var view = h('div', { class: 'view onebox' });
    view.appendChild(h('h1', { text: st.script ? 'Change your script' : 'What should your script do?' }));

    /* A pasted script: show what it has and what it is missing, and let the person choose. */
    if (st.script) {
      var inv = B.inventory(st.script.project);
      if (!st.pick) st.pick = inv.has.slice();
      var box = h('section', { class: 'panel pasted' });
      box.appendChild(h('div', { class: 'row' }, [
        h('b', { text: 'Script loaded: ' + (st.script.label || st.script.project.meta.title || 'your script') }),
        h('span', { class: 'spacer' }),
        h('button', { class: 'btn ghost sm', type: 'button', text: 'Remove script', onclick: function () { st.script = null; st.pick = null; st.done = false; A.go('build'); } })
      ]));
      box.appendChild(h('p', { class: 'muted', text: 'It has ' + inv.has.length + ' of ' + (inv.has.length + inv.missing.length) + ' features. Ticked = in the script.' }));
      var modes = [['keep', 'Keep it the same, just modify', 'Every feature stays. Only what you type below changes.'], ['add', 'Add what I pick', 'Tick what you want in it, untick what you don\u2019t. Only the ticks decide the features; words below can still rename the character.']];
      box.appendChild(h('div', { class: 'choice' }, modes.map(function (m) {
        return h('button', { class: 'btn ' + (st.mode === m[0] ? 'primary' : ''), type: 'button', 'aria-pressed': st.mode === m[0] ? 'true' : 'false', 'data-mode': m[0], title: m[2], text: m[1], onclick: function () { st.mode = m[0]; A.go('build'); } });
      })));
      box.appendChild(h('p', { class: 'muted', text: modes[st.mode === 'add' ? 1 : 0][2] }));
      var chips = h('div', { class: 'chips' });
      inv.has.concat(inv.missing).forEach(function (id) {
        var on = st.pick.indexOf(id) !== -1, had = inv.has.indexOf(id) !== -1;
        var cb = h('input', { type: 'checkbox', 'data-feature': id });
        cb.checked = st.mode === 'add' ? on : had;
        cb.disabled = st.mode !== 'add';
        cb.addEventListener('change', function () { var i = st.pick.indexOf(id); if (cb.checked && i === -1) st.pick.push(id); if (!cb.checked && i !== -1) st.pick.splice(i, 1); });
        chips.appendChild(h('label', { class: 'chip' + (had ? ' has' : ' missing') }, [cb, ' ' + (NAMES[id] || id) + (had ? '' : ' (missing)')]));
      });
      box.appendChild(chips);
      view.appendChild(box);
    }

    var ta = h('textarea', { rows: 5, 'aria-label': st.script ? 'What should change?' : 'What should your script do?',
      placeholder: st.script ? 'Optional: what should change? e.g. add a sanity meter, no time of day, name her Mara.' : 'e.g. A horror bot named Mara with a sanity meter, dice rolls and memory of what I tell her. Or paste a script to change it.' });
    ta.value = st.text;
    var err = h('div');
    ta.addEventListener('input', function () {
      st.text = ta.value;
      var d = asScript(ta.value);
      /* A (new) script pasted into the box loads it, even when one is already loaded. The chosen mode stays. */
      if (d) { st.script = d; st.pick = null; st.text = ''; st.done = false; A.go('build'); }
    });
    function build() {
      st.text = ta.value;
      if (st.script) {
        var r = B.buildFrom(st.script.project, st.text, { mode: st.mode, on: st.pick });
        A.newProject(r.project, { preset: '', source: 'prompt-edit' });
        st.done = true;
        st.pick = r.on.slice();
        st.msg = (r.added.length ? 'Added ' + r.added.map(function (id) { return NAMES[id] || id; }).join(', ') + '. ' : '') +
          (r.removed.length ? 'Removed ' + r.removed.map(function (id) { return NAMES[id] || id; }).join(', ') + '. ' : '') +
          (!r.added.length && !r.removed.length ? 'Kept every feature the same. ' : '') + 'Now has: ' + r.on.map(function (id) { return NAMES[id] || id; }).join(', ') + '.';
        A.go('build');
        return;
      }
      var r2 = B.build(st.text);
      if (r2.error) { err.innerHTML = ''; err.appendChild(h('div', { class: 'banner warn', text: r2.error })); return; }
      A.newProject(r2.project, { preset: '', source: 'prompt' });
      st.done = true;
      st.msg = 'Built ' + (r2.name ? 'for ' + r2.name + ' ' : '') + 'with ' + r2.on.map(function (id) { return NAMES[id] || id; }).join(', ') + '.';
      A.go('build');
    }
    view.appendChild(ta);
    view.appendChild(err);
    view.appendChild(h('button', { class: 'btn primary big', type: 'button', text: st.script ? 'Update script' : 'Build', onclick: build }));

    if (st.done && A.compiled) {
      var code = A.compiled.code;
      view.appendChild(h('p', { class: 'muted result-msg', text: st.msg }));
      view.appendChild(h('div', { class: 'row' }, [
        h('button', { class: 'btn primary big', type: 'button', text: 'Copy script', onclick: function () { A.copy(code, 'Script'); } }),
        h('button', { class: 'btn big', type: 'button', text: 'Save .js file', onclick: function () { A.save((A.P.meta.character || 'janitor').toLowerCase().replace(/[^a-z0-9]+/g, '-') + '-script.js', code, { type: 'text/javascript' }); } })
      ]));
      view.appendChild(h('p', { class: 'muted', text: 'On Janitor AI: Scripts, Create, Advanced. Paste it, save, then assign it to your character.' }));
      view.appendChild(h('pre', { class: 'code onebox-code', text: code }));
    }
    view.appendChild(h('p', { class: 'onebox-more' }, [h('a', { href: '#quick', text: 'More tools', onclick: function (e) { e.preventDefault(); A.go('quick'); } })]));
    return view;
  };
})(App);
