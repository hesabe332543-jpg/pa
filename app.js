(() => {
  "use strict";

  const STORAGE_KEY = "rafiki-code-project-v1";
  const MAX_FILES = 100;
  const MAX_PROJECT_BYTES = 2 * 1024 * 1024;
  const $ = (id) => document.getElementById(id);
  const defaultFiles = [
    { name: "index.html", content: `<!doctype html>
<html lang="ar" dir="rtl">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>مشروعي الجميل</title>
</head>
<body>
  <main class="welcome">
    <div class="symbol">ر</div>
    <p class="tag">أول خطوة في عالم الويب</p>
    <h1>مرحباً بك في مشروعي!</h1>
    <p>هذه صفحة تجريبية. غيّر النص أو الألوان وشاهد النتيجة مباشرة.</p>
    <button id="helloButton">جرّب الزر</button>
    <small id="message">صمّم شيئاً جميلاً اليوم ✨</small>
  </main>
</body>
</html>` },
    { name: "style.css", content: `*{box-sizing:border-box}
body{margin:0;min-height:100vh;display:grid;place-items:center;background:linear-gradient(135deg,#e8fbff,#f4f1ff);font-family:Tahoma,Arial,sans-serif;color:#18313c}
.welcome{width:min(90%,520px);padding:42px 28px;text-align:center;background:#fff;border:1px solid #d9eef1;border-radius:26px;box-shadow:0 22px 65px #174a5b18}
.symbol{width:64px;height:64px;margin:auto;display:grid;place-items:center;border-radius:20px;background:#d9fbff;color:#087d8c;font-size:34px;font-weight:bold}
.tag{margin-top:24px;color:#07899b;font-size:13px;font-weight:bold}
h1{font-size:clamp(24px,5vw,36px);margin:10px 0}
.welcome p:not(.tag){color:#61747e;line-height:1.9}
button{margin:18px 0 12px;padding:12px 24px;border:0;border-radius:12px;background:#087f91;color:white;font-weight:bold;cursor:pointer}
small{display:block;color:#74858d}` },
    { name: "script.js", content: `document.getElementById("helloButton")?.addEventListener("click", () => {
  document.getElementById("message").textContent = "أحسنت! أنت تصنع الويب بنفسك 🎉";
});` }
  ];

  let project = { id: "p-" + Date.now(), name: "مشروعي الأول", files: defaultFiles.map(f => ({...f})) };
  let activeFile = "index.html";
  let openFiles = ["index.html", "style.css", "script.js"];
  let saveTimer = null;
  let previewTimer = null;
  let lastPreviewUrl = null;

  function escapeHtml(value) {
    return String(value).replace(/[&<>"']/g, (c) => ({ "&":"&amp;", "<":"&lt;", ">":"&gt;", '"':"&quot;", "'":"&#39;" }[c]));
  }
  function extension(name) { return (name.split(".").pop() || "").toLowerCase(); }
  function getFile(name) { return project.files.find(f => f.name === name); }
  function validProjectPath(name) {
    return typeof name === "string" && name.length <= 180 && !name.startsWith("/") &&
      !name.includes("\\") && name.split("/").every(part => part && part !== "." &&
      part !== ".." && !part.startsWith(".") && /^[\w\u0600-\u06ff .-]{1,80}$/.test(part));
  }
  function toast(message, type = "ok") {
    const item = document.createElement("div");
    item.className = "toast" + (type === "error" ? " error" : "");
    item.textContent = message;
    $("toastRegion").appendChild(item);
    setTimeout(() => item.remove(), 3200);
  }
  function setSaveState(state) {
    const el = $("saveState");
    el.classList.toggle("saving", state === "saving");
    el.classList.toggle("error", state === "error");
    el.lastChild.textContent = state === "saving" ? " جارٍ الحفظ" : state === "error" ? " تعذّر الحفظ" : " محفوظ محلياً";
  }
  function saveProject(showMessage = false) {
    setSaveState("saving");
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(project));
      setSaveState("saved");
      if (showMessage) toast("تم حفظ المشروع على هذا الجهاز.");
    } catch (error) {
      setSaveState("error");
      toast("مساحة التخزين ممتلئة. صدّر مشروعك ZIP للاحتفاظ بنسخة.", "error");
    }
  }
  function scheduleSave() {
    setSaveState("saving");
    clearTimeout(saveTimer);
    saveTimer = setTimeout(() => saveProject(false), 450);
  }
  function loadProject() {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (!raw) return;
      const parsed = JSON.parse(raw);
      if (parsed && typeof parsed.name === "string" && Array.isArray(parsed.files) && parsed.files.length) {
        const valid = parsed.files.filter(f => f && typeof f.name === "string" && typeof f.content === "string" && validProjectPath(f.name));
        if (valid.length) project = { id: parsed.id || ("p-" + Date.now()), name: parsed.name.slice(0, 60), files: valid.slice(0, MAX_FILES) };
      }
    } catch (error) { console.warn("تعذّر تحميل الحفظ المحلي", error); }
    if (!getFile(activeFile)) activeFile = project.files[0].name;
    openFiles = [activeFile];
  }
  function renderFiles() {
    $("fileList").innerHTML = "";
    project.files.forEach(file => {
      const ext = extension(file.name);
      const button = document.createElement("button");
      button.className = "file-item" + (file.name === activeFile ? " active" : "");
      button.dataset.ext = ext;
      button.innerHTML = '<span class="file-icon">' + escapeHtml(ext.slice(0, 3).toUpperCase() || "TXT") + '</span><span class="file-name"></span>';
      button.querySelector(".file-name").textContent = file.name;
      button.addEventListener("click", () => openFile(file.name));
      $("fileList").appendChild(button);
    });
    $("fileCount").textContent = project.files.length + " ملفات";
    $("projectName").textContent = project.name;
    $("mobileProjectName").textContent = project.name;
  }
  function renderTabs() {
    $("tabs").innerHTML = "";
    openFiles.filter(name => getFile(name)).forEach(name => {
      const tab = document.createElement("button");
      tab.className = "tab" + (name === activeFile ? " active" : "");
      tab.textContent = name;
      tab.setAttribute("role", "tab");
      tab.setAttribute("aria-selected", String(name === activeFile));
      tab.addEventListener("click", () => openFile(name));
      $("tabs").appendChild(tab);
    });
  }
  function updateLines() {
    const lines = $("codeEditor").value.split("\n").length;
    $("lineNumbers").textContent = Array.from({length: lines}, (_, i) => i + 1).join("\n");
  }
  function updateCursor() {
    const area = $("codeEditor");
    const before = area.value.slice(0, area.selectionStart);
    const rows = before.split("\n");
    $("cursorInfo").textContent = "السطر " + rows.length + " · العمود " + (rows[rows.length - 1].length + 1);
  }
  function openFile(name) {
    const file = getFile(name);
    if (!file) return;
    const current = getFile(activeFile);
    if (current) current.content = $("codeEditor").value;
    activeFile = name;
    if (!openFiles.includes(name)) openFiles.push(name);
    $("codeEditor").value = file.content;
    $("currentFileName").textContent = name;
    $("languagePill").textContent = extension(name).toUpperCase() || "TEXT";
    $("editorStatus").textContent = "جاهز";
    updateLines(); updateCursor(); renderFiles(); renderTabs();
    $("sidebar").classList.remove("open");
  }
  function syncEditor() {
    const file = getFile(activeFile);
    if (file) file.content = $("codeEditor").value;
    updateLines(); updateCursor(); scheduleSave();
    $("editorStatus").textContent = "تم التعديل";
    if (localStorage.getItem("rafiki-live-preview") !== "0") schedulePreview();
  }
  function createFile() {
    showDialog("إنشاء ملف جديد", '<label class="field-label" for="newFileName">اسم الملف مع الامتداد، مثل page.html</label><input class="dialog-input" id="newFileName" maxlength="80" placeholder="page.html" dir="ltr">', [
      {label:"إلغاء", action:closeDialog},
      {label:"إنشاء", primary:true, action:() => {
        const name = $("newFileName").value.trim();
        if (!/^[\w\-. ]{1,80}$/.test(name) || !name.includes(".") || name.startsWith(".")) { toast("اكتب اسماً صحيحاً مثل page.html", "error"); return; }
        if (getFile(name)) { toast("يوجد ملف بهذا الاسم بالفعل.", "error"); return; }
        if (project.files.length >= MAX_FILES) { toast("وصل المشروع إلى الحد الأقصى للملفات.", "error"); return; }
        project.files.push({name, content: extension(name) === "html" ? '<!doctype html>\n<html lang="ar" dir="rtl">\n<head>\n<meta charset="utf-8">\n<meta name="viewport" content="width=device-width, initial-scale=1">\n<title>صفحة جديدة</title>\n</head>\n<body>\n  <h1>مرحباً!</h1>\n</body>\n</html>' : ""});
        closeDialog(); openFile(name); saveProject(); toast("تم إنشاء " + name);
      }}
    ]);
    setTimeout(() => $("newFileName")?.focus(), 50);
  }
  function showDialog(title, html, actions = []) {
    $("dialogTitle").textContent = title;
    $("dialogContent").innerHTML = html;
    $("dialogActions").innerHTML = "";
    actions.forEach(item => {
      const btn = document.createElement("button");
      btn.className = "button " + (item.primary ? "button-primary" : "button-quiet");
      btn.textContent = item.label;
      btn.addEventListener("click", item.action);
      $("dialogActions").appendChild(btn);
    });
    const dialog = $("appDialog");
    if (typeof dialog.showModal === "function") dialog.showModal();
    else dialog.setAttribute("open", "");
  }
  function closeDialog() {
    const dialog = $("appDialog");
    if (typeof dialog.close === "function" && dialog.open) dialog.close();
    else dialog.removeAttribute("open");
  }
  function confirmDelete() {
    if (project.files.length <= 1) { toast("يجب أن يبقى في المشروع ملف واحد على الأقل.", "error"); return; }
    const name = activeFile;
    showDialog("حذف الملف", '<p>هل تريد حذف الملف <b dir="ltr">' + escapeHtml(name) + '</b>؟ لا يمكن التراجع عن هذا الإجراء بعد حفظ المشروع.</p>', [
      {label:"إلغاء", action:closeDialog},
      {label:"حذف الملف", primary:true, action:() => {
        project.files = project.files.filter(f => f.name !== name);
        openFiles = openFiles.filter(n => n !== name);
        closeDialog(); openFile(project.files[0].name); refreshPreview(); saveProject(); toast("تم حذف الملف.");
      }}
    ]);
  }
  function projectMenu() {
    showDialog("إعدادات المشروع", '<p>يمكنك تغيير اسم المشروع أو حذف ملف العمل الحالي.</p><label class="field-label" for="renameProject">اسم المشروع</label><input class="dialog-input" id="renameProject" maxlength="60" value="' + escapeHtml(project.name) + '">', [
      {label:"إغلاق", action:closeDialog},
      {label:"حفظ الاسم", primary:true, action:() => {
        const name = $("renameProject").value.trim();
        if (!name) { toast("اسم المشروع لا يمكن أن يكون فارغاً.", "error"); return; }
        project.name = name.slice(0,60); closeDialog(); renderFiles(); saveProject(); toast("تم تحديث اسم المشروع.");
      }}
    ]);
  }
  function buildPreview() {
    const htmlFile = getFile("index.html") || project.files.find(f => extension(f.name) === "html");
    if (!htmlFile) return '<!doctype html><html lang="ar" dir="rtl"><body style="font-family:Arial;padding:30px">أضف ملف HTML باسم index.html لعرض مشروعك.</body></html>';
    let html = htmlFile.content;
    const htmlDir = htmlFile.name.includes("/") ? htmlFile.name.slice(0, htmlFile.name.lastIndexOf("/") + 1) : "";
    const cssFile = getFile(htmlDir + "style.css") || getFile("style.css") || project.files.find(f => /(^|\/)style\.css$/i.test(f.name));
    const jsFile = getFile(htmlDir + "script.js") || getFile("script.js") || project.files.find(f => /(^|\/)script\.js$/i.test(f.name));
    const css = cssFile?.content || "";
    const js = jsFile?.content || "";
    html = html.replace(/<link\b[^>]*href=["'][^"']*style\.css[^"']*["'][^>]*>/gi, "");
    html = html.replace(/<script\b[^>]*src=["'][^"']*script\.js[^"']*["']\s*>\s*<\/script>/gi, "");
    const safeCss = css.replace(/<\/style/gi, "<\\/style");
    const safeJs = js.replace(/<\/script/gi, "<\\/script");
    const styleTag = css ? "<style>\n" + safeCss + "\n</style>" : "";
    const scriptTag = js ? "<script>\n" + safeJs + "\n</script>" : "";
    if (/<\/head>/i.test(html)) html = html.replace(/<\/head>/i, styleTag + "\n</head>");
    else html = styleTag + html;
    if (/<\/body>/i.test(html)) html = html.replace(/<\/body>/i, scriptTag + "\n</body>");
    else html += scriptTag;
    return html;
  }
  function refreshPreview() {
    const frame = $("previewFrame");
    frame.srcdoc = buildPreview();
  }
  function schedulePreview() {
    clearTimeout(previewTimer);
    previewTimer = setTimeout(refreshPreview, 350);
  }
  function formatCurrent() {
    const area = $("codeEditor");
    const value = area.value;
    if (!value.trim()) return;
    const ext = extension(activeFile);
    if (ext === "json") {
      try { area.value = JSON.stringify(JSON.parse(value), null, 2); syncEditor(); toast("تم ترتيب JSON."); }
      catch (error) { toast("صيغة JSON غير صحيحة، لم يتم تغيير النص.", "error"); }
    } else {
      const lines = value.split("\n").map(line => line.replace(/[ \t]+$/g, ""));
      area.value = lines.join("\n").trimEnd() + "\n";
      syncEditor(); toast("تم تنظيف المسافات الزائدة.");
    }
  }
  function downloadBlob(blob, filename) {
    if (window.RafikiNative && typeof window.RafikiNative.saveFile === "function") {
      const reader = new FileReader();
      reader.onload = () => {
        const dataUrl = String(reader.result || "");
        const base64 = dataUrl.includes(",") ? dataUrl.split(",")[1] : "";
        window.RafikiNative.saveFile(filename, base64, blob.type || "application/octet-stream");
      };
      reader.onerror = () => toast("تعذّر تجهيز الملف للحفظ.", "error");
      reader.readAsDataURL(blob);
      return;
    }
    const url = URL.createObjectURL(blob);
    const link = document.createElement("a");
    link.href = url; link.download = filename; document.body.appendChild(link); link.click(); link.remove();
    setTimeout(() => URL.revokeObjectURL(url), 1500);
  }
  function downloadCurrent() {
    const file = getFile(activeFile);
    if (!file) return;
    downloadBlob(new Blob([file.content], {type:"text/plain;charset=utf-8"}), file.name);
  }

  const crcTable = (() => {
    const table = new Uint32Array(256);
    for (let n=0;n<256;n++) { let c=n; for(let k=0;k<8;k++) c=(c&1)?(0xedb88320^(c>>>1)):(c>>>1); table[n]=c>>>0; }
    return table;
  })();
  function crc32(bytes) {
    let crc = 0xffffffff;
    for (let i=0;i<bytes.length;i++) crc = crcTable[(crc ^ bytes[i]) & 255] ^ (crc >>> 8);
    return (crc ^ 0xffffffff) >>> 0;
  }
  function joinBytes(parts) {
    const size = parts.reduce((sum, p) => sum + p.length, 0);
    const out = new Uint8Array(size); let offset = 0;
    parts.forEach(p => { out.set(p, offset); offset += p.length; });
    return out;
  }
  function zipProject() {
    try {
      const encoder = new TextEncoder();
      const localParts = [], centralParts = [];
      let offset = 0;
      const files = project.files.slice();
      files.forEach(file => {
        const name = encoder.encode(file.name);
        const data = encoder.encode(file.content);
        const crc = crc32(data);
        const local = new Uint8Array(30 + name.length);
        const lv = new DataView(local.buffer);
        lv.setUint32(0,0x04034b50,true); lv.setUint16(4,20,true); lv.setUint16(6,0,true); lv.setUint16(8,0,true);
        lv.setUint16(10,0,true); lv.setUint16(12,0,true); lv.setUint32(14,crc,true); lv.setUint32(18,data.length,true); lv.setUint32(22,data.length,true);
        lv.setUint16(26,name.length,true); lv.setUint16(28,0,true); local.set(name,30);
        localParts.push(local,data);
        const central = new Uint8Array(46 + name.length);
        const cv = new DataView(central.buffer);
        cv.setUint32(0,0x02014b50,true); cv.setUint16(4,20,true); cv.setUint16(6,20,true); cv.setUint16(8,0,true); cv.setUint16(10,0,true);
        cv.setUint16(12,0,true); cv.setUint16(14,0,true); cv.setUint32(16,crc,true); cv.setUint32(20,data.length,true); cv.setUint32(24,data.length,true);
        cv.setUint16(28,name.length,true); cv.setUint16(30,0,true); cv.setUint16(32,0,true); cv.setUint16(34,0,true); cv.setUint16(36,0,true);
        cv.setUint32(38,0,true); cv.setUint32(42,offset,true); central.set(name,46);
        centralParts.push(central); offset += local.length + data.length;
      });
      const centralData = joinBytes(centralParts);
      const end = new Uint8Array(22); const ev = new DataView(end.buffer);
      ev.setUint32(0,0x06054b50,true); ev.setUint16(4,0,true); ev.setUint16(6,0,true); ev.setUint16(8,files.length,true); ev.setUint16(10,files.length,true);
      ev.setUint32(12,centralData.length,true); ev.setUint32(16,offset,true); ev.setUint16(20,0,true);
      const blob = new Blob([joinBytes(localParts), centralData, end], {type:"application/zip"});
      downloadBlob(blob, (project.name.replace(/[^\w\u0600-\u06ff-]+/g,"-") || "rafiki-project") + ".zip");
      toast("تم تجهيز ملف ZIP. يمكنك مشاركته أو الاحتفاظ به.");
    } catch (error) { toast("تعذّر إنشاء ملف ZIP.", "error"); console.error(error); }
  }
  function safeProjectPath(name) {
    if (typeof name !== "string" || !name.length || name.length > 180 || name.startsWith("/") || name.includes("\\") || /^[A-Za-z]:/.test(name)) return false;
    const parts = name.replace(/\\/g,"/").split("/");
    return parts.every(part => part && part !== "." && part !== ".." && !part.startsWith(".") && /^[\w\u0600-\u06ff .-]{1,80}$/.test(part));
  }
  async function inflateRaw(bytes) {
    if (typeof DecompressionStream === "undefined") throw new Error("هذا المتصفح لا يدعم فك ضغط ZIP المضغوط. جرّب ملف ZIP غير مضغوط أو استخدم ملف المشروع JSON.");
    const stream = new Blob([bytes]).stream().pipeThrough(new DecompressionStream("deflate-raw"));
    return new Uint8Array(await new Response(stream).arrayBuffer());
  }
  async function importZip(buffer) {
    const bytes = new Uint8Array(buffer);
    const view = new DataView(buffer);
    let eocd = -1;
    for (let i = Math.max(0, bytes.length - 65557); i <= bytes.length - 22; i++) {
      if (view.getUint32(i,true) === 0x06054b50) eocd = i;
    }
    if (eocd < 0) throw new Error("لم أجد بنية ZIP صحيحة في الملف.");
    const count = view.getUint16(eocd + 10,true);
    let pointer = view.getUint32(eocd + 16,true);
    if (!count || count > MAX_FILES) throw new Error("عدد الملفات غير صالح أو أكبر من الحد المسموح.");
    const decoder = new TextDecoder("utf-8", {fatal:false});
    const imported = []; let total = 0;
    for (let i=0;i<count;i++) {
      if (view.getUint32(pointer,true) !== 0x02014b50) throw new Error("ملف ZIP تالف أو غير مدعوم.");
      const method = view.getUint16(pointer + 10,true);
      const compressedSize = view.getUint32(pointer + 20,true);
      const nameLength = view.getUint16(pointer + 28,true);
      const extraLength = view.getUint16(pointer + 30,true);
      const commentLength = view.getUint16(pointer + 32,true);
      const localOffset = view.getUint32(pointer + 42,true);
      const name = decoder.decode(bytes.slice(pointer + 46, pointer + 46 + nameLength)).replace(/\\/g,"/");
      pointer += 46 + nameLength + extraLength + commentLength;
      if (name.endsWith("/") || !safeProjectPath(name)) continue;
      const ext = extension(name);
      if (!["html","htm","css","js","mjs","json","txt","md","svg","xml","webmanifest"].includes(ext)) continue;
      if (view.getUint32(localOffset,true) !== 0x04034b50) throw new Error("تعذّر قراءة أحد ملفات ZIP.");
      const localName = view.getUint16(localOffset + 26,true);
      const localExtra = view.getUint16(localOffset + 28,true);
      const dataStart = localOffset + 30 + localName + localExtra;
      const compressed = bytes.slice(dataStart, dataStart + compressedSize);
      let data;
      if (method === 0) data = compressed;
      else if (method === 8) data = await inflateRaw(compressed);
      else continue;
      total += data.length;
      if (total > MAX_PROJECT_BYTES) throw new Error("حجم المشروع أكبر من 2 ميجابايت.");
      imported.push({name, content:decoder.decode(data)});
    }
    if (!imported.length) throw new Error("لم أجد ملفات نصية مدعومة داخل ZIP.");
    return imported;
  }
  async function openProjectFile(file) {
    try {
      if (file.size > MAX_PROJECT_BYTES * 3) throw new Error("الملف كبير جداً. الحد المسموح 6 ميجابايت.");
      if (file.name.toLowerCase().endsWith(".json")) {
        const parsed = JSON.parse(await file.text());
        if (!parsed || !Array.isArray(parsed.files)) throw new Error("ملف المشروع JSON غير صحيح.");
        const files = parsed.files.filter(f => f && typeof f.name === "string" && typeof f.content === "string" && validProjectPath(f.name)).slice(0,MAX_FILES);
        const totalBytes = files.reduce((sum, f) => sum + new TextEncoder().encode(f.content).length, 0);
        if (!files.length) throw new Error("لا توجد ملفات صالحة في المشروع.");
        if (totalBytes > MAX_PROJECT_BYTES) throw new Error("حجم المشروع أكبر من 2 ميجابايت.");
        project = {id:"p-" + Date.now(), name: typeof parsed.name === "string" ? parsed.name.slice(0,60) : "مشروع مستورد", files};
      } else {
        const files = await importZip(await file.arrayBuffer());
        project = {id:"p-" + Date.now(), name:file.name.replace(/\.zip$/i,"").slice(0,60) || "مشروع مستورد", files};
      }
      activeFile = getFile("index.html") ? "index.html" : project.files[0].name;
      openFiles = [activeFile]; saveProject(); openFile(activeFile); refreshPreview();
      toast("تم استيراد المشروع بنجاح.");
    } catch (error) { toast(error.message || "تعذّر استيراد المشروع.", "error"); }
    $("projectInput").value = "";
  }
  function exportJson() {
    syncActiveToProject();
    downloadBlob(new Blob([JSON.stringify(project,null,2)],{type:"application/json;charset=utf-8"}), "rafiki-project.json");
  }
  function syncActiveToProject() {
    const file = getFile(activeFile);
    if (file) file.content = $("codeEditor").value;
  }
  function help() {
    showDialog("دليل الاستخدام", '<p><b>مرحباً بك في رفيقي كود.</b> هذه مساحة بسيطة لصناعة صفحات ومشاريع الويب.</p><ul><li><b>الملفات:</b> افتح ملفاً من القائمة أو أنشئ ملفاً جديداً من زر +.</li><li><b>الكتابة:</b> اكتب HTML في index.html، والتنسيق في style.css، والتفاعل في script.js.</li><li><b>المعاينة:</b> تتحدث تلقائياً بعد التعديل، ويمكنك الضغط على تحديث.</li><li><b>الحفظ:</b> يحفظ التطبيق التعديلات على الجهاز تلقائياً. استخدم تصدير ZIP لعمل نسخة احتياطية.</li><li><b>فتح مشروع:</b> يمكنك استيراد ZIP أو ملف مشروع JSON.</li></ul><p>ملاحظة: الحفظ المحلي يكون في المتصفح والجهاز نفسه، ولا تتم مزامنة الملفات تلقائياً بين أشخاص مختلفين. شارك ملف ZIP لنقل المشروع.</p>', [{label:"فهمت",primary:true,action:closeDialog}]);
  }
  function about() {
    showDialog("حول رفيقي كود", '<p><b>رفيقي كود 1.0</b></p><p>محرر ويب عربي خفيف يعمل دون مكتبات خارجية، ومصمم ليكون سهل الاستخدام على الهاتف والكمبيوتر.</p><p>يمكنك استخدامه لإنشاء صفحات HTML وتجربة CSS وJavaScript محلياً. لا يحتوي على ذكاء اصطناعي مدمج ولا يرسل ملفاتك إلى خادم.</p>', [{label:"إغلاق",primary:true,action:closeDialog}]);
  }

  $("codeEditor").addEventListener("input", syncEditor);
  ["keyup","click","select"].forEach(event => $("codeEditor").addEventListener(event, updateCursor));
  $("codeEditor").addEventListener("scroll", () => { $("lineNumbers").scrollTop = $("codeEditor").scrollTop; });
  $("codeEditor").addEventListener("keydown", event => {
    if (event.key === "Tab") {
      event.preventDefault();
      const el = event.currentTarget, start = el.selectionStart, end = el.selectionEnd;
      el.setRangeText("  ", start, end, "end"); syncEditor();
    }
  });
  $("newFileBtn").addEventListener("click", createFile);
  $("deleteFileBtn").addEventListener("click", confirmDelete);
  $("addFileText").addEventListener("click", createFile);
  $("projectMenuBtn").addEventListener("click", projectMenu);
  $("formatBtn").addEventListener("click", formatCurrent);
  $("downloadFileBtn").addEventListener("click", downloadCurrent);
  $("exportBtn").addEventListener("click", () => { syncActiveToProject(); zipProject(); });
  $("openProjectBtn").addEventListener("click", () => $("projectInput").click());
  $("projectInput").addEventListener("change", event => { const file = event.target.files?.[0]; if (file) openProjectFile(file); });
  $("refreshPreviewBtn").addEventListener("click", () => { syncActiveToProject(); refreshPreview(); toast("تم تحديث المعاينة."); });
  $("newTabBtn").addEventListener("click", () => {
    syncActiveToProject();
    const html = buildPreview();
    if (window.RafikiNative && typeof window.RafikiNative.openPreview === "function") {
      window.RafikiNative.openPreview(html);
      return;
    }
    const blob = new Blob([html], {type:"text/html"});
    const url = URL.createObjectURL(blob);
    const link = document.createElement("a");
    link.href = url; link.target = "_blank"; link.rel = "noopener noreferrer";
    document.body.appendChild(link); link.click(); link.remove();
    setTimeout(() => URL.revokeObjectURL(url), 60000);
  });
  $("sidebarToggle").addEventListener("click", () => $("sidebar").classList.toggle("open"));
  $("helpBtn").addEventListener("click", help);
  $("aboutBtn").addEventListener("click", about);
  $("dialogClose").addEventListener("click", closeDialog);
  $("appDialog").addEventListener("click", event => { if (event.target === $("appDialog")) closeDialog(); });
  window.addEventListener("beforeunload", () => { syncActiveToProject(); saveProject(false); });

  loadProject();
  renderFiles();
  openFile(activeFile);
  refreshPreview();
  setSaveState("saved");
})();