/* JSB app: the one-box page.  Type what you want, tap Build, copy the script.
   This is the whole app for most people; everything else sits behind
   "More tools" at the bottom. */
(function (A) {
  'use strict';
  var h = A.h, B = window.JSBPROMPT, J = A.JSB;
  var NAMES = { time: 'time of day', memory: 'memory', emotions: 'mood reading', states: 'reactions', scoring: 'meters', stats: 'stats (HP, gold...)',
    ensemble: 'several characters', lorebook: 'world facts', pacing: 'story pacing', random: 'dice and surprises', ambient: 'atmosphere', style: 'anti-cliche writing', rules: 'if-then rules' };

  A.views.build = function () {
    var st = A.ui.build || (A.ui.build = { text: '', done: false, msg: '' });
    var view = h('div', { class: 'view onebox' });
    view.appendChild(h('h1', { text: 'What should your script do?' }));
    var ta = h('textarea', { rows: 5, 'aria-label': 'What should your script do?', placeholder: 'e.g. A horror bot named Mara with a sanity meter, dice rolls and memory of what I tell her.' });
    ta.value = st.text;
    ta.addEventListener('input', function () { st.text = ta.value; });
    var err = h('div');
    function build() {
      st.text = ta.value;
      var r = B.build(st.text);
      if (r.error) { err.innerHTML = ''; err.appendChild(h('div', { class: 'banner warn', text: r.error })); return; }
      A.newProject(r.project, { preset: '', source: 'prompt' });
      st.done = true;
      st.msg = 'Built ' + (r.name ? 'for ' + r.name + ' ' : '') + 'with ' + r.on.map(function (id) { return NAMES[id] || id; }).join(', ') + '.';
      A.go('build');
    }
    view.appendChild(ta);
    view.appendChild(err);
    view.appendChild(h('button', { class: 'btn primary big', type: 'button', text: 'Build', onclick: build }));

    if (st.done && A.compiled) {
      var code = A.compiled.code;
      view.appendChild(h('p', { class: 'muted', text: st.msg }));
      view.appendChild(h('div', { class: 'row' }, [
        h('button', { class: 'btn primary big', type: 'button', text: 'Copy script', onclick: function () { A.copy(code, 'Script'); } }),
        h('button', { class: 'btn big', type: 'button', text: 'Save .js file', onclick: function () { A.save((A.P.meta.character || 'janitor') .toLowerCase().replace(/[^a-z0-9]+/g, '-') + '-script.js', code, { type: 'text/javascript' }); } })
      ]));
      view.appendChild(h('p', { class: 'muted', text: 'On Janitor AI: Scripts, Create, Advanced. Paste it, save, then assign it to your character.' }));
      view.appendChild(h('pre', { class: 'code onebox-code', text: code }));
    }
    view.appendChild(h('p', { class: 'onebox-more' }, [h('a', { href: '#quick', text: 'More tools', onclick: function (e) { e.preventDefault(); A.go('quick'); } })]));
    return view;
  };
})(App);
