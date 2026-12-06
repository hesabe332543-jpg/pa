(() => {
  "use strict";
  const KEY = "rafiki-code-project-v1";
  const LIBRARY = "rafiki-code-project-library-v1";
  const $ = id => document.getElementById(id);
  const read = () => { try { return JSON.parse(localStorage.getItem(KEY) || "null"); } catch (_) { return null; } };
  const readLibrary = () => { try { const x=JSON.parse(localStorage.getItem(LIBRARY)||"[]"); return Array.isArray(x)?x:[]; } catch (_) { return []; } };
  let projects = readLibrary();
  let current = read();
  function saveLibrary(item) {
    if (!item || !Array.isArray(item.files)) return;
    item.id = item.id || ("p-" + Date.now());
    item.updatedAt = Date.now();
    const i = projects.findIndex(p => p.id === item.id);
    if (i >= 0) projects[i] = JSON.parse(JSON.stringify(item));
    else projects.unshift(JSON.parse(JSON.stringify(item)));
    projects = projects.slice(0,30);
    try { localStorage.setItem(LIBRARY,JSON.stringify(projects)); } catch (_) {}
    current = item;
    refresh();
  }
  const originalSet = Storage.prototype.setItem;
  Storage.prototype.setItem = function(key,value) {
    originalSet.call(this,key,value);
    if (key === KEY) { try { saveLibrary(JSON.parse(value)); } catch (_) {} }
  };
  function screen(name) {
    document.querySelectorAll(".page-screen,.workspace").forEach(el=>el.classList.remove("active"));
    const target = name==="editor" ? $("editorScreen") : $(name+"Screen");
    if (target) target.classList.add("active");
    document.querySelectorAll(".nav-button").forEach(b=>b.classList.toggle("active",b.dataset.screen===name));
    $("sidebar")?.classList.remove("open");
    if (name==="projects") renderProjects();
    if (name==="home") refresh();
    window.scrollTo(0,0);
  }
  function refresh() {
    current = read() || current;
    projects = readLibrary();
    if (current) {
      $("homeProjectName").textContent = current.name || "مشروع بلا اسم";
      $("homeProjectMeta").textContent = (current.files||[]).length + " ملفات · محفوظ على هذا الجهاز";
      $("homeFileCount").textContent = (current.files||[]).length;
    }
    $("homeProjectCount").textContent = Math.max(projects.length,current?1:0);
  }
  function renderProjects() {
    const host=$("projectsList"); if(!host)return;
    host.innerHTML="";
    current=read()||current; projects=readLibrary();
    const all=[...(current?[current]:[]),...projects.filter(p=>!current||p.id!==current.id)];
    const seen=new Set();
    all.forEach((p,index)=>{
      const id=p.id||("legacy-"+index); if(seen.has(id))return; seen.add(id);
      const card=document.createElement("article"); card.className="project-list-card";
      const icon=document.createElement("span");icon.className="home-project-icon";icon.textContent="⌘";
      const meta=document.createElement("div");meta.className="project-meta";
      const title=document.createElement("strong");title.textContent=p.name||"مشروع";
      const sub=document.createElement("small");sub.textContent=(p.files||[]).length+" ملفات · مشروع محفوظ محلياً";
      meta.append(title,sub);
      const actions=document.createElement("div");actions.className="project-card-actions";
      const open=document.createElement("button");open.className="button button-primary";open.textContent="فتح المشروع";
      open.addEventListener("click",()=>{
        if(!current||p.id!==current.id){originalSet.call(localStorage,KEY,JSON.stringify(p));}
        location.reload();
      });
      const inspect=document.createElement("button");inspect.className="button button-quiet";inspect.textContent="عرض الملفات";
      inspect.addEventListener("click",()=>{
        const files=(p.files||[]).map(f=>"<li><span dir='ltr'></span></li>");
        const dlg=$("appDialog"),titleEl=$("dialogTitle"),body=$("dialogContent"),acts=$("dialogActions");
        titleEl.textContent="ملفات "+(p.name||"المشروع");body.innerHTML="<p>محتويات المشروع المحفوظ:</p><ul class='import-file-list'>"+(p.files||[]).map(f=>"<li><span dir='ltr'></span></li>").join("")+"</ul>";
        body.querySelectorAll("li span").forEach((el,i)=>el.textContent=(p.files||[])[i].name);
        acts.innerHTML="";const b=document.createElement("button");b.className="button button-primary";b.textContent="إغلاق";b.onclick=()=>dlg.close();acts.appendChild(b);dlg.showModal();
      });
      const rename=document.createElement("button");rename.className="button button-quiet";rename.textContent="إعادة تسمية";
      rename.addEventListener("click",()=>{
        const dlg=$("appDialog"),titleEl=$("dialogTitle"),body=$("dialogContent"),acts=$("dialogActions");
        titleEl.textContent="إعادة تسمية المشروع";
        body.innerHTML="<label class='field-label' for='renameProjectInput'>الاسم الجديد</label><input class='dialog-input' id='renameProjectInput' maxlength='60'>";
        $("renameProjectInput").value=p.name||"مشروع";acts.innerHTML="";
        const cancel=document.createElement("button");cancel.className="button button-quiet";cancel.textContent="إلغاء";cancel.onclick=()=>dlg.close();
        const save=document.createElement("button");save.className="button button-primary";save.textContent="حفظ";
        save.onclick=()=>{const name=$("renameProjectInput").value.trim();if(!name){$("renameProjectInput").focus();return;}p.name=name.slice(0,60);if(current&&current.id===p.id){current.name=p.name;originalSet.call(localStorage,KEY,JSON.stringify(current));}const pos=projects.findIndex(x=>x.id===p.id);if(pos>=0)projects[pos].name=p.name;originalSet.call(localStorage,LIBRARY,JSON.stringify(projects));dlg.close();renderProjects();refresh();};
        acts.append(cancel,save);dlg.showModal();
      });
      const remove=document.createElement("button");remove.className="button button-danger";remove.textContent="حذف";
      remove.addEventListener("click",()=>{
        const dlg=$("appDialog"),titleEl=$("dialogTitle"),body=$("dialogContent"),acts=$("dialogActions");
        titleEl.textContent="حذف المشروع؟";body.textContent="سيُحذف المشروع من قائمة المشاريع المحفوظة على هذا الجهاز. لا يمكن التراجع عن الحذف.";acts.innerHTML="";
        const cancel=document.createElement("button");cancel.className="button button-quiet";cancel.textContent="إلغاء";cancel.onclick=()=>dlg.close();
        const yes=document.createElement("button");yes.className="button button-danger";yes.textContent="حذف المشروع";
        yes.onclick=()=>{projects=projects.filter(x=>x.id!==p.id);originalSet.call(localStorage,LIBRARY,JSON.stringify(projects));if(current&&current.id===p.id){const next=projects[0]||null;if(next){current=next;originalSet.call(localStorage,KEY,JSON.stringify(next));}else{current={id:"p-"+Date.now(),name:"مشروع جديد",files:[{name:"index.html",content:"<!doctype html>\n<html lang='ar' dir='rtl'>\n<head><meta charset='utf-8'><meta name='viewport' content='width=device-width,initial-scale=1'><title>مشروعي</title></head>\n<body><h1>مرحباً بك</h1></body>\n</html>"},{name:"style.css",content:"body{font-family:Arial;background:#101820;color:#66f0ff;text-align:center;padding:40px}"},{name:"script.js",content:"console.log('Rafiki Code');"}]};originalSet.call(localStorage,KEY,JSON.stringify(current));}}dlg.close();renderProjects();refresh();};
        acts.append(cancel,yes);dlg.showModal();
      });
      actions.append(open,inspect,rename,remove);card.append(icon,meta,actions);host.appendChild(card);
    });
    if(!all.length)host.textContent="لا توجد مشاريع محفوظة بعد.";
  }
  function newProject() {
    const dlg=$("appDialog"),title=$("dialogTitle"),body=$("dialogContent"),actions=$("dialogActions");
    title.textContent="مشروع جديد";
    body.innerHTML="<label class='field-label' for='projectNameInput'>اسم المشروع</label><input class='dialog-input' id='projectNameInput' maxlength='60' value='مشروع جديد'>";
    actions.innerHTML="";
    const cancel=document.createElement("button");cancel.className="button button-quiet";cancel.textContent="إلغاء";cancel.onclick=()=>dlg.close();
    const create=document.createElement("button");create.className="button button-primary";create.textContent="إنشاء";
    create.onclick=()=>{
      const name=$("projectNameInput").value.trim();if(!name){$("projectNameInput").focus();return;}
      if(current)saveLibrary(current);
      const files=[
        {name:"index.html",content:"<!doctype html>\n<html lang='ar' dir='rtl'>\n<head><meta charset='utf-8'><meta name='viewport' content='width=device-width,initial-scale=1'><title>مشروعي</title></head>\n<body><h1>مرحباً بك</h1></body>\n</html>"},
        {name:"style.css",content:"body{font-family:Arial;background:#101820;color:#66f0ff;text-align:center;padding:40px}"},
        {name:"script.js",content:"console.log('Rafiki Code');"}
      ];
      const fresh={id:"p-"+Date.now(),name,files};
      originalSet.call(localStorage,KEY,JSON.stringify(fresh));dlg.close();location.reload();
    };
    actions.append(cancel,create);dlg.showModal();
  }

  function manageFiles() {
    const KEY="rafiki-code-project-v1",dlg=$("appDialog"),title=$("dialogTitle"),body=$("dialogContent"),actions=$("dialogActions");
    let data;try{data=JSON.parse(localStorage.getItem(KEY)||"null");}catch(_){data=null;}
    if(!data||!Array.isArray(data.files)){alert("لا يوجد مشروع مفتوح.");return;}
    const active=$("currentFileName").textContent;title.textContent="إدارة الملفات والمجلدات";body.innerHTML="";
    const intro=document.createElement("p");intro.textContent="أنشئ مجلداً، أو غيّر مسار الملف الحالي لنقله أو إعادة تسميته.";
    const fl=document.createElement("label");fl.className="field-label";fl.textContent="اسم مجلد جديد";fl.htmlFor="newFolderName";
    const fi=document.createElement("input");fi.className="dialog-input";fi.id="newFolderName";fi.placeholder="مثلاً: images";fi.dir="ltr";
    const pl=document.createElement("label");pl.className="field-label";pl.textContent="مسار الملف الحالي (للنقل أو إعادة التسمية)";pl.htmlFor="newFilePath";
    const pi=document.createElement("input");pi.className="dialog-input";pi.id="newFilePath";pi.value=active;pi.dir="ltr";body.append(intro,fl,fi,pl,pi);actions.innerHTML="";
    const close=document.createElement("button");close.className="button button-quiet";close.textContent="إغلاق";close.onclick=()=>dlg.close();
    const create=document.createElement("button");create.className="button button-primary";create.textContent="إنشاء مجلد";
    create.onclick=()=>{const folder=fi.value.trim().replace(/^\/+|\/+$/g,"");if(!/^[\w\u0600-\u06ff .-]{1,60}$/.test(folder)){alert("اكتب اسم مجلد بسيطاً.");return;}const name=folder+"/index.html";if(data.files.some(f=>f.name===name)){alert("هذا المجلد موجود بالفعل.");return;}if(data.files.length>=100){alert("وصل المشروع إلى الحد الأقصى للملفات.");return;}data.files.push({name,content:"<!doctype html>\n<html lang='ar' dir='rtl'>\n<head><meta charset='utf-8'><meta name='viewport' content='width=device-width,initial-scale=1'><title>صفحة جديدة</title></head>\n<body><h1>مرحباً بك</h1></body>\n</html>"});localStorage.setItem(KEY,JSON.stringify(data));dlg.close();location.reload();};
    const move=document.createElement("button");move.className="button button-primary";move.textContent="حفظ مسار الملف";
    move.onclick=()=>{const path=pi.value.trim().replace(/^\/+|\/+$/g,""),valid=path.length<=180&&path.split("/").every(part=>part&&part!=="."&&part!==".."&&!part.startsWith(".")&&/^[\w\u0600-\u06ff .-]{1,80}$/.test(part));if(!valid){alert("المسار غير صالح. افصل المجلدات بعلامة /.");return;}if(data.files.some(f=>f.name===path&&f.name!==active)){alert("يوجد ملف بهذا المسار بالفعل.");return;}const file=data.files.find(f=>f.name===active);if(!file){alert("لم يتم العثور على الملف الحالي.");return;}file.name=path;localStorage.setItem(KEY,JSON.stringify(data));dlg.close();location.reload();};
    actions.append(close,create,move);dlg.showModal();
  }

  document.querySelectorAll("[data-screen]").forEach(b=>b.addEventListener("click",()=>screen(b.dataset.screen)));
  $("openEditorHome").addEventListener("click",()=>screen("editor"));
  $("homeOpenCurrent").addEventListener("click",()=>screen("editor"));
  $("homeImport").addEventListener("click",()=>$("projectInput").click());
  $("projectsImportBtn").addEventListener("click",()=>$("projectInput").click());
  $("projectSearch").addEventListener("input",e=>{
    const q=e.target.value.trim().toLocaleLowerCase();
    $("projectsList").querySelectorAll(".project-list-card").forEach(card=>{
      card.hidden=!card.querySelector(".project-meta strong").textContent.toLocaleLowerCase().includes(q);
    });
  });

  $("fileManagerBtn").addEventListener("click",()=>{ $("codeEditor").dispatchEvent(new Event("input",{bubbles:true})); setTimeout(manageFiles,600); });
  $("homeNewProject").addEventListener("click",newProject);
  $("projectsNewBtn").addEventListener("click",newProject);
  $("homePreview").addEventListener("click",()=>{screen("editor");$("refreshPreviewBtn").click();});
  $("homeExport").addEventListener("click",()=>$("exportBtn").click());
  $("homeHelp").addEventListener("click",()=>$("helpBtn").click());
  $("fontSizeSetting").addEventListener("change",e=>{ $("codeEditor").style.fontSize=e.target.value+"px";localStorage.setItem("rafiki-font-size",e.target.value);});
  $("livePreviewSetting").addEventListener("change",e=>localStorage.setItem("rafiki-live-preview",e.target.checked?"1":"0"));
  $("settingsExportJson").addEventListener("click",()=>$("exportBtn").click());
  $("settingsAbout").addEventListener("click",()=>$("aboutBtn").click());
  const fs=localStorage.getItem("rafiki-font-size");if(fs){$("fontSizeSetting").value=fs;$("codeEditor").style.fontSize=fs+"px";}
  $("livePreviewSetting").checked=localStorage.getItem("rafiki-live-preview")!=="0";
  window.addEventListener("focus",refresh);
  refresh();
  screen("home");
})();