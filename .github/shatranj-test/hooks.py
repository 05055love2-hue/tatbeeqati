# test-only hooks (never on main): logs + auto open panel + auto link
import sys, re
root = sys.argv[1]
J = root + '/android/app/src/shatranj/java/sa/abunawaf/shell/'
A = root + '/android/app/src/shatranj/assets/panel.html'
def edit(p, a, b):
    s = open(p, encoding='utf-8').read(); assert s.count(a) == 1, (p, a); open(p, 'w', encoding='utf-8').write(s.replace(a, b))
edit(J + 'Marks.java', '    static void set(Context c, int from, int to) {\n',
     '    static void set(Context c, int from, int to) {\n        android.util.Log.d("MARKS", from + "," + to + " board=" + board);\n')
edit(J + 'Bubble.java', '        try { x.makePanel(); } catch (Throwable e) { lastError = "اللوحة: " + e; }\n',
     '        try { x.makePanel(); } catch (Throwable e) { lastError = "اللوحة: " + e; }\n        x.main.postDelayed(x::showPanel, 2000);\n')
edit(J + 'Bubble.java', '        web.addJavascriptInterface(new LinkJs(), "Link");\n',
     '        web.addJavascriptInterface(new LinkJs(), "Link");\n        web.setWebChromeClient(new android.webkit.WebChromeClient(){ public boolean onConsoleMessage(android.webkit.ConsoleMessage m){ android.util.Log.d("PANEL", m.message()); return true; }});\n')
edit(A, '  rebuild(); paintBtns(); update();\n})();',
     "  var _ot = window.onTree; window.onTree = function(d){ var np = d.items.filter(function(it){ return /pawn|king/i.test(it[0]); }).length; console.log('TREE items=' + d.items.length + ' pieces=' + np + ' on=' + link.on + ' mode=' + link.mode); try { _ot(d); } catch(e){ console.log('TREEERR ' + e); } console.log('POS sf=' + (worker && worker.sf) + ' lite=' + sfFailed + ' moves=' + st.moves.join(' ')); };\n"
     "  setTimeout(function(){ try { if (localStorage.getItem('t.linked')) { console.log('NO-TEST-AUTOLINK (second start)'); return; } localStorage.setItem('t.linked','1'); if (!link.on && Link.a11yOn()) document.getElementById('bLink').onclick(); console.log('LINKED ' + link.on + ' ' + link.mode); } catch(e){ console.log('LINKERR ' + e); } }, 4000);\n"
     "  rebuild(); paintBtns(); update();\n})();")
edit(J + 'ChessA11y.java', '        if (json.equals(lastSent)) return; // ما تغيّر شي\n',
     '        android.util.Log.d("SCAN", pkg + " n=" + n + " same=" + json.equals(lastSent));\n        if (json.equals(lastSent)) return; // ما تغيّر شي\n')
edit(J + 'ChessA11y.java', '        if (root == null) return;\n', '        if (root == null) { android.util.Log.d("SCAN", "root=null"); return; }\n')
print('hooks ok')
