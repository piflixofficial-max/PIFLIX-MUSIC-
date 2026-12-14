/* PiFlix notifications, drawn by Dynaura (Dynamic Island pill) - static/vendor/dynaura, MIT.
 *
 * The page keeps calling showSysToast(title, msg) / hideSysToast() exactly as before (about 40 call sites). They are
 * thin stubs in index.html that land here once this module has loaded; calls made earlier are queued and replayed.
 *
 *   showSysToast('VOLUME', '40%')              ->  "Volume · 40%"      (short message joins the title)
 *   showSysToast('SYS.ANALYZE_ACTIVE', '...')  ->  spinner pill, stays until hideSysToast()
 *   showSysToast('SYS.ERROR', 'Failed ...')    ->  red "Error" pill that expands to show the text
 *
 * One pill, one id: a new call morphs the pill in place instead of stacking (rapid volume / seek changes stay one pill).
 */
import { createToaster, dynaura } from '/static/vendor/dynaura/vanilla.js';

var ID = 'sys';
var live = false;

var ok = true;
try {
  createToaster({
    position: 'top',                                // a Dynamic Island: top centre, on desktop and phone
    offset: 10,                                     // pixels from the top edge; the phone's notch / safe-area inset is added for you
    theme: {                                        // pure black like the real island, plus the app's copper accent
      background: '#000000', foreground: '#f4f4f5', muted: '#a1a1aa', ring: '#27272a', button: '#27272a',
      success: '#1db954', error: '#f87171', warning: '#fbbf24', info: '#d38a4a', loading: '#d38a4a', live: '#d38a4a'
    },
    swipe: 'edge',
    haptics: false,                                 // a buzz on every volume step would be annoying
    timer: true
  });
} catch (e) { ok = false; console.warn('notifications: Dynaura did not start', e); }

/* ---- turn the old (TITLE, message) pair into a Dynaura toast ---- */
var GENERIC = /^(ERROR|WARNING|WARN|OK|DONE|COMPLETE|SUCCESS|INFO)$/i;

var NAMES = {                                   // the job kinds app.py's start_job() reports, in words
  sync: 'Library sync', remove: 'Removing', import: 'Playlist import', download: 'Downloading', master: 'Master list',
  rescan: 'Rescan', analyze: 'Audio analysis', audio_meta: 'Audio metadata', local: 'Local import', metadata: 'Metadata'
};

function pretty(t) {
  var s = String(t || '').replace(/^SYS\./i, '').replace(/_ACTIVE$/i, '').trim().toLowerCase();
  if (NAMES[s]) return NAMES[s];
  s = s.replace(/[_.]+/g, ' ').trim();
  return s ? s.charAt(0).toUpperCase() + s.slice(1) : 'PiFlix';
}

function classify(title, msg) {
  var all = title + ' ' + msg;
  if (/error|fail|could not|couldn'?t|unable/i.test(all)) return 'error';
  if (/warn|another process/i.test(all)) return 'warning';
  if (/_ACTIVE$/i.test(title) || /(\.\.\.|\u2026)\s*$/.test(msg)) return 'loading';
  if (/complet|success|done|saved|added|finish|synced|refreshed|ready/i.test(msg)) return 'success';
  return 'info';
}

function sys(title, msg) {
  if (!ok) return;
  title = String(title == null ? '' : title);
  msg = String(msg == null ? '' : msg);
  var type = classify(title, msg);
  var bare = title.replace(/^SYS\./i, '').replace(/_ACTIVE$/i, '');
  var head, desc;
  if (GENERIC.test(bare)) {                                    // "SYS.ERROR" says nothing: name the outcome, text goes below
    head = { error: 'Something went wrong', warning: 'Heads up', success: 'Done', info: 'Notice', loading: 'Working' }[type];
    desc = msg;
  } else if (msg && msg.length <= 22 && type !== 'loading') {  // "VOLUME" + "40%" -> one compact line
    head = pretty(title) + ' \u00b7 ' + msg;
  } else {
    head = pretty(title);
    desc = msg;
  }
  var opts = { id: ID, title: head, duration: type === 'loading' ? null : 5000,   // a process stays until hideSysToast(); the rest has a safety timeout
               onDismiss: function () { live = false; } };
  if (desc) opts.description = desc;
  live = true;
  dynaura[type](opts);
}

function hide() { if (!ok) return; live = false; try { dynaura.dismiss(ID); } catch (e) {} }

/* a plain one-off message (the download buttons) - not tied to the sys pill */
function say(msg, type) {
  if (!ok) return;
  var t = String(msg == null ? '' : msg);
  var o = { title: t.length > 46 ? 'Notice' : t, duration: 5000 };
  if (t.length > 46) o.description = t;
  dynaura[type || 'info'](o);
}

window.piflixNotify = { sys: sys, hide: hide, say: say, isLive: function () { return live; }, dynaura: dynaura };

/* replay what the page asked for before this module was ready */
(window.__notifyQ || []).forEach(function (c) { try { (c[0] === 'hide' ? hide : c[0] === 'say' ? say : sys).apply(null, c.slice(1)); } catch (e) {} });
window.__notifyQ = [];
