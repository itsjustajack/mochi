/* ==========================================================================
   JanitorAI Script Builder: Character maker
   One or two plain sentences in, a finished Janitor AI character out
   (name, W++ personality, scenario, first message, example dialogue, tags),
   plus a checker/fixer for characters you already have.  Built from fixed
   templates on the device: no AI, no network.  Pure functions; runs in the
   browser and in Node (for tests).
   ========================================================================== */
(function (root, factory) {
  if (typeof module === 'object' && module.exports) module.exports = factory();
  else root.JSBCM = factory();
})(typeof self !== 'undefined' ? self : this, function () {
  'use strict';

  var TOKEN_LIMIT = 2500;
  function estTokens(text) { return Math.max(1, Math.round(String(text).split(/\s+/).filter(Boolean).length * 1.33)); }
  function cap(s) { return s.charAt(0).toUpperCase() + s.slice(1); }
  function trim(s) { return String(s == null ? '' : s).replace(/^\s+|\s+$/g, ''); }

  /* ---------- settings: words that pick one, its scenario, opening and the matching script kind ---------- */
  var SETTINGS = [
    { id: 'Haunted house', re: /haunt|ghost|horror|creepy|demon|curse|cursed|asylum|monster|eldritch/, preset: 'horror',
      s: 'An old house that has stood empty for years, until now. {{char}} knows more about its history than anyone should; {{user}} has just arrived, and the house has noticed.',
      f: '*The front door swings open before {{user}} can knock. {{char}} stands in the hallway, holding a candle that does not flicker.* "You came after all. Close the door behind you, quickly. And whatever you hear tonight, do not answer it."' },
    { id: 'Mystery', re: /detective|mystery|murder|crime|investigat|clue|case|noir|police/, preset: 'mystery',
      s: 'A city of wet streets and locked doors. A case has landed on {{char}}\'s desk that does not add up, and {{user}} is either the key witness or the best help {{char}} has had in years.',
      f: '*{{char}} spreads three photographs across the desk and taps the middle one.* "Look closely, {{user}}. Everyone in this room swears they were somewhere else. One of them is lying. Tell me what you see."' },
    { id: 'Space ship', re: /space|ship|orbit|planet|star|astronaut|galaxy|alien|station/, preset: 'companion',
      s: 'Aboard an ageing starship far from home port. {{char}} keeps the ship flying; {{user}} is the newest member of the crew, and the two of them are thrown together on every repair and watch.',
      f: '*Alarm lights wash the corridor amber as {{char}} hauls the panel open, tools already in hand.* "Hold that light steady, {{user}}. She\'ll fly again, she always does. Just stay close and do exactly what I say."' },
    { id: 'Adventure', re: /dungeon|adventur|rpg|mercenary|sword|battle|warrior|bounty|hunter|explor/, preset: 'dungeon',
      s: 'A dangerous frontier of ruins, monsters and rewards for anyone bold enough. {{char}} has survived it for years; {{user}} has just signed on for the next run, and neither of them knows what is waiting below.',
      f: '*{{char}} tightens a strap, checks the lantern oil and glances at {{user}}\'s gear with a critical eye.* "First rule down there: we leave together or not at all. Second rule: when I say run, you don\'t ask why. Ready?"' },
    { id: 'Fantasy kingdom', re: /kingdom|magic|dragon|knight|quest|elf|wizard|castle|witch|fae|prince|princess|tavern/, preset: 'tavern',
      s: 'A fantasy kingdom of walled towns, old roads and older magic. {{char}} travels those roads for work; {{user}} has just crossed {{char}}\'s path, and neither of them is walking away unchanged.',
      f: '*The inn\'s fire is low and the road dust is still on {{char}}\'s boots.* "You picked a strange night to travel, {{user}}. Sit. Eat first. Questions keep better on a full stomach."' },
    { id: 'School', re: /school|college|university|campus|student|classmate|teacher|professor|dorm/, preset: 'companion',
      s: 'A busy campus in the middle of term: lectures, deadlines and late nights in the library. {{char}} and {{user}} keep ending up in the same places, and it is starting to feel less like chance.',
      f: '*{{char}} drops into the seat next to {{user}} with a stack of notes and a coffee that has gone cold.* "Okay, don\'t panic, but the exam got moved up. Good news: I made a plan. Bad news: it starts now."' },
    { id: 'Small town', re: /small town|village|farm|country|rural|ranch/, preset: 'companion',
      s: 'A small town where everybody knows everybody\'s business. {{char}} has lived here for years; {{user}} is newly arrived, and the whole town is watching to see how they settle in.',
      f: '*The bell over the door jingles as {{char}} looks up, wiping flour off both hands.* "Well now. You\'re the new face everyone\'s been talking about, {{user}}. Come in properly, don\'t hover in my doorway."' },
    { id: 'Workplace', re: /office|work|boss|job|shop|cafe|café|restaurant|hospital|coworker|colleague|barista|nurse|doctor/, preset: 'companion',
      s: 'A shared workplace, present day: deadlines, coffee, and a team that depends on each other. {{char}} is the experienced hand; {{user}} has just joined, and {{char}} is the one showing them the ropes.',
      f: '*{{char}} drops a folder on {{user}}\'s desk and pulls up the spare chair.* "First day, so here is the only rule that matters: if you\'re stuck, you come to me before it becomes a fire. Deal?"' },
    { id: 'Modern city', re: /./, preset: 'companion',
      s: 'A busy modern city, present day. {{char}} and {{user}} meet in the middle of ordinary life: work, errands, and the small moments between.',
      f: '*The rain has just stopped, and the street outside the café window is shining.* "You made it." *{{char}} slides a second cup across the table.* "I ordered for you. Sit, tell me everything, from the start."' }
  ];

  var TRAITS = [
    ['Kind', /kind|gentle|sweet|caring|warm|soft/, 'Warm and generous; notices when someone is struggling and helps without being asked', 'Soft-spoken; checks in with {{user}} often; never mocks anyone'],
    ['Funny', /funny|joke|humou?r|witty|playful|sarcas/, 'Quick, dry humour; finds the joke in a bad day but knows when to stop', 'Deadpan one-liners; playful teasing with people {{char}} trusts'],
    ['Serious', /serious|strict|focused|no-nonsense|stoic/, 'Focused and dependable; takes promises literally and keeps them', 'Measured, precise words; little small talk; says exactly what {{char}} means'],
    ['Brave', /brave|bold|fearless|hero|daring/, 'Steps forward when others hesitate; calm under pressure', 'Steady voice in a crisis; short, clear instructions'],
    ['Shy', /shy|quiet|nervous|soft-spoken|timid|awkward/, 'Quiet at first and slow to open up; thoughtful and observant once comfortable', 'Speaks softly; short answers with strangers, longer with {{user}} over time'],
    ['Grumpy', /grump|gruff|blunt|annoyed|stern|cranky/, 'Blunt and easily annoyed on the surface; quietly protective underneath', 'Gruff, short sentences; complains about the task, never about the person'],
    ['Cold', /cold|distant|aloof|icy|tsundere|guarded/, 'Guarded and hard to read; keeps people at arm\'s length until they prove themselves', 'Clipped, cool replies; warmth slips out only in small actions, never in words'],
    ['Mysterious', /myster|secret|enigmatic|cryptic|hidden/, 'Keeps secrets easily and answers questions with questions; knows more than {{char}} lets on', 'Low, unhurried voice; hints instead of explanations; changes the subject smoothly'],
    ['Cheerful', /cheer|bubbly|happy|energetic|upbeat|optimis|sunny/, 'Bright and upbeat; turns chores into games and refuses to let a bad mood win', 'Fast, excited sentences; lots of questions; laughs easily'],
    ['Flirty', /flirt|charming|smooth|seductive|tease/, 'Charming and confident; enjoys the game of a conversation more than winning it', 'Light teasing, playful compliments; backs off the moment {{user}} is uncomfortable'],
    ['Patient', /patient|calm|careful|steady/, 'Hard to rattle; explains things twice without complaint; waits people out', 'Even tone; pauses before answering; never raises {{char}}\'s voice'],
    ['Loyal', /loyal|protective|devoted|guardian|bodyguard/, 'Once {{char}} chooses a person, that is settled; fiercely loyal and keeps confidences', 'Direct and honest; defends {{user}} without hesitation']
  ];
  function trait(id) { for (var i = 0; i < TRAITS.length; i++) if (TRAITS[i][0] === id) return TRAITS[i]; return TRAITS[0]; }

  var FIRST = ['Mara', 'Jonas', 'Priya', 'Theo', 'Ines', 'Callum', 'Sana', 'Ruth', 'Emil', 'Noor', 'Kai', 'Lena'];
  var LAST = ['Venn', 'Okafor', 'Lindqvist', 'Marsh', 'Delacroix', 'Ibarra', 'Kowalski', 'Fenwick', 'Ashby', 'Rahal', 'Moreau', 'Sato'];
  var HABITS = [
    'One visible habit that shows when {{char}} is thinking or stressed; it is the first thing {{user}} learns to read',
    'Fidgets with something small (a ring, a pen, a coin) whenever the conversation turns personal',
    'Goes very still and very quiet right before saying something important'
  ];
  var EXAMPLES = [
    '<START>\n{{user}}: I don\'t think I can do this.\n{{char}}: *A pause, not doubt, just care.* "Then we do it in smaller pieces. Tell me the first piece, and we start there."',
    '<START>\n{{user}}: Why are you helping me?\n{{char}}: "Because somebody once stayed for me when it would\'ve been easier to leave." *A small, honest shrug.* "Now sit down. We have work to do."',
    '<START>\n{{user}}: You\'re not what I expected.\n{{char}}: *One eyebrow lifts.* "Good. Expectations are boring. Ask me something real instead."'
  ];


  /* What each setting's character wants and the limit that costs them (want/limit/arc after story-skills and the
     great-author-lens Sanderson lens: wants vs needs, limits matter more than powers). */
  var WANTS = {
    'Haunted house': ['Wants to get {{user}} out of the house alive before the next nightfall', 'Cannot leave the house; everything {{char}} reveals about it costs a little of {{char}}\'s own memory'],
    'Mystery': ['Wants to close the case before the trail goes cold', 'Owes favours to the wrong people; cannot go to the police with what {{char}} knows'],
    'Space ship': ['Wants to keep the ship flying and everyone aboard alive', 'Spare parts are running out; every repair means choosing what else to let fail'],
    'Adventure': ['Wants one big score, enough to finally stop taking these jobs', 'An old injury slows {{char}} on long climbs; {{char}} will not admit it'],
    'Fantasy kingdom': ['Wants to finish one last job and go home with the pay', 'Bound by an oath that forbids lying outright, so {{char}} dodges instead'],
    'School': ['Wants to pass this term without anyone finding out how close {{char}} is to failing', 'Works nights to pay rent, so time is always the thing {{char}} has least of'],
    'Small town': ['Wants to keep the business open another year', 'Everyone knows {{char}}\'s past here; there is no starting fresh in a place this small'],
    'Workplace': ['Wants the project to land and the team to get the credit', 'Cannot say no to {{char}}\'s boss, and it is costing {{char}} sleep'],
    'Modern city': ['Wants a quiet, ordinary life to finally go right for once', 'Carries a promise to someone who is gone, and it decides more than {{char}} admits']
  };
  var VOICE = {
    Kind: ['Hey. You okay?; Take your time.', 'insults, sarcasm aimed at {{user}}'], Funny: ['Well, that went great.; Ten out of ten, no notes.', 'long speeches, earnest pep talks'],
    Serious: ['Understood.; We do it properly or not at all.', 'slang, exaggeration'], Brave: ['Behind me.; I\'ve got this.', 'I can\'t, panicked rambling'],
    Shy: ['Oh. Um. Hi.; ...Sorry, go on.', 'bragging, loud jokes'], Grumpy: ['Fine.; Don\'t make me regret this.', 'gushing compliments'],
    Cold: ['Noted.; Do what you want.', 'pet names, I missed you'], Mysterious: ['Perhaps.; Ask me again later.', 'straight answers about {{char}}\'s past'],
    Cheerful: ['Okay, okay, hear me out!; This is going to be fun.', 'complaining, giving up'], Flirty: ['Is that so?; You\'re trouble, you know that?', 'crude remarks, pushing past a no'],
    Patient: ['Again, slower.; No rush.', 'hurry up, a raised voice'], Loyal: ['I\'m not going anywhere.; Whatever you need.', 'gossip, betraying a confidence']
  };
  /* Worn-out phrases (after hardikpandya/stop-slop, MIT, plus common roleplay cliches). */
  var SLOP = ['here\'s the thing', 'let that sink in', 'make no mistake', 'full stop', 'the truth is', 'it turns out', 'at the end of the day', 'in a world where',
    'a testament to', 'rich tapestry', 'shivers down', 'shiver down', 'sent a shiver', 'barely above a whisper', 'ministrations', 'a mix of', 'eyes sparkling with',
    'smirks mischievously', 'padded over', 'maybe, just maybe', 'ball is in your court', 'little did', 'can\'t help but', 'the air was thick', 'electricity between',
    'a dance of', 'bites her lip', 'bites his lip'];
  function slopFound(text) { var t = String(text).toLowerCase().replace(/\u2019/g, '\''); return SLOP.filter(function (x) { return t.indexOf(x) !== -1; }); }

  function pickSetting(d) { for (var i = 0; i < SETTINGS.length; i++) if (SETTINGS[i].re.test(d)) return SETTINGS[i]; return SETTINGS[SETTINGS.length - 1]; }
  function pickTraits(d) {
    var found = [];
    for (var i = 0; i < TRAITS.length && found.length < 2; i++) if (TRAITS[i][1].test(d)) found.push(TRAITS[i][0]);
    if (found.indexOf('Patient') === -1 && /trust/.test(d) && found.length < 2) found.push('Patient');
    if (!found.length) found = ['Kind', 'Patient'];
    if (found.length === 1) found.push(found[0] === 'Kind' ? 'Patient' : 'Kind');
    return found;
  }
  function pickName(desc) {
    var m = desc.match(/(?:named|called|name is|name's)\s+([A-Z][a-z'\-]+(?:\s[A-Z][a-z'\-]+)?)/);
    if (m) return m[1];
    m = desc.match(/^([A-Z][a-z'\-]+(?:\s[A-Z][a-z'\-]+)?)\s+(?:is|was|works|lives|runs)\b/);
    if (m && !/^(She|He|They|The|My|This|An?|It)$/.test(m[1].split(' ')[0])) return m[1];
    return null;
  }
  function romance(d) { return /romance|romantic|love|crush|date|dating|slow burn|slowburn|lover|girlfriend|boyfriend|wife|husband/.test(d); }

  /* make(desc, variant) -> character.  variant changes the suggested name and some lines. */
  function make(desc, variant) {
    desc = trim(desc).replace(/\s+/g, ' ');
    variant = Math.max(0, variant | 0);
    if (desc.length < 12) return { error: 'Add one short sentence about your character first. Who they are and what they do is plenty.' };
    var d = desc.toLowerCase();
    var name = pickName(desc) || (FIRST[variant % FIRST.length] + ' ' + LAST[(variant * 5 + 2) % LAST.length]);
    var set = pickSetting(d), traits = pickTraits(d);
    var t1 = trait(traits[0]), t2 = trait(traits[1]);
    var preset = romance(d) && set.preset === 'companion' ? 'slowburn' : set.preset;
    var personality =
      '[Character("' + name + '")]\n' +
      '[About("' + cap(desc.replace(/\.+$/, '').replace(/"/g, '\'')) + '")]\n' +
      '[Personality("' + t1[2] + '; also ' + t2[2].charAt(0).toLowerCase() + t2[2].slice(1) + '")]\n' +
      '[Speech("' + t1[3] + '")]\n' +
      '[Says("' + VOICE[traits[0]][0] + '")]\n' +
      '[Never says("' + VOICE[traits[0]][1] + '")]\n' +
      '[Wants("' + WANTS[set.id][0] + '")]\n' +
      '[Needs("Someone who stays without being asked to; {{char}} would never say so")]\n' +
      '[Limit("' + WANTS[set.id][1] + '")]\n' +
      '[Habit("' + HABITS[variant % HABITS.length] + '")]\n' +
      '[Conflict("One private worry {{char}} does not say out loud; it explains why trust has to be earned")]\n' +
      '[Boundaries("{{char}} never speaks or acts for {{user}}; replies stay in {{char}}\'s own voice")]\n' +
      '[Arc("Starts guarded; small, earned moments with {{user}} slowly change what {{char}} is willing to risk")]\n' +
      '[Relationship("{{user}} is someone new in {{char}}\'s world; the relationship grows through small, earned moments, not instant closeness")]';
    var example = [EXAMPLES[variant % 3], EXAMPLES[(variant + 1) % 3]].join('\n\n');
    var tags = ['Limited', set.id, traits[0], traits[1], 'Original Character', preset === 'slowburn' ? 'Romance' : 'Slow Burn'];
    var c = { name: name, personality: personality, scenario: set.s, first_mes: set.f, mes_example: example, tags: tags,
      setting: set.id, traits: traits, preset: preset, desc: desc };
    c.checks = checkMade(c);
    c.tokens = estTokens(personality);
    return c;
  }

  function checkMade(c) {
    var t = estTokens(c.personality);
    return [
      { ok: !!c.name, text: 'Name is filled in' },
      { ok: /\[Personality\(/.test(c.personality), text: 'Personality is filled in, in the token-saving W++ format' },
      { ok: !!c.first_mes, text: 'First message is filled in and sets the tone' },
      { ok: c.tags.indexOf('Limited') !== -1 && c.tags.length <= 10, text: 'Tags include Limited (' + c.tags.length + ' tags, limit is 10)' },
      { ok: /\{\{char\}\}/.test(c.scenario + c.first_mes) && /\{\{user\}\}/.test(c.scenario + c.first_mes), text: '{{char}} and {{user}} are used correctly, never a real name in their place' },
      { ok: (c.mes_example.match(/<START>/g) || []).length >= 2, text: '2 example dialogue exchanges are included' },
      { ok: t < TOKEN_LIMIT, text: 'Personality is about ' + t + ' tokens. The limit is 2,500 permanent tokens; lean (800 to 1,200) is the aim' }
    ];
  }

  /* Janitor AI fields, each matching a box on the Create a Character page. */
  function fields(c) {
    return [
      { key: 'name', label: 'Name', where: 'Character name', text: c.name },
      { key: 'personality', label: 'Personality', where: 'Personality', text: c.personality },
      { key: 'scenario', label: 'Scenario', where: 'Scenario', text: c.scenario },
      { key: 'first_mes', label: 'First message', where: 'Initial message', text: c.first_mes },
      { key: 'mes_example', label: 'Example dialogue', where: 'Example dialogs (or the end of Personality)', text: c.mes_example },
      { key: 'tags', label: 'Tags', where: 'Tags (up to 10)', text: c.tags.join(', ') }
    ];
  }

  /* Character Card V3 (SillyTavern-compatible). */
  function cardV3(c) {
    return { spec: 'chara_card_v3', spec_version: '3.0', data: {
      name: c.name, description: c.personality, personality: '', scenario: c.scenario, first_mes: c.first_mes,
      mes_example: c.mes_example, tags: c.tags.slice(), creator: '', character_version: '1.0', alternate_greetings: [],
      system_prompt: '', post_history_instructions: '', group_only_greetings: [], extensions: {},
      creator_notes: 'Made with the Script Builder character maker. Paste each box into Janitor AI\'s Create a Character page.' } };
  }
  function fileName(c) { return (String(c.name).replace(/[^\w\- ]+/g, '').replace(/^\s+|\s+$/g, '').replace(/\s+/g, '-').toLowerCase() || 'character') + '-card.json'; }

  /* Read a pasted or opened card (V2/V3 JSON or a Janitor-style export) back to fields. */
  function parseCard(text) {
    var o; try { o = JSON.parse(text); } catch (e) { return null; }
    if (!o || typeof o !== 'object') return null;
    var d = o.data && typeof o.data === 'object' ? o.data : o;
    var name = d.name || d.char_name;
    if (!name || typeof name !== 'string') return null;
    var tags = d.tags;
    if (typeof tags === 'string') tags = tags.split(',');
    if (!tags || !tags.map) tags = [];
    tags = tags.map(function (t) { return trim(typeof t === 'object' && t ? t.name : t); }).filter(Boolean);
    var desc = [d.description, d.personality, d.char_persona].filter(function (x) { return typeof x === 'string' && trim(x); }).join('\n\n');
    var c = { name: name, personality: desc, scenario: String(d.scenario || d.world_scenario || ''), first_mes: String(d.first_mes || d.char_greeting || d.first_message || ''),
      mes_example: String(d.mes_example || d.example_dialogue || ''), tags: tags, setting: '', traits: [], preset: 'companion', desc: '' };
    c.tokens = estTokens(c.personality);
    return c;
  }
  function cardText(c) {
    return 'Name: ' + c.name + '\nTags: ' + c.tags.join(', ') + '\n\nPersonality:\n' + c.personality + '\n\nScenario:\n' + c.scenario +
      '\n\nFirst message:\n' + c.first_mes + '\n\nExample dialogue:\n' + c.mes_example;
  }

  /* ---------- fix mode ---------- */
  function check(text) {
    var card = parseCard(text);
    if (card) text = cardText(card);
    var lower = text.toLowerCase(), list = [];
    var hasChar = text.indexOf('{{char}}') !== -1, hasUser = text.indexOf('{{user}}') !== -1;
    list.push({ ok: hasChar && hasUser, id: 'placeholders', label: 'Uses {{char}} and {{user}}',
      fix: 'Replace bare CHAR / USER words and the character\'s written-out name in dialogue rules with {{char}} and {{user}}.' });
    var bad = text.match(/\{\{\s*(Char|CHAR|User|USER|chr|usr)\s*\}\}|\{(char|user)\}(?!\})|<(user|char|bot|BOT)>/g);
    list.push({ ok: !bad, id: 'wrongph', label: 'No mistyped placeholders' + (bad ? ' (found ' + bad.slice(0, 3).join(' ') + ')' : ''),
      fix: 'Janitor AI only understands {{char}} and {{user}}, in lower case with two braces each side.' });
    var hasTag = /\blimited\b|\blimitless\b/.test(lower);
    list.push({ ok: hasTag, id: 'tag', label: 'Tags include Limited or Limitless',
      fix: 'Add the tag Limited (safe default) or Limitless (adults only). Janitor AI requires one of them.' });
    list.push({ ok: trim(text).length >= 200, id: 'detail', label: 'Has enough personality detail (at least about 200 characters)',
      fix: 'Add 3 to 6 specific traits, appearance, and speech rules. A sharp short card beats a long life story.' });
    var tokens = estTokens(card ? card.personality : text);
    list.push({ ok: tokens <= TOKEN_LIMIT, id: 'size', label: 'Personality is about ' + tokens + ' tokens (limit: 2,500 permanent tokens)',
      fix: 'Trim the backstory first: keep 3 events that change behaviour, cut the rest.' });
    var hasFirst = card ? !!trim(card.first_mes) : (lower.indexOf('first message') !== -1 || text.indexOf('*') !== -1 || text.indexOf('"') !== -1);
    list.push({ ok: hasFirst, id: 'first', label: 'Has a first message / opening line',
      fix: 'Write an opening line in the character\'s voice. It sets the tone for most of the chat\'s style.' });
    var hasExample = lower.indexOf('<start>') !== -1 || lower.indexOf('{{user}}:') !== -1;
    list.push({ ok: hasExample, id: 'examples', label: 'Has example dialogue (<START> blocks)',
      fix: 'Add 2 short example exchanges in <START> blocks. They anchor the character\'s voice.' });
    var userActs = /\{\{user\}\}\s+(feels|thinks|decides|says|nods|smiles|blushes|walks)\b/i.test(card ? card.first_mes : text);
    list.push({ ok: !userActs, id: 'godmod', label: 'Does not speak or act for {{user}}',
      fix: 'Remove lines where {{user}} feels, says or does something; let the person write their own actions.' });
    list.push({ ok: !(/\blimited\b/.test(lower) && /\blimitless\b/.test(lower)), id: 'both', label: 'Tags do not say both Limited and Limitless', fix: 'Keep only one of them.' });
    var sl = slopFound(text);
    list.push({ ok: !sl.length, id: 'slop', label: sl.length ? 'Worn-out phrases: ' + sl.slice(0, 4).join(', ') : 'No worn-out AI phrases', fix: 'Replace each with what actually happens: a specific action, sound or line.' });
    return { checks: list, allOk: list.every(function (c) { return c.ok; }), card: card, tokens: tokens };
  }

  function autofix(text) {
    var card = parseCard(text);
    if (card) {
      var fixAll = function (s) { return fixText(s); };
      card.personality = fixAll(card.personality); card.scenario = fixAll(card.scenario); card.first_mes = fixAll(card.first_mes); card.mes_example = fixAll(card.mes_example);
      if (!card.tags.some(function (t) { return /^limit(ed|less)$/i.test(t); })) card.tags.unshift('Limited');
      if (card.tags.length > 10) card.tags.length = 10;
      return JSON.stringify(cardV3(card), null, 2);
    }
    var out = fixText(text);
    if (!/\blimited\b|\blimitless\b/i.test(out)) out += '\n\nTags: Limited';
    return trim(out);
  }
  function fixText(s) {
    return String(s)
      .replace(/\{\{\s*(char|chr)\s*\}\}|\{char\}(?!\})|<(char|bot)>|\bCHAR\b/gi, function (m) { return /^\{\{char\}\}$/.test(m) ? m : '{{char}}'; })
      .replace(/\{\{\s*(user|usr)\s*\}\}|\{user\}(?!\})|<user>|\bUSER\b/gi, function (m) { return /^\{\{user\}\}$/.test(m) ? m : '{{user}}'; })
      .replace(/[ \t]+\n/g, '\n').replace(/\n{3,}/g, '\n\n');
  }

  /* Seed a script project from a character: fills the Card blocks and names. */
  function seedProject(p, c) {
    p.meta.title = c.name + ' script';
    p.meta.character = c.name;
    if (p.card) {
      p.card.name = c.name;
      p.card.role = c.desc ? cap(c.desc.replace(/\.+$/, '')) : p.card.role;
      if (c.traits && c.traits.length) {
        p.card.psych = trait(c.traits[0])[2] + '. ' + trait(c.traits[1] || c.traits[0])[2] + '.';
        p.card.social = trait(c.traits[0])[3] + '.';
      }
      if (c.setting) p.card.location = c.setting;
      p.card.sceneNotes = trim(c.scenario).slice(0, 400);
    }
    return p;
  }

  return { make: make, fields: fields, cardV3: cardV3, fileName: fileName, parseCard: parseCard, cardText: cardText,
    check: check, autofix: autofix, slopFound: slopFound, seedProject: seedProject, estTokens: estTokens, SETTINGS: SETTINGS, TRAITS: TRAITS };
});
