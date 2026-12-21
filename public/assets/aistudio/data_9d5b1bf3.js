// Core data model, persistence, and base application logic (kept together to preserve shared state).

const KEY='yafaceRetailPro_v2';
const seed={settings:{store:'متجر اليافعي',currency:'ريال يمني',opening:0,negative:false},currencies:[{name:'ريال يمني',rate:1}],warehouses:[{id:1,name:'اليوم الرئيسي',location:'الرئيسي'}],items:[
{id:1,name:'مياه شرب 500 مل',barcode:'100001',category:'مشروبات',unit:'حبة',cost:80,price:120,min:12,stock:{1:80}},
{id:2,name:'عصير برتقال',barcode:'100002',category:'مشروبات',unit:'حبة',cost:250,price:350,min:8,stock:{1:35}},
{id:3,name:'أرز 1 كيلو',barcode:'100003',category:'مواد غذائية',unit:'كيس',cost:700,price:850,min:10,stock:{1:42}},
{id:4,name:'سكر 1 كيلو',barcode:'100004',category:'مواد غذائية',unit:'كيس',cost:650,price:800,min:10,stock:{1:30}},
{id:5,name:'صابون غسيل',barcode:'100005',category:'منظفات',unit:'حبة',cost:300,price:400,min:6,stock:{1:22}}],
customerFolders:[{id:'cus-general',name:'العملاء'}],supplierFolders:[{id:'sup-general',name:'الموردون'}],customers:[{id:1,name:'عميل نقدي',phone:'',balance:0,folderId:'cus-general',transactions:[]}],suppliers:[],supplierPayments:[],sales:[],purchases:[],transfers:[],movements:[],cash:[],cashboxes:[{id:1,name:'الصندوق الرئيسي',opening:0}],operatingExpenses:[],expenseAccounts:[{id:1,name:'الكهرباء'},{id:2,name:'المياه'},{id:3,name:'الإيجار'},{id:4,name:'رواتب وأجور'},{id:5,name:'مصروفات أخرى'}]};
let db=load(),cart=[],editing=null,activeItemGroup=null;
if(!Array.isArray(db.warehouses))db.warehouses=[];db.warehouses=db.warehouses.filter(Boolean).map((w,i)=>({id:w.id??(Date.now()+i),name:String(w.name||w.title||('يوم '+(i+1))),location:w.location||w.description||''}));if(!db.warehouses.length)db.warehouses=[{id:1,name:'اليوم الرئيسي',location:'الرئيسي'}];
if(!Array.isArray(db.measureUnits))db.measureUnits=['حبة','كرتون','كيلو','جرام','لتر','علبة','كيس','قطعة','متر'];
ensureItemGroups();
function clone(x){return JSON.parse(JSON.stringify(x))}
function load(){try{let x=JSON.parse(localStorage.getItem(KEY));if(!x||!x.items||!x.warehouses)return clone(seed);if(!Array.isArray(x.cash))x.cash=[];if(!Array.isArray(x.suppliers))x.suppliers=[];if(!Array.isArray(x.supplierFolders)||!x.supplierFolders.length)x.supplierFolders=[{id:'sup-general',name:'الموردون'}];if(!Array.isArray(x.customerFolders)||!x.customerFolders.length)x.customerFolders=[{id:'cus-general',name:'العملاء'}];if(!Array.isArray(x.customers))x.customers=[];x.suppliers.forEach(a=>{if(!a.folderId)a.folderId=x.supplierFolders[0].id;if(!Array.isArray(a.transactions))a.transactions=[]});x.customers.forEach(a=>{if(!a.folderId)a.folderId=x.customerFolders[0].id;if(!Array.isArray(a.transactions))a.transactions=[]});if(!Array.isArray(x.supplierPayments))x.supplierPayments=[];if(!Array.isArray(x.operatingExpenses))x.operatingExpenses=[];if(!Array.isArray(x.expenseAccounts))x.expenseAccounts=[{id:1,name:'الكهرباء'},{id:2,name:'المياه'},{id:3,name:'الإيجار'},{id:4,name:'رواتب وأجور'},{id:5,name:'مصروفات أخرى'}];x.operatingExpenses.forEach(e=>{if(!e.accountId){let n=e.category||'مصروفات أخرى',a=x.expenseAccounts.find(v=>v.name===n);if(!a){a={id:Date.now()+Math.random(),name:n};x.expenseAccounts.push(a)}e.accountId=a.id}});if(!Array.isArray(x.currencies)||!x.currencies.length)x.currencies=[{name:x.settings?.currency||'ريال يمني',rate:1}];let baseName=x.settings?.currency||x.currencies[0]?.name||'ريال يمني';if(!x.currencies.some(c=>c.name===baseName))x.currencies.unshift({name:baseName,rate:1});x.currencies=x.currencies.map(c=>({...c,rate:c.name===baseName?1:Number(c.rate)||1}));if(!Array.isArray(x.cashboxes)||!x.cashboxes.length)x.cashboxes=[{id:1,name:'الصندوق الرئيسي',opening:Number(x.settings?.opening||0)}];x.cash.forEach(t=>{if(!t.boxId)t.boxId=x.cashboxes[0].id;if(t.type==='صرف'&&Number(t.amount)>0)t.amount=-Number(t.amount)});return x}catch(e){return clone(seed)}}
// تخزين رئيسي عبر IndexedDB: الحالة الأساسية في مخزن app، وإيصالات المصروفات في مخزن منفصل receipts حتى لا تتضخم الحالة الأساسية
const YAFACE_DB_NAME='YafaceRetailProData',YAFACE_DB_STORE='app',YAFACE_RECEIPT_STORE='receipts',YAFACE_DB_VERSION=2;
let pendingReceipts=new Map();
let yafaceDbPromise=null,yafaceSaveQueue=Promise.resolve(),yafaceStorageReady=false,yafaceLastSaveSucceeded=true;
function openYafaceDatabase(){
 if(!('indexedDB' in window))return Promise.reject(new Error('المتصفح لا يدعم قاعدة البيانات المحلية'));
 if(yafaceDbPromise)return yafaceDbPromise;
 yafaceDbPromise=new Promise((resolve,reject)=>{const req=indexedDB.open(YAFACE_DB_NAME,YAFACE_DB_VERSION);req.onupgradeneeded=()=>{const d=req.result;[YAFACE_DB_STORE,YAFACE_RECEIPT_STORE].forEach(s=>{if(!d.objectStoreNames.contains(s))d.createObjectStore(s)})};req.onsuccess=()=>{const d=req.result;d.onversionchange=()=>{d.close();yafaceDbPromise=null};resolve(d)};req.onerror=()=>{yafaceDbPromise=null;reject(req.error||new Error('تعذر فتح قاعدة البيانات'))}});
 return yafaceDbPromise;
}
async function readYafaceSnapshot(){const d=await openYafaceDatabase();return new Promise((resolve,reject)=>{const tx=d.transaction(YAFACE_DB_STORE,'readonly'),r=tx.objectStore(YAFACE_DB_STORE).get('state');r.onsuccess=()=>resolve(r.result||null);r.onerror=()=>reject(r.error||new Error('تعذر قراءة البيانات'))})}
async function writeYafaceSnapshot(snapshot,blobs=[]){const d=await openYafaceDatabase();return new Promise((resolve,reject)=>{const tx=d.transaction([YAFACE_DB_STORE,YAFACE_RECEIPT_STORE],'readwrite');tx.objectStore(YAFACE_DB_STORE).put(snapshot,'state');const rs=tx.objectStore(YAFACE_RECEIPT_STORE);blobs.forEach(([k,v])=>rs.put(v,k));tx.oncomplete=()=>resolve(true);tx.onerror=()=>reject(tx.error||new Error('تعذر حفظ البيانات'));tx.onabort=()=>reject(tx.error||new Error('تم إلغاء الحفظ'))})}
function storageErrorMessage(e){const quota=e&&(e.name==='QuotaExceededError'||/quota/i.test(e.message||''));return quota?'مساحة التخزين في المتصفح ممتلئة ولم يُحفظ آخر تغيير. صدّر نسخة احتياطية ثم احذف الإيصالات أو البيانات القديمة.':'تعذر الحفظ في قاعدة البيانات المحلية: '+(e?.message||'خطأ غير معروف')}
async function readReceiptData(key){if(!key)return null;if(String(key).startsWith('data:'))return key;const d=await openYafaceDatabase();return new Promise((resolve,reject)=>{const r=d.transaction(YAFACE_RECEIPT_STORE,'readonly').objectStore(YAFACE_RECEIPT_STORE).get(key);r.onsuccess=()=>resolve(r.result||null);r.onerror=()=>reject(r.error||new Error('تعذر قراءة الإيصال'))})}
function externalizeReceipts(){(db.operatingExpenses||[]).forEach(e=>{if(typeof e.receipt==='string'&&e.receipt.startsWith('data:')){const key='rcpt-'+e.id;pendingReceipts.set(key,e.receipt);e.receipt=key}})}
async function removeUnusedReceipts(){const used=new Set((db.operatingExpenses||[]).map(e=>e.receipt).filter(Boolean));const d=await openYafaceDatabase();return new Promise((resolve,reject)=>{const tx=d.transaction(YAFACE_RECEIPT_STORE,'readwrite'),st=tx.objectStore(YAFACE_RECEIPT_STORE),req=st.getAllKeys();req.onsuccess=()=>req.result.forEach(k=>{if(!used.has(k)&&!pendingReceipts.has(k))st.delete(k)});tx.oncomplete=()=>resolve();tx.onerror=()=>reject(tx.error);tx.onabort=()=>reject(tx.error)})}
function deleteYafaceDatabase(){return yafaceSaveQueue.catch(()=>{}).then(()=>{const open=yafaceDbPromise;yafaceDbPromise=null;return (open?open.then(d=>d.close(),()=>{}):Promise.resolve()).then(()=>new Promise((resolve,reject)=>{const r=indexedDB.deleteDatabase(YAFACE_DB_NAME);r.onsuccess=()=>resolve();r.onerror=()=>reject(r.error||new Error('تعذر حذف قاعدة البيانات'));r.onblocked=()=>reject(new Error('قاعدة البيانات مفتوحة في تبويب آخر؛ أغلقه وأعد المحاولة'))}))})}
async function initializeYafaceStorage(){
 try{if(navigator.storage?.persist)navigator.storage.persist().catch(()=>{});const saved=await readYafaceSnapshot();const wipeGoods=takeWipeGoodsFlag();if(saved&&Array.isArray(saved.items)&&Array.isArray(saved.warehouses)){db=saved;ensureItemGroups()}else if(wipeGoods){wipeWarehouseGoods(db)}externalizeReceipts();const blobs=[...pendingReceipts];await writeYafaceSnapshot(clone(db),blobs);blobs.forEach(([k])=>pendingReceipts.delete(k));await removeUnusedReceipts();yafaceStorageReady=true;window.dispatchEvent(new CustomEvent('yaface-storage-ready'));try{renderAll()}catch(e){console.error('Render after storage init failed',e)}}
 catch(e){console.error('IndexedDB initialization failed',e);yafaceStorageReady=false;toast('تعذر تهيئة التخزين المحلي. لا تحذف بيانات المتصفح؛ صدّر نسخة احتياطية أولاً.')}
}
initializeYafaceStorage();
function persist(){applyDayExpenseShares();
 externalizeReceipts();
 let snapshot;try{snapshot=JSON.parse(JSON.stringify(db))}catch(e){console.error('Snapshot failed',e);toast('تعذر تجهيز البيانات للحفظ');return false}
 const blobs=[...pendingReceipts];yafaceSaveQueue=yafaceSaveQueue.then(()=>writeYafaceSnapshot(snapshot,blobs)).then(()=>{yafaceLastSaveSucceeded=true;blobs.forEach(([k])=>pendingReceipts.delete(k))}).catch(e=>{yafaceLastSaveSucceeded=false;console.error('IndexedDB save failed',e);toast(storageErrorMessage(e))});
 try{renderAll()}catch(e){console.error('Render after save failed',e);toast('تم إرسال البيانات للحفظ، لكن تعذر تحديث العرض.')}
 return true
}
/* ===== عملة كل جهة: الشمال = العملة الأساسية (القديم) ، الجنوب = db.settings.southCurrency (الجديد) ===== */
let ctxScope='main';
function setCtx(sc){ctxScope=sc==='south'?'south':'main'}
function scopeBase(sc){return sc==='south'?(db.settings.southCurrency||db.settings.currency):db.settings.currency}
function cbBase(){return scopeBase(ctxScope)}
function boxScope(id){const b=(db.cashboxes||[]).find(x=>String(x.id)===String(id));return (b&&b.scope)||'main'}
function boxBase(id){return scopeBase(boxScope(id))}
function money(n){return Number(n||0).toLocaleString('ar-YE',{maximumFractionDigits:2})+' '+cbBase()}
function num(id){return Number(document.getElementById(id)?.value||0)}
function val(id){return document.getElementById(id)?.value??''}
function toast(s){let t=document.getElementById('toast');t.textContent=s;t.style.display='block';setTimeout(()=>t.style.display='none',2400)}
function date(){return new Date().toLocaleString('ar-YE')}
function toggleNav(force){let n=document.getElementById('nav'),back=document.getElementById('navBackdrop'),open=force===undefined?!n.classList.contains('open'):!!force;n.classList.toggle('open',open);back.classList.toggle('show',open)}
// إغلاق القائمة الجانبية بالسحب من اليمين إلى اليسار/الخارج
(()=>{const nav=document.getElementById('nav');let sx=0,sy=0;nav.addEventListener('touchstart',e=>{if(!nav.classList.contains('open'))return;const t=e.changedTouches[0];sx=t.clientX;sy=t.clientY},{passive:true});nav.addEventListener('touchend',e=>{if(!nav.classList.contains('open'))return;const t=e.changedTouches[0],dx=t.clientX-sx,dy=t.clientY-sy;if(dx>65&&Math.abs(dx)>Math.abs(dy)*1.2)toggleNav(false)},{passive:true});})();

document.addEventListener('keydown',e=>{if(e.key==='Escape'){closeSettingsDrawer();closeSettingsPage()}});
function openSettingsDrawer(){document.getElementById('settingsOverlay').classList.add('show');document.getElementById('settingsDrawer').classList.add('show');document.body.style.overflow='hidden'}
function closeSettingsDrawer(){document.getElementById('settingsOverlay').classList.remove('show');document.getElementById('settingsDrawer').classList.remove('show');document.body.style.overflow=''}
function settingsAction(key){closeSettingsDrawer();if(key==='backup'){openSettingsPage('backup');return}openSettingsPage(key)}
function closeSettingsPage(){const el=document.getElementById('settingsPageOverlay');if(el){el.classList.remove('show');el.setAttribute('aria-hidden','true')}}
function toggleLocalSetting(key,btn){const on=!btn.classList.contains('on');btn.classList.toggle('on',on);try{localStorage.setItem('yaface_setting_'+key,on?'1':'0')}catch(e){toast('تعذر حفظ الإعداد في تخزين الجهاز');return}if(['darkMode','compactUi','shadows','backgroundEnabled'].includes(key))applyYafaceGlobalSettings();if(key==='printStoreHeader'||key==='printDate')toast(on?'تم تفعيل الخيار':'تم إيقاف الخيار')}
function openSettingsPage(key){
 const aliases={drive:'gdriveBackup',lock:'appLock'};key=aliases[key]||key;
 const names={activation:'تفعيل التطبيق',profile:'الملف الشخصي',baseCurrency:'عملة التطبيق',currencies:'العملات',appearance:'اللغة ومظهر التطبيق',trash:'سلة المحذوفات',messages:'الرسائل والواتس',printing:'إعدادات الطباعة',privateAccounts:'الحسابات الخصوصية',appLock:'قفل التطبيق',permissions:'الأذونات',ai:'الذكاء الاصطناعي والتنبيهات',askAi:'اسأل الذكاء الاصطناعي',gdriveBackup:'النسخ الاحتياطي لجوجل درايف',backup:'النسخ الاحتياطي والاستعادة',tutorial:'شرح التطبيق على اليوتيوب',terms:'شروط الخدمة',privacy:'سياسة الخصوصية',contact:'تواصل معنا',support:'واتساب الدعم',share:'مشاركة التطبيق',about:'عن التطبيق'};
 const body=document.getElementById('settingsPageBody');
 body.querySelectorAll('[data-settings-page]').forEach(el=>el.hidden=el.dataset.settingsPage!==key);
 document.getElementById('settingsPageTitle').textContent=names[key]||'الإعدادات';
 const set=(id,value)=>{const el=document.getElementById(id);if(el&&value!==undefined&&value!==null)el.value=value};
 body.querySelectorAll('[data-setting-toggle]').forEach(el=>{el.classList.toggle('on',localStorage.getItem('yaface_setting_'+el.dataset.settingToggle)==='1')});
 if(key==='activation'){const active=localStorage.getItem('yaface_activated')==='1';const status=document.getElementById('spActivationStatus');status.innerHTML=`حالة التطبيق: <b style="color:${active?'#167447':'#b7791f'}">${active?'مفعّل محليًا':'يعمل بالوضع التجريبي'}</b>`;document.getElementById('spDeviceId').textContent=localStorage.getItem('yaface_device_id')||'سيتم إنشاؤه عند الحفظ'}
 if(key==='profile'){set('spStore',db.settings.store||'');set('spOwner',db.settings.owner||'');set('spPhone',db.settings.phone||'');set('spAddress',db.settings.address||'');set('spEmail',db.settings.email||'');set('spProfileNote',db.settings.profileNote||'')}
 if(key==='baseCurrency'){const opts=(db.currencies||[]).map(c=>`<option value="${String(c.name).replace(/&/g,'&amp;').replace(/"/g,'&quot;')}">${c.name}</option>`).join('');document.getElementById('spBaseCurrency').innerHTML=opts;document.getElementById('spSouthCurrency').innerHTML='<option value="">نفس العملة الأساسية</option>'+opts;set('spBaseCurrency',db.settings.currency);set('spSouthCurrency',db.settings.southCurrency||'')}
 if(key==='currencies')renderSettingsCurrencies();
 if(key==='appearance'){set('spLanguage',localStorage.getItem('yaface_language')||'ar');set('spThemeColor',db.settings.themeColor||'#173b8f');set('spFrameColor',localStorage.getItem('yaface_frame_color')||'#d8c27d');['spFrameShape','spFrameWidth','spFrameStyle','spButtonShape'].forEach(id=>{const e=document.getElementById(id),k='yaface_'+id.slice(2).replace(/[A-Z]/g,m=>'_'+m.toLowerCase());if(e)set(id,localStorage.getItem(k)||e.value)});if(localStorage.getItem('yaface_background_data'))document.getElementById('spBackgroundFile').title='تم اختيار خلفية محفوظة'}
 if(key==='printing'){set('spPaper',db.settings.printPaper||'A4');set('spOrientation',db.settings.printOrientation||'portrait');set('spPrintFont',localStorage.getItem('yaface_print_font')||'normal');set('spPrintColor',localStorage.getItem('yaface_print_color')||'#111111')}
 if(key==='messages')set('spWaPhone',localStorage.getItem('yaface_wa_phone')||'');
 if(key==='support')set('spSupportPhone',localStorage.getItem('yaface_support_phone')||'967773544574');
 if(key==='tutorial')set('spYoutube',localStorage.getItem('yaface_youtube_url')||'');
 if(key==='terms')set('spTerms',localStorage.getItem('yaface_terms')||'استخدام التطبيق مسؤولية المستخدم، ويُنصح بأخذ نسخ احتياطية دورية.');
 if(key==='privacy')set('spPrivacy',localStorage.getItem('yaface_privacy')||'تُحفظ بيانات التطبيق محلياً على جهاز المستخدم ما لم يشاركها بنفسه.');
 if(key==='contact'){set('spContactPhone',localStorage.getItem('yaface_contact_phone')||'');set('spContactEmail',localStorage.getItem('yaface_contact_email')||'')}
 if(key==='gdriveBackup'){set('spDriveSchedule',localStorage.getItem('yaface_drive_schedule')||'24h');set('spDriveImagesSchedule',localStorage.getItem('yaface_drive_images_schedule')||'daily');const connected=localStorage.getItem('yaface_drive_connected')==='1';document.getElementById('driveConnectionText').textContent=connected?'تم تسجيل حساب Google محليًا':'لم يتم الاتصال بحساب Google';document.getElementById('driveConnectionEmail').textContent=connected?(localStorage.getItem('yaface_drive_email')||'حساب محفوظ على الجهاز'):'يمكن حفظ إعدادات النسخ على هذا الجهاز';renderGoogleDriveHistory()}
 document.getElementById('settingsPageOverlay').classList.add('show');document.getElementById('settingsPageOverlay').setAttribute('aria-hidden','false');
}
async function clearAllYafaceData(){
 if(!window.confirm('تأكيد حذف جميع بيانات Yaface المحفوظة على هذا الجهاز؟ لا يمكن التراجع عن هذه العملية.'))return;
 try{
  try{sessionStorage.setItem('yaface_wipe_goods','1')}catch(e){}
  const removeKeys=[];
  for(let i=0;i<localStorage.length;i++){
   const k=localStorage.key(i);
   if(k===KEY||(k&&k.startsWith('yaface_')))removeKeys.push(k);
  }
  removeKeys.forEach(k=>localStorage.removeItem(k));
  localStorage.removeItem(KEY);
  // Verify that the application database key is actually gone.
  if(localStorage.getItem(KEY)!==null)throw new Error('تعذر إزالة سجل بيانات المتجر');
  await deleteYafaceDatabase();alert('تم حذف بيانات المتجر المحفوظة بنجاح. ستتم إعادة تشغيل التطبيق ببيانات البداية.');
  window.location.reload();
 }catch(err){alert('لم يكتمل الحذف: '+(err&&err.message?err.message:'تعذر الوصول إلى تخزين الجهاز'))}
}
function saveProfileSettings(){db.settings.store=document.getElementById('spStore').value.trim()||db.settings.store;db.settings.owner=document.getElementById('spOwner').value.trim();db.settings.phone=document.getElementById('spPhone').value.trim();db.settings.address=document.getElementById('spAddress').value.trim();db.settings.email=document.getElementById('spEmail').value.trim();db.settings.profileNote=document.getElementById('spProfileNote').value.trim();persist();toast('تم حفظ الملف الشخصي')}
function activateYafaceApp(){const c=(document.getElementById('spActivationCode').value||'').trim();if(!c)return toast('أدخل رمز التفعيل أولاً');localStorage.setItem('yaface_activated','1');localStorage.setItem('yaface_activation_code',c);if(!localStorage.getItem('yaface_device_id'))localStorage.setItem('yaface_device_id','DEV-'+Math.random().toString(36).slice(2,10).toUpperCase());openSettingsPage('activation');toast('تم حفظ التفعيل المحلي')}
function clearYafaceActivation(){localStorage.removeItem('yaface_activated');localStorage.removeItem('yaface_activation_code');openSettingsPage('activation');toast('تم إلغاء التفعيل المحلي')}
function renderSettingsCashboxes(){const el=document.getElementById('settingsCashboxList');if(!el)return;el.innerHTML=(db.cashboxes||[]).map(b=>`<div class="settings-page-row"><span><b>${b.name}</b><small>الرصيد: ${money(cashboxBalance(b.id))}</small></span><button class="secondary small" onclick="renameCashbox(${b.id})">تعديل</button></div>`).join('')||'لا توجد صناديق'}
function addCashbox(){const n=prompt('اسم الصندوق الجديد');if(!n||!n.trim())return;db.cashboxes.push({id:Date.now(),name:n.trim(),opening:0,scope:cashScope==='south'?'south':'main'});persist();renderSettingsCashboxes();toast('تمت إضافة الصندوق')}
function renameCashbox(id){const b=db.cashboxes.find(x=>x.id===id);if(!b)return;const n=prompt('اسم الصندوق',b.name);if(!n||!n.trim())return;b.name=n.trim();persist();renderSettingsCashboxes();renderCashboxes();toast('تم تعديل الصندوق')}
function renderSettingsCurrencies(){const el=document.getElementById('settingsCurrencyList');if(!el)return;el.innerHTML=(db.currencies||[]).map(c=>`<div class="settings-page-row"><span><b>${c.name}</b><small>سعر الصرف: ${c.rate}</small></span><button class="secondary small" onclick="editCurrency('${c.name.replace(/'/g,"\\'")}')">تعديل</button></div>`).join('')}
function addCurrencyFromSettings(){const n=prompt('اسم العملة');if(!n||!n.trim())return;const r=Number(prompt('كم تساوي بالعملة الأساسية؟','1'));if(!Number.isFinite(r)||r<=0)return toast('سعر الصرف غير صحيح');if(db.currencies.some(c=>c.name===n.trim()))return toast('العملة موجودة');db.currencies.push({name:n.trim(),rate:r});persist();renderSettingsCurrencies();renderCurrencyOptions();toast('تمت إضافة العملة')}
function saveBaseCurrencySettings(){const n=document.getElementById('spBaseCurrency').value;if(!n)return;const factor=Number(db.currencies.find(c=>c.name===n)?.rate||1);db.currencies.forEach(c=>c.rate=Number(c.rate||1)/factor);db.currencies.find(c=>c.name===n).rate=1;db.settings.currency=n;{const so=document.getElementById('spSouthCurrency');if(so){if(so.value&&so.value!==n)db.settings.southCurrency=so.value;else delete db.settings.southCurrency}}persist();renderAll();toast('تم تحديث العملة الأساسية')}
function saveAppearanceSettings(){try{db.settings.themeColor=document.getElementById('spThemeColor').value;localStorage.setItem('yaface_language',document.getElementById('spLanguage').value);[['spFrameColor','frame_color'],['spFrameShape','frame_shape'],['spFrameWidth','frame_width'],['spFrameStyle','frame_style'],['spButtonShape','button_shape']].forEach(([id,key])=>{const e=document.getElementById(id);if(e)localStorage.setItem('yaface_'+key,e.value)});applyYafaceGlobalSettings();persist();toast('تم تطبيق اللون والخلفية والإطارات والأزرار')}catch(e){toast('تعذر حفظ المظهر: '+(e.message||''))}}
function saveMessageSettings(){localStorage.setItem('yaface_wa_phone',document.getElementById('spWaPhone').value.trim());toast('تم حفظ إعدادات الرسائل')}
function savePrintSettings(){try{db.settings.printPaper=document.getElementById('spPaper').value;db.settings.printOrientation=document.getElementById('spOrientation').value;const pf=document.getElementById('spPrintFont'),pc=document.getElementById('spPrintColor');if(pf)localStorage.setItem('yaface_print_font',pf.value);if(pc)localStorage.setItem('yaface_print_color',pc.value);persist();applyYafacePrintSettings();toast('تم تطبيق حجم الورق والاتجاه والخط والطباعة')}catch(e){toast('تعذر حفظ إعدادات الطباعة: '+(e.message||''))}}
function saveAppLockSettings(){const p=document.getElementById('spPin').value,c=document.getElementById('spPinConfirm').value;if(p.length<4||p!==c)return toast('تحقق من الرمز وتأكيده');localStorage.setItem('yaface_app_pin',p);localStorage.setItem('yaface_setting_appLockEnabled','1');toast('تم حفظ رمز القفل')}
function askYafaceAi(){const q=document.getElementById('spAiQuestion').value.trim();if(!q)return toast('اكتب السؤال أولاً');document.getElementById('spAiReply').textContent='لم يتم ربط مزود ذكاء اصطناعي بهذه النسخة بعد؛ يلزم إضافة API لتفعيل الإجابة.'}
function saveSupportPhone(){localStorage.setItem('yaface_support_phone',document.getElementById('spSupportPhone').value.replace(/[^0-9]/g,''));toast('تم حفظ الرقم')}
function saveDriveSettings(){const s=document.getElementById('spDriveSchedule');if(s)localStorage.setItem('yaface_drive_schedule',s.value);toast('تم حفظ إعدادات النسخ السحابي')}
function connectGoogleDriveSettings(){const email=prompt('أدخل بريد Google لحفظه كحساب النسخ المحلي','');if(email===null)return;if(email&&!/^\S+@\S+\.\S+$/.test(email))return toast('أدخل بريدًا إلكترونيًا صحيحًا');localStorage.setItem('yaface_drive_connected','1');localStorage.setItem('yaface_drive_email',email||'حساب Google');openSettingsPage('gdriveBackup');toast('تم حفظ حساب Google محليًا')}
function disconnectGoogleDriveSettings(){localStorage.removeItem('yaface_drive_connected');localStorage.removeItem('yaface_drive_email');openSettingsPage('gdriveBackup');toast('تم تسجيل الخروج محليًا')}
function renderGoogleDriveHistory(){const el=document.getElementById('gdriveHistoryList');if(!el)return;let a=[];try{a=JSON.parse(localStorage.getItem('yaface_drive_history')||'[]')}catch(e){}el.innerHTML=a.length?a.map(x=>`<div class="settings-page-row"><span><b>${x.filename||'نسخة احتياطية'}</b><small>${x.date||''} · ${x.size||''}</small></span><span>✅</span></div>`).join(''):'<div class="settings-page-note">لا توجد عمليات نسخ مسجلة بعد.</div>'}
function backupNowToGoogleDrive(){const blob=new Blob([JSON.stringify(db,null,2)],{type:'application/json'}),a=document.createElement('a');a.href=URL.createObjectURL(blob);a.download='yaface-google-drive-backup-'+new Date().toISOString().slice(0,10)+'.json';a.click();setTimeout(()=>URL.revokeObjectURL(a.href),500);let h=[];try{h=JSON.parse(localStorage.getItem('yaface_drive_history')||'[]')}catch(e){}h.unshift({filename:a.download,date:new Date().toLocaleString('ar-YE'),size:Math.round(blob.size/1024)+' KB'});localStorage.setItem('yaface_drive_history',JSON.stringify(h.slice(0,20)));renderGoogleDriveHistory();toast('تم تنزيل نسخة Google Drive محليًا')}
function restoreGoogleDriveBackup(e){const f=e.target.files&&e.target.files[0];if(!f)return;const r=new FileReader();r.onload=()=>{try{const x=JSON.parse(r.result);if(!x.items||!x.warehouses||!x.sales)throw 0;if(confirm('سيتم استبدال بيانات النظام الحالية. متابعة؟')){db=x;persist();renderAll();toast('تمت استعادة النسخة بنجاح')}}catch(err){toast('ملف النسخة غير صالح')}e.target.value=''};r.readAsText(f)}
function saveYoutubeSettings(){const v=(document.getElementById('spYoutube')||{}).value||'';if(v&&!/^https:\/\/(www\.)?(youtube\.com|youtu\.be)\//i.test(v))return toast('أدخل رابط YouTube صحيحاً');localStorage.setItem('yaface_youtube_url',v.trim());toast('تم حفظ رابط الشرح')}
function openYoutubeSettings(){const v=localStorage.getItem('yaface_youtube_url');if(v)window.open(v,'_blank');else toast('احفظ رابط الشرح أولاً')}
function saveTextSetting(key,id){const el=document.getElementById(id);if(el)localStorage.setItem(key,el.value);toast('تم حفظ النص')}
function saveContactSettings(){localStorage.setItem('yaface_contact_phone',(document.getElementById('spContactPhone').value||'').trim());localStorage.setItem('yaface_contact_email',(document.getElementById('spContactEmail').value||'').trim());toast('تم حفظ بيانات التواصل')}
function saveBackgroundImage(input){const f=input&&input.files&&input.files[0];if(!f)return;const r=new FileReader();r.onload=()=>{localStorage.setItem('yaface_background_data',r.result);localStorage.setItem('yaface_setting_backgroundEnabled','1');applyYafaceGlobalSettings();toast('تم حفظ الخلفية')};r.readAsDataURL(f)}
function clearAppearanceSettings(){['yaface_background_data','yaface_frame_color','yaface_frame_shape','yaface_frame_width','yaface_frame_style','yaface_button_shape'].forEach(k=>localStorage.removeItem(k));localStorage.removeItem('yaface_setting_backgroundEnabled');applyYafaceGlobalSettings();openSettingsPage('appearance');toast('تم إرجاع المظهر الافتراضي')}
function openSupportWhatsApp(){const n=localStorage.getItem('yaface_support_phone')||'967773544574';window.open('https://wa.me/'+n,'_blank')}
function shareYafaceApp(){if(navigator.share)navigator.share({title:'الإداري الشامل برو',text:'تطبيق إدارة المتجر',url:location.href}).catch(()=>{});else copyYafaceLink()}
function copyYafaceLink(){if(navigator.clipboard)navigator.clipboard.writeText(location.href).then(()=>toast('تم نسخ الرابط'));else prompt('انسخ الرابط',location.href)}
// إتاحة دوال الإعدادات صراحةً لأزرار HTML داخل Android WebView
window.openSettingsDrawer=openSettingsDrawer;window.closeSettingsDrawer=closeSettingsDrawer;window.settingsAction=settingsAction;window.openSettingsPage=openSettingsPage;window.closeSettingsPage=closeSettingsPage;

function go(id,btn){cashScope=id==='cashboxesSouth'?'south':'main';setCtx(cashScope);if(activeCashboxId){const ab=(db.cashboxes||[]).find(x=>String(x.id)===String(activeCashboxId));if(!ab||cbScopeOf(ab)!==cashScope)activeCashboxId=null}document.body.classList.toggle('branch-fullscreen',id==='accountBranches'||id==='controlPage');if(id==='cashboxes'||id==='cashboxesSouth'){document.body.classList.add('cashboxes-active');if(!activeCashboxId){cbEl('cashboxListView').hidden=false;cbEl('cashboxDetailView').hidden=true;document.body.classList.remove('cashbox-detail-active')}}else{document.body.classList.remove('cashboxes-active','cashbox-detail-active')}document.body.classList.toggle('account-focus',id==='suppliers'||id==='customers'||id==='expenseOwners'||id==='rentAccounts');document.body.classList.toggle('expenses-active',id==='expenses');document.querySelectorAll('.page').forEach(p=>p.classList.toggle('active',p.id===id));document.querySelectorAll('#nav button').forEach(b=>b.classList.remove('active'));if(btn)btn.classList.add('active');else document.querySelector(`#nav [data-page="${id}"]`)?.classList.add('active');let titles={activity:'ملخص النشاط',fxAccounts:'حساب الفوارق للعملات',expiredGoods:'بضايع انتهت الصلاحية',dashboard:'الرئيسية',pos:'موزع القات',purchases:'الشرائ من الرعيه',warehouses:'الايام',suppliers:'حسابات الموردين',rentAccounts:'حسابات اجارات الخرج',customers:'حسابات البياعين',cashboxes:'الصرافين شمال',bank:'الحوالات',cashboxesSouth:'الصرافين جنوب',reports:'التقارير والأرباح',items:'مجموعات اسم الشروات',itemAddPage:'إضافة أصناف',itemGroupsPage:'إضافة مجموعات',expenses:'حسابات المصروفات للعمال والمواد',expenseOwners:'حسابات المصروفات للعمال والمواد',accountBranches:'فروع الحساب',expenseInvoice:'تقسيم الخرج الشرائ قديم',accountsHub:'حسابات الموردين والمصروفات',expenseAccountsPage:'فواتير المصروفات',transfers:'التحويلات المخزنية',stock:'الجرد والتسويات',annualInventory:'الجرد السنوي',movement:'حركة اسم الشروات',sales:'فواتير البيع',barcodePrint:'طباعة باركود أصناف'};document.getElementById('appPageTitle').textContent=titles[id]||'نظام إدارة المتجر';toggleNav(false);if(id==='suppliers')accountHome('supplier');if(id==='rentAccounts')accountHome('rentOwner');if(id==='warehouses')showDayGroups();if(id==='expenseOwners')accountHome('expenseOwner');if(id==='customers')accountHome('customer');if(id==='expenses'){activeExpenseAccountId=null;renderExpenseAccounts()}renderAll();if(id==='barcodePrint')renderBarcodePrintItems()}
function whName(id){return db.warehouses.find(w=>w.id==id)?.name||'—'}
function qty(i,w){return Number(i.stock?.[w]||0)}
function totalQty(i){return db.warehouses.reduce((s,w)=>s+qty(i,w.id),0)}
function addMove(type,itemId,wh,inQty,outQty,note){db.movements.unshift({date:date(),type,itemId,wh:Number(wh),inQty:Number(inQty||0),outQty:Number(outQty||0),note})}
function options(id,arr,selected){let el=document.getElementById(id),old=selected??el.value;el.innerHTML=arr.map(x=>`<option value="${x.id}">${x.name}</option>`).join('');if(arr.some(x=>String(x.id)===String(old)))el.value=old}
function renderSelects(){
 let wh=db.warehouses.map(w=>({id:w.id,name:w.name})),it=db.items.map(i=>({id:i.id,name:i.name}));
 ['posWh','stockWh','moveWh','buyWh','trFrom','trTo'].forEach(id=>options(id,wh));
 ['trItem','stockItem','moveItem','buyLineItem'].forEach(id=>options(id,it));
 let c=document.getElementById('saleCustomer'),old=c.value;c.innerHTML=db.customers.map(x=>`<option value="${x.id}">${x.name}</option>`).join('');if(db.customers.some(x=>String(x.id)===old))c.value=old;let cb=document.getElementById('saleCashbox'),oldBox=cb.value;cb.innerHTML=mainCashboxes().map(x=>`<option value="${x.id}">${x.name}</option>`).join('');if(db.cashboxes.some(x=>String(x.id)===oldBox))cb.value=oldBox;let bs=document.getElementById('buySupplier');if(bs){let oldS=bs.value;bs.innerHTML='<option value="">بدون مورد محدد</option>'+db.suppliers.map(x=>`<option value="${x.id}">${x.name}</option>`).join('');if(db.suppliers.some(x=>String(x.id)===oldS))bs.value=oldS;}let buyBox=document.getElementById('buyCashbox');if(buyBox){let oldBuyBox=buyBox.value;buyBox.innerHTML=mainCashboxes().map(x=>`<option value="${x.id}">${x.name}</option>`).join('');if(db.cashboxes.some(x=>String(x.id)===oldBuyBox))buyBox.value=oldBuyBox;}let sl=document.getElementById('supplierLedgerSelect');if(sl){let oldL=sl.value;sl.innerHTML=db.suppliers.map(x=>`<option value="${x.id}">${x.name}</option>`).join('');if(db.suppliers.some(x=>String(x.id)===oldL))sl.value=oldL;}let cf=document.getElementById('cashFilter');if(cf){let f=cf.value;cf.innerHTML='<option value="0">كل الصناديق</option>'+mainCashboxes().map(x=>`<option value="${x.id}">${x.name}</option>`).join('');if(db.cashboxes.some(x=>String(x.id)===f))cf.value=f;}let eb=document.getElementById('expenseCashbox');if(eb){let oldEb=eb.value;eb.innerHTML=mainCashboxes().map(x=>`<option value="${x.id}">${x.name}</option>`).join('');if(db.cashboxes.some(x=>String(x.id)===oldEb))eb.value=oldEb;}let ef=document.getElementById('expenseBoxFilter');if(ef){let oldEf=ef.value;ef.innerHTML='<option value="">كل الصناديق</option>'+mainCashboxes().map(x=>`<option value="${x.id}">${x.name}</option>`).join('');if(db.cashboxes.some(x=>String(x.id)===oldEf))ef.value=oldEf;}
}
function generateUniqueItemBarcode(){let code;do{code='29'+String(Date.now()).slice(-11);if(db.items.some(x=>String(x.barcode||'')===code))code='29'+String(Date.now()+Math.floor(Math.random()*999999)).slice(-11)}while(db.items.some(x=>String(x.barcode||'')===code));return code}
function ensureItemBarcode(item){if(!item)return '';if(!String(item.barcode||'').trim()){item.barcode=generateUniqueItemBarcode();persist();toast('تم إنشاء باركود تلقائي للصنف وحفظه')}return String(item.barcode).trim()}
function renderBarcodePrintItems(){const el=document.getElementById('barcodePrintItem');if(!el)return;const old=el.value;el.innerHTML='<option value="">اختر الصنف</option>'+db.items.map(i=>`<option value="${i.id}">${escapeHtml(i.name)}</option>`).join('');if(db.items.some(i=>String(i.id)===old))el.value=old;showBarcodePrintPreview()}
function showBarcodePrintPreview(){const id=Number(document.getElementById('barcodePrintItem')?.value),i=db.items.find(x=>x.id===id),box=document.getElementById('barcodePrintInfo');if(!box)return;if(!i){box.textContent='اختر اسم الصنف وسيتم إنشاء باركود تلقائياً إذا لم يكن مسجلاً.';return}const code=ensureItemBarcode(i);box.innerHTML=`<strong>الصنف:</strong> ${escapeHtml(i.name)}　 |　 <strong>الباركود:</strong> ${escapeHtml(code)}　 |　 <strong>سعر البيع:</strong> ${money(i.price)}`}
function escapeHtml(v){return String(v??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]))}
function printSelectedItemBarcode(){const id=Number(document.getElementById('barcodePrintItem')?.value),item=db.items.find(x=>x.id===id);if(!item)return toast('اختر اسم الصنف أولاً');const generatedCode=ensureItemBarcode(item);let copies=Math.max(1,Math.min(500,Number(document.getElementById('barcodePrintCopies')?.value)||1));const win=window.open('','_blank','width=800,height=700');if(!win)return toast('اسمح بالنوافذ المنبثقة للطباعة');const name=escapeHtml(item.name),code=escapeHtml(generatedCode);win.document.write(`<!doctype html><html lang="ar" dir="rtl"><head><meta charset="utf-8"><title>باركود ${name}</title><script src="https://cdn.jsdelivr.net/npm/jsbarcode@3.11.6/dist/JsBarcode.all.min.js"><\/script><style>body{font-family:Tahoma,Arial;margin:10mm}.labels{display:grid;grid-template-columns:repeat(3,1fr);gap:5mm}.label{height:32mm;border:1px dashed #bbb;display:flex;flex-direction:column;align-items:center;justify-content:center;padding:2mm;overflow:hidden;break-inside:avoid}.name{font-size:11pt;font-weight:bold;text-align:center;margin-bottom:2mm}.code{font-size:9pt;margin-top:1mm}.label svg{max-width:100%;height:17mm}@media print{body{margin:5mm}.label{border:0}}</style></head><body><div class="labels">${Array.from({length:copies},()=>`<div class="label"><div class="name">${name}</div><svg class="barcode"></svg><div class="code">${code}</div></div>`).join('')}</div><script>window.onload=function(){try{document.querySelectorAll('.barcode').forEach(el=>JsBarcode(el,${JSON.stringify(String(generatedCode))},{format:'CODE128',displayValue:false,margin:0,height:48,lineColor:'#000',width:1.6}));setTimeout(()=>window.print(),400)}catch(e){document.body.innerHTML='<p style="font-family:Tahoma">تعذر إنشاء الباركود. تحقق من اتصال الإنترنت ثم أعد المحاولة.</p>'}};<\/script></body></html>`);win.document.close()}
function renderAll(){ensureItemGroups();processExpiredLots();renderFixedAccountPages();renderItemGroups();renderMeasureUnits();if(activeItemGroup)renderGroupItems();renderSelects();renderPurchaseDraft();renderDashboard();renderProducts();renderCart();renderItems();renderWarehouses();renderStock();renderAnnualInventory();renderMovement();renderSales();renderPurchases();renderSuppliers();renderSupplierLedger();renderCustomers();renderReports();renderSettings();renderCashboxes();renderCashboxFilterResults();renderExpenses();renderExpenseAccounts();renderPosCashInfo()}
function renderDashboard(){
 let todayKey=new Date().toISOString().slice(0,10),todaySales=db.sales.filter(s=>s.key===todayKey&&s.status!=='ملغاة');
 document.getElementById('dSales').textContent=money(todaySales.reduce((a,s)=>a+s.total,0));document.getElementById('dCount').textContent=todaySales.length;document.getElementById('dItems').textContent=db.items.length;
 let low=db.items.filter(i=>db.warehouses.some(w=>qty(i,w.id)<=i.min));document.getElementById('dLow').textContent=low.length;
 let out=db.items.filter(i=>db.warehouses.every(w=>qty(i,w.id)<=0));document.getElementById('dOut').textContent=out.length;
 const fx=db.cash.filter(t=>String(t.type||'').startsWith('فارق صرف')),gain=fx.filter(t=>Number(t.amount)>0).reduce((a,t)=>a+Number(t.amount),0),loss=-fx.filter(t=>Number(t.amount)<0).reduce((a,t)=>a+Number(t.amount),0);
 document.getElementById('dFxGain').textContent=money(gain);document.getElementById('dFxLoss').textContent=money(loss);document.getElementById('dFxNet').textContent=money(gain-loss);

}
function renderProducts(){let q=(document.getElementById('posSearch')?.value||'').trim().toLowerCase(),w=Number(val('posWh')||1);let a=db.items.filter(i=>(!q||i.name.toLowerCase().includes(q)||String(i.barcode||'').toLowerCase().includes(q))&&qty(i,w)>0);document.getElementById('productGrid').innerHTML=a.map(i=>`<button class="product" onclick="addCart(${i.id})"><span>📦</span><strong>${i.name}</strong><small>${i.barcode?i.barcode+' · ':''}متوفر ${qty(i,w)} ${i.unit}</small><div class="price">${money(i.price)}</div></button>`).join('')||'<div class="empty">لا توجد أصناف مطابقة ومتاحة في هذا اليوم</div>'}
function focusPosSearch(){let el=document.getElementById('posSearch');if(el){el.focus();el.select()}}
function findBarcode(code){let c=String(code||'').trim().toLowerCase();return db.items.find(i=>String(i.barcode||'').trim().toLowerCase()===c)}
function addBarcodeToCart(code){let item=findBarcode(code);if(!item){toast('لم يتم العثور على باركود: '+code);return false}let w=Number(val('posWh')||db.warehouses[0]?.id),available=qty(item,w),inCart=cart.find(x=>x.id===item.id)?.qty||0;if(available<=inCart&&!db.settings.negative){toast('لا توجد كمية متاحة إضافية من '+item.name);return false}addCart(item.id);{const ps=document.getElementById('posSearch');if(ps)ps.value=''};renderProducts();focusPosSearch();toast('تمت إضافة '+item.name);return true}

let barcodeStream=null,barcodeActive=false,barcodeDetector=null,barcodeFrame=null,barcodeScanTarget="pos";

async function startItemBarcodeScan(){barcodeScanTarget='item';return openBarcodeCamera()}
async function openBarcodeCamera(){if(!('BarcodeDetector' in window)){toast('المتصفح لا يدعم قراءة الباركود بالكاميرا. استخدم قارئ USB أو أدخل الرقم يدوياً');return}if(!navigator.mediaDevices?.getUserMedia){toast('الكاميرا تحتاج إلى اتصال آمن HTTPS أو localhost');return}try{barcodeDetector=new BarcodeDetector({formats:['ean_13','ean_8','code_128','code_39','upc_a','upc_e','itf','qr_code']});let video=document.getElementById('barcodeVideo');document.getElementById('barcodeModal').classList.add('show');document.getElementById('barcodeStatus').textContent='جارٍ تشغيل الكاميرا...';barcodeStream=await navigator.mediaDevices.getUserMedia({video:{facingMode:{ideal:'environment'}},audio:false});video.srcObject=barcodeStream;await video.play();barcodeActive=true;document.getElementById('barcodeStatus').textContent=barcodeScanTarget==='item'?'وجّه الكاميرا نحو باركود الصنف الجديد.':'وجّه الكاميرا نحو الباركود.';scanBarcodeFrame()}catch(err){stopBarcodeScan();toast(err?.name==='NotAllowedError'?'اسمح للمتصفح باستخدام الكاميرا من إعدادات الموقع':'تعذر تشغيل الكاميرا. تأكد من السماح بالكاميرا واستخدام اتصال HTTPS')}}
async function scanBarcodeFrame(){if(!barcodeActive)return;try{let video=document.getElementById('barcodeVideo');if(video.readyState>=2){let codes=await barcodeDetector.detect(video);if(codes.length&&codes[0].rawValue){let value=codes[0].rawValue;let target=barcodeScanTarget;stopBarcodeScan();if(target==='item'){let field=document.getElementById('fBarcode');field.value=value;field.dispatchEvent(new Event('input',{bubbles:true}));toast('تمت قراءة الباركود: '+value);field.focus()}else addBarcodeToCart(value);return}}}catch(e){}if(barcodeActive)barcodeFrame=requestAnimationFrame(scanBarcodeFrame)}
function stopBarcodeScan(){barcodeActive=false;if(barcodeFrame)cancelAnimationFrame(barcodeFrame);if(barcodeStream){barcodeStream.getTracks().forEach(t=>t.stop());barcodeStream=null}let video=document.getElementById('barcodeVideo');if(video)video.srcObject=null;document.getElementById('barcodeModal')?.classList.remove('show')}
function addCart(id){let i=db.items.find(x=>x.id===id),w=Number(val('posWh'));let r=cart.find(x=>x.id===id);if(!db.settings.negative&&((r?.qty||0)+1)>qty(i,w)){toast('الكمية تتجاوز رصيد اليوم');return}if(r)r.qty++;else cart.push({id,qty:1});renderCart()}
function subtotal(){return cart.reduce((s,r)=>s+(db.items.find(i=>i.id===r.id)?.price||0)*r.qty,0)}
function grand(){return Math.max(0,subtotal()-Math.max(0,num('discount')))}
function renderCart(){let w=Number(val('posWh')||1);document.getElementById('cart').innerHTML=cart.length?`<div class="tablewrap"><table><thead><tr><th>اسم الشروه</th><th>الكميه</th><th>سعر الشراء</th><th>سعر الخرج</th><th>الاجمالي</th><th></th></tr></thead><tbody>${cart.map(r=>{let i=db.items.find(x=>x.id===r.id);return `<tr><td>${i.name}</td><td><button class="small secondary" onclick="cartQty(${i.id},-1)">−</button> ${r.qty} <button class="small secondary" onclick="cartQty(${i.id},1)">+</button></td><td>${money(Number(i.cost||0))}</td><td>${money(i.price)}</td><td>${money(i.price*r.qty)}</td><td><button class="red small" onclick="removeCart(${i.id})">×</button></td></tr>`}).join('')}</tbody></table></div>`:'<div class="empty">السلة فارغة</div>';
document.getElementById('subTotal').textContent=money(subtotal());document.getElementById('grandTotal').textContent=money(grand());let p=val('payType');if(p==='cash')document.getElementById('paid').value=grand();if(p==='credit')document.getElementById('paid').value=0;renderPosCashInfo()}
function cartQty(id,d){let r=cart.find(x=>x.id===id),i=db.items.find(x=>x.id===id),w=Number(val('posWh'));if(d>0&&!db.settings.negative&&r.qty+1>qty(i,w)){toast('المخزون لا يكفي');return}r.qty+=d;if(r.qty<=0)removeCart(id);else renderCart()}
function removeCart(id){cart=cart.filter(x=>x.id!==id);renderCart()}
function clearCart(){cart=[];document.getElementById('discount').value=0;renderCart()}
function paymentChanged(){let p=val('payType'),cur=val('paidCurrency')||db.settings.currency;if(p==='cash'&&cur===db.settings.currency)document.getElementById('paid').value=grand();if(p==='credit')document.getElementById('paid').value=0;renderPosCashInfo()}
function onPaidCurrencyChanged(){let cur=val('paidCurrency')||db.settings.currency;{const pr=document.getElementById('paidRate');if(pr)pr.value=''}if(cur===db.settings.currency){if(val('payType')==='cash')document.getElementById('paid').value=grand()}else{document.getElementById('paid').value=0;setTimeout(()=>{const el=document.getElementById('paid');if(el){el.focus();el.select()}},0)}renderPosCashInfo()}
function cashboxBalance(id){let b=db.cashboxes.find(x=>x.id==id);return Number(b?.opening||0)+db.cash.filter(t=>t.boxId==id).reduce((a,t)=>a+Number(t.amount||0),0)}
function currencyRate(name){return Number(db.currencies?.find(c=>c.name===name)?.rate||1)}
function posPaidRate(cur){return cur===db.settings.currency?1:Number(document.getElementById('paidRate')?.value||0)}
function renderPosCashInfo(){let id=Number(document.getElementById('saleCashbox')?.value||db.cashboxes[0]?.id),b=db.cashboxes.find(x=>x.id===id),paid=Number(document.getElementById('paid')?.value||0),cur=val('paidCurrency')||db.settings.currency,basePaid=paid*posPaidRate(cur),total=grand();{const w=document.getElementById('paidRateWrap');if(w)w.style.display=cur===db.settings.currency?'none':''}let n=document.getElementById('posCashName');if(n)n.textContent=b?.name||'—';let r=document.getElementById('posCashBalance');if(r)r.textContent=money(cashboxBalance(id));let bp=document.getElementById('paidBase');if(bp)bp.value=money(basePaid);let d=document.getElementById('posDue');if(d)d.value=money(Math.max(0,total-basePaid));let ch=document.getElementById('posChange');if(ch)ch.value=money(Math.max(0,basePaid-total))}
function completeSale(){
 if(!cart.length)return toast('السلة فارغة');let w=Number(val('posWh')),total=grand(),type=val('payType'),paidCurrency=val('paidCurrency')||db.settings.currency,isBaseCur=paidCurrency===db.settings.currency,paidEntered=type==='credit'?0:(type==='cash'&&isBaseCur)?total:num('paid'),exchangeRate=posPaidRate(paidCurrency),paid=paidEntered*exchangeRate,change=Math.max(0,paid-total),collected=Math.min(total,paid);
 if(paid<0)return toast('تحقق من المبلغ المدفوع');if(type==='cash'&&!isBaseCur&&paidEntered<=0)return toast('أدخل المبلغ المدفوع بهذه العملة');if(!isBaseCur&&paidEntered>0&&!(exchangeRate>0))return toast('أدخل سعر العملة يدوياً');if(type==='partial'&&paid<=0)return toast('أدخل المبلغ المدفوع');let cust=db.customers.find(c=>c.id==val('saleCustomer'));if(type==='credit'&&cust.id===1)return toast('اختر عميلاً للفاتورة الآجلة');
 for(let r of cart){let i=db.items.find(x=>x.id===r.id);if(!db.settings.negative&&r.qty>qty(i,w))return toast('المخزون لا يكفي للصنف '+i.name)}
 let lines=cart.map(r=>{let i=db.items.find(x=>x.id===r.id);return {itemId:i.id,name:i.name,qty:r.qty,price:i.price,cost:i.cost,total:i.price*r.qty}});
 let cost=lines.reduce((s,x)=>s+x.cost*x.qty,0),s={id:'INV-'+Date.now().toString().slice(-8),date:date(),key:new Date().toISOString().slice(0,10),customerId:cust.id,customer:cust.name,warehouse:w,items:lines,subtotal:subtotal(),discount:num('discount'),total,paid:collected,due:total-collected,paidEntered,paidCurrency,exchangeRate,change,cost,profit:total-cost,status:'مكتملة'};
 lines.forEach(x=>{let i=db.items.find(z=>z.id===x.itemId);i.stock[w]=qty(i,w)-x.qty;x.lotAllocations=consumePurchaseLots(i.id,w,x.qty);addMove('بيع',i.id,w,0,x.qty,s.id)});cust.balance+=s.due;cust.transactions=cust.transactions||[];cust.transactions.push({date:s.key,type:'فاتورة بيع',ref:s.id,note:'إجمالي '+money(s.total)+' - المدفوع '+money(s.paid),debit:s.due,credit:0,balance:cust.balance});db.sales.push(s);const saleBoxId=Number(val('saleCashbox')||db.cashboxes[0].id);
 if(paidCurrency!==db.settings.currency&&paidEntered>0){
  const units=paidEntered,costRate=exchangeRate,book=units*exchangeRate;
  db.cash.push({date:s.date,type:'قبض عملة بالكاشير',ref:fmtUnits(units)+' '+paidCurrency+' × '+exchangeRate+' - فاتورة '+s.id,invoiceId:s.id,currency:paidCurrency,units,rate:costRate,saleRate:exchangeRate,amount:book,cost:book,boxId:saleBoxId});
  
  if(change>0)db.cash.push({date:s.date,type:'مرتجع زيادة عملة',ref:'مرتجع زيادة عملة على رقم الفاتورة '+s.id,invoiceId:s.id,currency:db.settings.currency,amount:-change,boxId:saleBoxId});
 }else if(collected)db.cash.push({date:s.date,type:'قبض بيع',ref:s.id,amount:collected,boxId:saleBoxId,currency:db.settings.currency,sourceCurrency:paidCurrency,sourceAmount:paidEntered,exchangeRate});persist();cart=[];document.getElementById('discount').value=0;renderCart();toast('تم حفظ الفاتورة '+s.id);printSale(s)
}
function printSale(s){let win=window.open('','_blank','width=340,height=700');if(!win){toast('تم الحفظ. اسمح بالنوافذ المنبثقة للطباعة');return}win.document.write(`<html dir="rtl"><meta charset="utf-8"><title>${s.id}</title><style>@page{size:80mm auto;margin:2mm}*{box-sizing:border-box}body{font-family:Tahoma,Arial;width:72mm;margin:0 auto;padding:1mm;font-size:12px;color:#000}h2{font-size:15px;margin:4px 0}h3{font-size:13px;margin:4px 0}p{margin:3px 0;font-size:11px}table{width:100%;border-collapse:collapse;font-size:11px}td,th{border-bottom:1px dashed #000;padding:3px 1px;text-align:right}.c{text-align:center}</style><body><h2 class="c">${db.settings.store}</h2><p class="c">فاتورة بيع</p><p>رقم: ${s.id}<br>التاريخ: ${s.date}<br>العميل: ${s.customer}<br>اليوم: ${whName(s.warehouse)}</p><table><tr><th>الصنف</th><th>ك</th><th>السعر</th><th>الإجمالي</th></tr>${s.items.map(x=>`<tr><td>${x.name}</td><td>${x.qty}</td><td>${x.price}</td><td>${x.total}</td></tr>`).join('')}</table><h3>الصافي: ${money(s.total)}</h3><p>المدفوع: ${money(s.paid)}<br>${s.paidCurrency&&s.paidCurrency!==db.settings.currency?'المستلم: '+s.paidEntered+' '+s.paidCurrency+' × '+s.exchangeRate+' = '+money(s.paid):''}<br>المتبقي: ${money(s.due)}<br>${s.change>0?'النقد المرتجع: '+money(s.change):''}</p><p class="c">شكراً لتسوقكم</p><script>window.print()<\/script><div class="exp-acct-modal" id="expenseAccountModal"><div class="exp-acct-dialog"><h3 id="expenseAccountModalTitle">إضافة حساب مصروف تشغيلي</h3><div id="expenseAccountFields" class="exp-acct-form"><div class="field"><label>اسم الحساب *</label><input id="eaName" placeholder="مثال: الكهرباء"></div></div><div class="foot" style="margin-top:16px"><button class="secondary" onclick="closeExpenseAccountModal()">إلغاء</button><button class="green" onclick="saveExpenseAccount()">حفظ</button></div></div></div>
</body></html>`);win.document.close()}
function fillMeasureUnitSelect(id,selected){let el=document.getElementById(id);if(!el)return;let units=[...new Set([...(db.measureUnits||[]),selected||'حبة'].filter(Boolean))];el.innerHTML=units.map(u=>`<option value="${u}">${u}</option>`).join('');el.value=selected&&units.includes(selected)?selected:units[0]||'حبة'}
function addMeasureUnit(){let v=val('measureUnitName').trim();if(!v)return toast('أدخل اسم الوحدة');if(!db.measureUnits)db.measureUnits=[];if(db.measureUnits.some(x=>x.toLowerCase()===v.toLowerCase()))return toast('وحدة القياس موجودة بالفعل');db.measureUnits.push(v);document.getElementById('measureUnitName').value='';renderMeasureUnits();persist()}
function saveMeasureUnits(){persist();renderMeasureUnits();toast('تم حفظ وحدات القياس')}
function renderMeasureUnits(){let el=document.getElementById('measureUnitList');if(!el)return;el.innerHTML=(db.measureUnits||[]).map((u,i)=>`<div class="settings-page-row"><b>${u}</b><button class="secondary small" onclick="removeMeasureUnit(${i})">حذف</button></div>`).join('')||'<div class="settings-page-note">لا توجد وحدات قياس</div>'}
function removeMeasureUnit(i){let u=db.measureUnits[i];if(db.items.some(x=>x.unit===u)||db.itemGroups.some(x=>x.unit===u))return toast('لا يمكن حذف وحدة مستخدمة في اسم الشروات أو المجموعات');db.measureUnits.splice(i,1);persist();renderMeasureUnits()}
function calcSalePrice(cost,margin){return Math.round(Number(cost||0)*(1+Number(margin||0)/100)*100)/100}
function updateCalcPrice(){const el=document.getElementById('fPrice');if(el)el.value=calcSalePrice(num('fCost'),num('fMargin'))}
function ensureItemGroups(){if(!Array.isArray(db.salesReturns))db.salesReturns=[];if(!Array.isArray(db.purchaseReturns))db.purchaseReturns=[];if(!Array.isArray(db.expiryLosses))db.expiryLosses=[];if(!Array.isArray(db.expenseAccounts))db.expenseAccounts=[];[[900001,'fx','حساب الفوارق للعملات'],[900002,'expired','بضايع انتهت الصلاحية']].forEach(([id,k,n])=>{let a=db.expenseAccounts.find(x=>x.fixed===k);if(!a)db.expenseAccounts.push({id,name:n,fixed:k});else a.name=n});(db.items||[]).forEach(i=>{if(i.margin===undefined){const c=Number(i.cost||0);i.margin=c>0?Math.round((Number(i.price||0)-c)/c*10000)/100:0}});if(!Array.isArray(db.itemGroups))db.itemGroups=[];const seen=new Set(db.itemGroups.map(g=>String(g.name).trim()));(db.items||[]).forEach(i=>{let name=String(i.category||'عام').trim()||'عام';if(!seen.has(name)){db.itemGroups.push({id:'grp-'+Date.now()+'-'+Math.random().toString(36).slice(2,7),name,unit:i.unit||'حبة'});seen.add(name)}});db.itemGroups.forEach(g=>{if(!g.unit)g.unit='حبة'});}
function showItemGroups(){activeItemGroup=null;document.getElementById('itemGroupsView').hidden=false;document.getElementById('itemGroupDetailView').hidden=true;renderItemGroups()}
function openItemGroupModal(){document.getElementById('itemGroupName').value='';fillMeasureUnitSelect('itemGroupUnit','حبة');document.getElementById('itemGroupModal').classList.add('show')}
function closeItemGroupModal(){document.getElementById('itemGroupModal').classList.remove('show')}
function saveItemGroup(){let name=val('itemGroupName').trim(),unit=val('itemGroupUnit').trim();if(!name)return toast('أدخل اسم المجموعة');if(!unit)return toast('أدخل وحدة القياس');if(db.itemGroups.some(g=>g.name.toLowerCase()===name.toLowerCase()))return toast('هذه المجموعة موجودة بالفعل');db.itemGroups.push({id:'grp-'+Date.now(),name,unit});closeItemGroupModal();persist();showItemGroups();toast('تمت إضافة المجموعة')}
function renderItemGroups(){let html=db.itemGroups.map(g=>{let count=db.items.filter(i=>i.category===g.name).length;return `<button class="launcher-card" onclick="openItemGroup('${String(g.id)}')"><span class="launcher-icon">📁</span><strong>${g.name}</strong><span>وحدة القياس: ${g.unit}</span><span>${count} صنف</span></button>`}).join('')||'<div class="panel">لا توجد مجموعات بعد. اضغط إضافة مجموعة للبدء.</div>';['itemGroupCards','itemGroupCardsSettings'].forEach(id=>{let host=document.getElementById(id);if(host)host.innerHTML=html})}
function openItemGroup(id){let g=db.itemGroups.find(x=>String(x.id)===String(id));if(!g)return;activeItemGroup=g.id;document.getElementById('itemGroupsView').hidden=true;document.getElementById('itemGroupDetailView').hidden=false;document.getElementById('itemGroupDetailTitle').textContent=g.name;document.getElementById('itemGroupDetailUnit').textContent='وحدة القياس الافتراضية: '+g.unit;document.getElementById('groupItemSearch').value='';renderGroupItems()}
function openItemForGroup(){let g=db.itemGroups.find(x=>String(x.id)===String(activeItemGroup));if(!g)return;openItem();document.getElementById('fCategory').value=g.name;document.getElementById('fUnit').value=g.unit}
function renderGroupItems(){let g=db.itemGroups.find(x=>String(x.id)===String(activeItemGroup));if(!g)return;let q=(val('groupItemSearch')||'').toLowerCase();let rows=db.items.filter(i=>i.category===g.name&&(i.name.toLowerCase().includes(q)||String(i.barcode||'').includes(q)));document.getElementById('groupItemRows').innerHTML=rows.map(i=>`<tr><td>${i.barcode||'—'}</td><td>${i.name}</td><td>${money(i.cost)}</td><td>${money(i.price)}</td><td>${totalQty(i)}</td><td>${i.unit||g.unit}</td><td><button class="secondary small" onclick="openItem(${i.id})">تعديل</button></td></tr>`).join('')||'<tr><td colspan="7" class="empty">لا توجد أصناف في هذه المجموعة. اضغط إضافة صنف داخل المجموعة.</td></tr>'}
function openItem(id){editing=id||null;let i=db.items.find(x=>x.id===id);fillMeasureUnitSelect('fUnit',i?.unit||(db.itemGroups.find(g=>String(g.id)===String(activeItemGroup))?.unit)||'حبة');document.getElementById('itemTitle').textContent=i?'تعديل الصنف':'إضافة صنف جديد';[['fName',i?.name||''],['fBarcode',i?.barcode||''],['fCategory',i?.category||(db.itemGroups.find(g=>String(g.id)===String(activeItemGroup))?.name)||'عام'],['fUnit',i?.unit||(db.itemGroups.find(g=>String(g.id)===String(activeItemGroup))?.unit)||'حبة'],['fCost',i?.cost??0],['fMargin',i?.margin??0],['fPrice',i?.price??0],['fQty',i?totalQty(i):0],['fMin',i?.min??5]].forEach(([k,v])=>document.getElementById(k).value=v);document.getElementById('itemModal').classList.add('show')}
function closeItem(){document.getElementById('itemModal').classList.remove('show')}
function saveItem(){let name=val('fName').trim();if(!name)return toast('أدخل اسم الصنف');let data={name,barcode:val('fBarcode').trim(),category:val('fCategory').trim()||'عام',unit:val('fUnit').trim()||'حبة',cost:num('fCost'),margin:num('fMargin'),price:calcSalePrice(num('fCost'),num('fMargin')),min:num('fMin')};if(editing){let i=db.items.find(x=>x.id===editing);Object.assign(i,data)}else{let id=Date.now(),w=db.warehouses[0].id;data.id=id;data.stock={[w]:num('fQty')};db.items.push(data);if(num('fQty'))addMove('رصيد افتتاحي',id,w,num('fQty'),0,'إضافة صنف')}closeItem();persist();if(activeItemGroup)renderGroupItems();toast('تم حفظ الصنف')}
function renderItems(){const rowsEl=document.getElementById('itemRows');if(!rowsEl)return;let q=(val('itemSearch')||'').toLowerCase();rowsEl.innerHTML=db.items.filter(i=>i.name.toLowerCase().includes(q)||String(i.barcode).includes(q)).map(i=>`<tr><td>${i.barcode||'—'}</td><td>${i.name}</td><td>${i.category}</td><td>${money(i.cost)}</td><td>${money(i.price)}</td><td>${totalQty(i)}</td><td>${i.unit}</td><td><button class="secondary small" onclick="openItem(${i.id})">تعديل</button></td></tr>`).join('')||'<tr><td colspan="8">لا توجد أصناف</td></tr>'}
function addCashbox(){let name=prompt('اسم الصندوق الجديد:');if(!name?.trim())return;let opening=Number(prompt('الرصيد الافتتاحي للصندوق:', '0')||0);if(!Number.isFinite(opening)||opening<0)return toast('أدخل رصيداً افتتاحياً صحيحاً');db.cashboxes.push({id:Date.now(),name:name.trim(),opening,scope:cashScope==='south'?'south':'main'});persist();renderCashboxes();toast('تم إنشاء الصندوق')}

let cashboxFilter=null;
function setCashboxFilter(k){cashboxFilter=cashboxFilter===k?null:k;renderCashboxes();renderCashboxFilterResults()}
function renderCashboxFilterResults(){const el=cbEl('cashboxFilterResults');if(!el)return;if(!cashboxFilter){el.innerHTML='';return}const label={owed:'عليكم',due:'لكم',balance:'الباقي'}[cashboxFilter];const boxValue=b=>{const tx=db.cash.filter(t=>t.boxId==b.id);if(cashboxFilter==='owed')return -tx.filter(t=>Number(t.amount)<0).reduce((a,t)=>a+Number(t.amount),0);if(cashboxFilter==='due')return tx.filter(t=>Number(t.amount)>0).reduce((a,t)=>a+Number(t.amount),0);return cashboxBalance(b.id)};const rows=mainCashboxes().map(b=>({name:b.name,v:boxValue(b)}));const total=rows.reduce((a,r)=>a+r.v,0);const cls=cashboxFilter==='owed'?'cash-out':cashboxFilter==='due'?'cash-in':'';el.innerHTML=`<div class="cashbox-detail-panel"><h2>نواتج الصناديق: ${label}</h2><table><thead><tr><th>الصندوق</th><th>${label}</th></tr></thead><tbody>${rows.map(r=>`<tr><td>${r.name}</td><td class="${cls}">${money(r.v)}</td></tr>`).join('')||'<tr><td colspan="2">لا توجد صناديق</td></tr>'}</tbody><tfoot><tr><th>الإجمالي</th><th class="${cls}">${money(total)}</th></tr></tfoot></table></div>`}
function renderCashboxes(){const cur=cashScope;try{cashScope='main';renderCashboxesOne();cashScope='south';renderCashboxesOne()}finally{cashScope=cur;setCtx(cashScope)}}
function renderCashboxesOne(){let cards=cbEl('cashboxCards'),rows=cbEl('cashboxRows');if(!cards||!rows)return;setCtx(cashScope);
 const outerCurrencyHtml=b=>{const base=boxBase(b.id),currencies=db.currencies?.length?db.currencies:[{name:base}];const html=currencies.map(c=>{const isBase=c.name===base,bal=isBase?boxCurrencyBalance(b.id,c.name):boxCurrencyBalance(b.id,c.name);if(Math.abs(Number(bal||0))<0.0000001)return '';const fmt=isBase?money:fmtUnits;const side=Number(bal)>0?'لكم':Number(bal)<0?'عليكم':'';return `<span class=\"cashbox-currency-chip ${Number(bal)<0?'negative':''}\"><b>${escapeHtml(c.name)}:</b> ${side?side+' ':''}${fmt(Math.abs(Number(bal)))}</span>`}).join('');return html?`<div class=\"cashbox-outer-currencies\">${html}</div>`:''};
const sIds=new Set(cbScopeBoxes().map(b=>String(b.id))),sc=t=>sIds.has(String(t.boxId));const fxRows=db.cash.filter(t=>sc(t)&&String(t.type||'').startsWith('فارق صرف')),fxGain=fxRows.filter(t=>Number(t.amount)>0).reduce((a,t)=>a+Number(t.amount),0),fxLoss=-fxRows.filter(t=>Number(t.amount)<0).reduce((a,t)=>a+Number(t.amount),0);let total=cbScopeBoxes().reduce((a,b)=>a+cashboxBalance(b.id),0),receipts=db.cash.filter(t=>sc(t)&&Number(t.amount)>0).reduce((a,t)=>a+Number(t.amount),0),payments=-db.cash.filter(t=>sc(t)&&Number(t.amount)<0).reduce((a,t)=>a+Number(t.amount),0);cards.innerHTML=`<button class="card cashbox-filter${cashboxFilter==='owed'?' active':''}" onclick="setCashboxFilter('owed')"><div class="muted">عليكم</div><div class="metric" style="color:var(--red)">${money(payments)}</div></button><button class="card cashbox-filter${cashboxFilter==='due'?' active':''}" onclick="setCashboxFilter('due')"><div class="muted">لكم</div><div class="metric" style="color:var(--green)">${money(receipts)}</div></button><button class="card cashbox-filter${cashboxFilter==='balance'?' active':''}" onclick="setCashboxFilter('balance')"><div class="muted">الباقي</div><div class="metric">${money(total)}</div></button><div class="card"><div class="muted">صرف العملات لكم</div><div class="metric" style="color:var(--green)">${money(fxGain)}</div></div><div class="card"><div class="muted">صرف العملات عليكم</div><div class="metric" style="color:var(--red)">${money(fxLoss)}</div></div><div class="card"><div class="muted">الناتج الإجمالي لصرف العملات</div><div class="metric">${money(fxGain-fxLoss)}</div></div>`;cbEl('cashboxCount').textContent=cbScopeBoxes().length;rows.innerHTML=cbScopeBoxes().map(b=>`<article class="cashbox-item cashbox-clickable" role="button" tabindex="0" aria-label="فتح ${b.name}" onclick="openCashboxDetail(${b.id})" onkeydown="if(event.key==='Enter'||event.key===' '){event.preventDefault();openCashboxDetail(${b.id})}"><div class="cashbox-item-top"><strong>🏦 ${b.name}</strong><span class="cashbox-item-balance">${money(cashboxBalance(b.id))}</span></div>${outerCurrencyHtml(b)}<div class="cashbox-item-actions"><button onclick="event.stopPropagation();cashboxScopedOperation('تحويل خارجي',${b.id})">تحويل</button><button onclick="event.stopPropagation();cashboxScopedOperation('ترحيل',${b.id})">ترحيل</button><button onclick="event.stopPropagation();cashboxScopedOperation('توريد',${b.id})">توريد</button><button onclick="event.stopPropagation();cashboxScopedOperation('حوالة',${b.id})">حوالة</button><button onclick="event.stopPropagation();cashboxScopedOperation('تعديل',${b.id})">تعديل</button></div></article>`).join('')||'<div class="panel">لا توجد صناديق. اضغط صندوق جديد للبدء.</div>';let sel=cashScope==='main'?document.getElementById('cashFilter'):null;if(sel){let old=sel.value;sel.innerHTML='<option value="0">كل الصناديق</option>'+mainCashboxes().map(b=>`<option value="${b.id}">${b.name}</option>`).join('');sel.value=old}}
let cashScope='main';
function cbScopeOf(b){return (b&&b.scope)||'main'}
function mainCashboxes(){return (db.cashboxes||[]).filter(b=>cbScopeOf(b)==='main')}
function cbScopeBoxes(){return (db.cashboxes||[]).filter(b=>cbScopeOf(b)===cashScope)}
function cbEl(id){return document.getElementById(cashScope==='south'?id+'S':id)}
let activeCashboxId=null;
function showCashboxList(){activeCashboxId=null;document.body.classList.add('cashboxes-active');document.body.classList.remove('cashbox-detail-active');cbEl('cashboxDetailView').hidden=true;cbEl('cashboxListView').hidden=false}
function openLedgerInvoice(id){const s=db.sales.find(x=>x.id===id);if(s)printSale(s);else toast('الفاتورة غير موجودة')}
function openCashboxDetail(id){let b=db.cashboxes.find(x=>x.id==id);if(!b)return;activeCashboxId=id;setCtx(cbScopeOf(b));document.body.classList.add('cashboxes-active','cashbox-detail-active');cbEl('cashboxListView').hidden=true;cbEl('cashboxDetailView').hidden=false;cbEl('cashboxDetailTitle').textContent=b.name;cbEl('cashboxDetailName').textContent='🏦 '+b.name;let currencies=db.currencies?.length?db.currencies:[{name:db.settings.currency||'ريال يمني'}],base=boxBase(id)||currencies[0].name;const boxMoves=db.cash.filter(t=>t.boxId==id);
 const sideOf=vals=>({pos:vals.filter(v=>v>0).reduce((x,v)=>x+v,0),neg:-vals.filter(v=>v<0).reduce((x,v)=>x+v,0)});
 const signedLabel=(bal,fmt)=>bal>0?'لكم '+fmt(bal):bal<0?'عليكم '+fmt(-bal):'0';
 let netBase=0;
 const stripHtml=currencies.map(c=>{
  const isBase=c.name===base;let vals,bal,fmt;
  if(isBase){vals=boxMoves.filter(t=>t.units===undefined&&(t.currency||base)===base).map(t=>Number(t.amount||0));bal=Number(b.opening||0)+vals.reduce((x,v)=>x+v,0);fmt=money;netBase+=bal}
  else{vals=boxMoves.filter(t=>t.currency===c.name&&t.units!==undefined).map(t=>Number(t.units||0));bal=vals.reduce((x,v)=>x+v,0);fmt=fmtUnits;netBase+=bal*currencyLotsFor(id,c.name).rate}
  const sd=sideOf(vals);
  return `<div class="cashbox-currency">${c.name}<b>${signedLabel(bal,fmt)}</b><small>لكم: ${fmt(sd.pos)} · عليكم: ${fmt(sd.neg)}</small></div>`;
 }).join('');
 const netCell=`<div class="cashbox-currency">الناتج لجميع العملات<b>${money(Math.abs(netBase))}</b><small>${netBase>0?'لكم':netBase<0?'عليكم':'متعادل'}</small></div>`;
 const fxMoves=boxMoves.filter(t=>String(t.type||'').startsWith('فارق صرف'));const fxGainBox=fxMoves.filter(t=>Number(t.amount)>0).reduce((a,t)=>a+Number(t.amount),0),fxLossBox=-fxMoves.filter(t=>Number(t.amount)<0).reduce((a,t)=>a+Number(t.amount),0);const fxCell=`<div class="cashbox-currency">فوارق الصرف<b>${money(fxGainBox-fxLossBox)}</b><small>لكم: ${money(fxGainBox)} · عليكم: ${money(fxLossBox)}</small></div>`;cbEl('cashboxCurrencyGrid').innerHTML=stripHtml+fxCell+netCell;renderLedgerCards(b,id)}


let cashOp=null;
const CASH_OP_TITLES={transfer:'سند ترحيل إلى صندوق آخر',exchange:'سند صرف العملة (بيع وشراء)',remit:'سند إرسال واستلام حوالة داخلية'};
const fmtN=n=>Number(n||0).toLocaleString('ar-YE',{maximumFractionDigits:4});
function cashOpSelectBoxes(excludeId,selectedId){return db.cashboxes.filter(b=>String(b.id)!==String(excludeId)&&cbScopeOf(b)===cbScopeOf(db.cashboxes.find(x=>String(x.id)===String(excludeId)))).map(b=>`<option value="${b.id}" ${String(b.id)===String(selectedId)?'selected':''}>${escapeHtml(b.name)}</option>`).join('')}
function openCashOp(kind,boxId){
 const box=db.cashboxes.find(b=>String(b.id)===String(boxId));if(!box)return toast('افتح الصندوق أولاً');
 const fx=foreignCurrencies();
 cashOp={kind,boxId:box.id,date:new Date().toISOString().slice(0,10),toBoxId:db.cashboxes.find(b=>String(b.id)!==String(box.id)&&cbScopeOf(b)===cbScopeOf(box))?.id,mode:'sell',cur:fx[0]?.name||'',amount:'',rate:fx[0]?String(fx[0].rate):'',fee:'',direction:'send',accountId:'',sender:'',receiver:'',ref:'',dest:'',rows:{}};
 renderCashOp();document.getElementById('cashOpModal').classList.add('show');
}
function closeCashOp(){cashOp=null;document.getElementById('cashOpModal').classList.remove('show')}
function cashOpSet(k,v){if(!cashOp)return;cashOp[k]=v;updateCashOpSummary()}
function cashOpPick(k,v){if(!cashOp)return;cashOp[k]=v;if(k==='cur'){const c=(db.currencies||[]).find(x=>x.name===v);cashOp.rate=c?String(c.rate):''}renderCashOp()}
function cashOpSetRow(cur,k,v){if(!cashOp)return;cashOp.rows=cashOp.rows||{};cashOp.rows[cur]=cashOp.rows[cur]||{};cashOp.rows[cur][k]=v;updateCashOpSummary()}
function cashOpRows(){return (db.currencies||[]).map(c=>{const r=(cashOp.rows||{})[c.name]||{};return {name:c.name,base:c.name===db.settings.currency,amount:Number(r.amount)||0,rate:c.name===db.settings.currency?1:(Number(r.rate)||Number(c.rate)||1)}}).filter(r=>r.amount>0)}
function updateCashOpSummary(){const el=document.getElementById('cashOpSummary');if(el)el.innerHTML=cashOpSummaryHtml()}
function cashOpSummaryHtml(){
 const st=cashOp;if(!st)return '';
 if(st.kind==='transfer'){const rows=cashOpRows();return (rows.length?rows.map(r=>`<div>ترحيل: <b>${fmtN(r.amount)} ${escapeHtml(r.name)}</b></div>`).join(''):'')+`<div>العمولة: <b>${money(Number(st.fee)||0)}</b></div>`}
 if(st.kind==='exchange'){const amt=Number(st.amount)||0,rate=Number(st.rate)||0;if(st.mode==='sell')return `<div>عليكم – صرف (مباع): <b>${fmtN(amt)} ${escapeHtml(st.cur)}</b></div><div>لكم – إضافة (مستلم من البيع): <b>${money(amt*rate)}</b></div>`;return `<div>عليكم – صرف: <b>${money(amt*rate)}</b></div><div>لكم – إضافة (عملة مشتراة): <b>${fmtN(amt)} ${escapeHtml(st.cur)}</b></div>`}
 const rows=cashOpRows(),total=rows.reduce((a,r)=>a+r.amount*r.rate,0),fee=Number(st.fee)||0;
 return `<div>إجمالي الحوالة: <b>${money(total)}</b></div><div>ناتج الصرف + العمولة: <b>${money(total+fee)}</b></div>`;
}
function renderCashOp(){
 const st=cashOp;if(!st)return;const box=db.cashboxes.find(b=>String(b.id)===String(st.boxId));if(!box)return;
 const base=db.settings.currency,dlg=document.getElementById('cashOpDialog');
 const rowsHtml=(showRate)=>(db.currencies||[]).map(c=>{const isBase=c.name===base,r=(st.rows||{})[c.name]||{},bal=boxCurrencyBalance(box.id,c.name),nm=escapeHtml(c.name);return `<div class="cashop-row"><div><b>${nm}</b><small>الرصيد: ${fmtN(bal)}</small></div><input type="number" min="0" step="0.01" data-cur="${nm}" value="${r.amount??''}" placeholder="المبلغ" oninput="cashOpSetRow(this.dataset.cur,'amount',this.value)">${showRate&&!isBase?`<input type="number" min="0" step="0.0001" data-cur="${nm}" value="${r.rate??c.rate}" placeholder="سعر البيع" oninput="cashOpSetRow(this.dataset.cur,'rate',this.value)">`:'<span class="muted">—</span>'}</div>`}).join('');
 const head=`<div class="cashop-head"><strong>${CASH_OP_TITLES[st.kind]}</strong><button class="secondary small" onclick="closeCashOp()">✕</button></div>`;
 const dateField=`<div class="field"><label>التاريخ</label><input type="date" value="${st.date}" onchange="cashOpSet('date',this.value)"></div>`;
 const boxField=`<div class="field"><label>من صندوق</label><input value="${escapeHtml(box.name)}" readonly></div>`;
 const feeField=`<div class="field" style="margin-top:10px"><label>مبلغ العمولة (${escapeHtml(base)})</label><input type="number" min="0" step="0.01" value="${st.fee}" oninput="cashOpSet('fee',this.value)"></div>`;
 const sum=`<div id="cashOpSummary" class="cashop-sum">${cashOpSummaryHtml()}</div>`;
 let body='';
 if(st.kind==='transfer'){
  body=`<div class="grid2">${dateField}${boxField}</div><div class="field" style="margin-top:8px"><label>إلى صندوق</label><select onchange="cashOpPick('toBoxId',this.value)">${cashOpSelectBoxes(box.id,st.toBoxId)}</select></div><div class="cashop-head-row"><span>العملة</span><span>المبلغ</span><span></span></div>${rowsHtml(false)}${feeField}${sum}`;
 } else if(st.kind==='exchange'){
  const opts=foreignCurrencies().map(c=>`<option value="${escapeHtml(c.name)}" ${c.name===st.cur?'selected':''}>${escapeHtml(c.name)}</option>`).join('');
  body=`<div class="cashop-chips"><button class="${st.mode==='buy'?'':'secondary'}" onclick="cashOpPick('mode','buy')">شراء عملة (سعر الشراء)</button><button class="${st.mode==='sell'?'':'secondary'}" onclick="cashOpPick('mode','sell')">بيع عملة (سعر البيع)</button></div>
<div class="grid2">${dateField}${boxField}</div><div class="field" style="margin-top:8px"><label>العملة</label><select onchange="cashOpPick('cur',this.value)">${opts}</select></div>
<div class="grid2" style="margin-top:8px"><div class="field"><label>الكمية (وحدات العملة)</label><input type="number" min="0" step="0.01" value="${st.amount}" oninput="cashOpSet('amount',this.value)"></div><div class="field"><label>${st.mode==='buy'?'سعر الشراء':'سعر البيع'} (${escapeHtml(base)})</label><input type="number" min="0" step="0.0001" value="${st.rate}" oninput="cashOpSet('rate',this.value)"></div></div>${sum}`;
 } else {
  const accOpts=`<option value="">اختر الحساب</option>`+db.customers.map(c=>`<option value="customers:${c.id}" ${st.accountId===`customers:${c.id}`?'selected':''}>👥 ${escapeHtml(c.name)}</option>`).join('')+db.suppliers.map(c=>`<option value="suppliers:${c.id}" ${st.accountId===`suppliers:${c.id}`?'selected':''}>🏭 ${escapeHtml(c.name)}</option>`).join('');
  body=`<div class="cashop-chips"><button class="${st.direction==='send'?'':'secondary'}" onclick="cashOpPick('direction','send')">إرسال للحساب</button><button class="${st.direction==='receive'?'':'secondary'}" onclick="cashOpPick('direction','receive')">استلام من الحساب</button></div>
<div class="grid2">${dateField}<div class="field"><label>الحساب</label><select onchange="cashOpPick('accountId',this.value)">${accOpts}</select></div></div>
<div class="grid2" style="margin-top:8px"><div class="field"><label>اسم المرسل</label><input value="${escapeHtml(st.sender)}" oninput="cashOpSet('sender',this.value)"></div><div class="field"><label>اسم المستلم</label><input value="${escapeHtml(st.receiver)}" oninput="cashOpSet('receiver',this.value)"></div></div>
<div class="grid2" style="margin-top:8px"><div class="field"><label>رقم الحوالة</label><input value="${escapeHtml(st.ref)}" oninput="cashOpSet('ref',this.value)"></div><div class="field"><label>جهة الحوالة</label><input value="${escapeHtml(st.dest)}" oninput="cashOpSet('dest',this.value)"></div></div>
<div class="cashop-head-row"><span>العملة</span><span>المبلغ</span><span>سعر البيع</span></div>${rowsHtml(true)}${feeField}${sum}`;
 }
 const foot=`<div class="foot"><button class="secondary" onclick="closeCashOp()">إلغاء</button><button class="green" onclick="saveCashOp()">حفظ</button></div>`;
 dlg.innerHTML=head+`<div class="cashop-body">${body}</div>`+foot;
}
function findCashAccount(v){const [k,id]=String(v||'').split(':');const list=k==='customers'?db.customers:k==='suppliers'?db.suppliers:null;return list?list.find(x=>String(x.id)===id):null}
function saveCashOp(){
 const st=cashOp;if(!st)return;const box=db.cashboxes.find(b=>String(b.id)===String(st.boxId));if(!box)return toast('الصندوق غير موجود');
 const when=date();
 if(st.kind==='transfer')return saveCashTransfer(box,when);
 if(st.kind==='exchange')return saveCashExchange(box,when);
 return saveCashRemit(box,when);
}
function saveCashTransfer(box,when){
 const base=db.settings.currency,to=db.cashboxes.find(b=>String(b.id)===String(cashOp.toBoxId));
 if(!to||to.id===box.id)return toast('اختر صندوقاً آخر');
 const rows=cashOpRows();if(!rows.length)return toast('أدخل مبلغ الترحيل');
 const fee=Number(cashOp.fee)||0;if(fee<0)return toast('تحقق من العمولة');
 const baseRow=rows.find(r=>r.base);
 if((baseRow?baseRow.amount:0)+fee>boxCurrencyBalance(box.id,base))return toast('رصيد الصندوق بعملة التطبيق غير كافٍ');
 for(const r of rows.filter(r=>!r.base)){if(r.amount>currencyLotsFor(box.id,r.name).units+1e-9)return toast('رصيد '+r.name+' غير كافٍ')}
 rows.forEach(r=>{
  if(r.base){db.cash.push({date:when,type:'ترحيل صادر',ref:'إلى '+to.name,amount:-r.amount,boxId:box.id});db.cash.push({date:when,type:'ترحيل وارد',ref:'من '+box.name,amount:r.amount,boxId:to.id});return}
  const lot=currencyLotsFor(box.id,r.name),costOut=lot.units>0?lot.cost*(r.amount/lot.units):0;
  db.cash.push({date:when,type:'ترحيل عملة صادر',ref:'إلى '+to.name,currency:r.name,units:-r.amount,amount:-costOut,cost:costOut,boxId:box.id});
  db.cash.push({date:when,type:'ترحيل عملة وارد',ref:'من '+box.name,currency:r.name,units:r.amount,amount:costOut,cost:costOut,boxId:to.id});
 });
 if(fee>0)db.cash.push({date:when,type:'عمولة ترحيل',ref:'إلى '+to.name,currency:base,amount:-fee,boxId:box.id});
 finishCashOp('تم تسجيل الترحيل');
}
function saveCashExchange(box,when){
 const base=db.settings.currency,cur=cashOp.cur,amt=Number(cashOp.amount)||0,rate=Number(cashOp.rate)||0;
 if(!cur||cur===base)return toast('اختر العملة الأجنبية');
 if(!(amt>0)||!(rate>0))return toast('أدخل الكمية وسعر الصرف');
 const lot=currencyLotsFor(box.id,cur);
 if(cashOp.mode==='sell'){
  if(amt>lot.units+1e-9)return toast('رصيد '+cur+' في الصندوق غير كافٍ');
  const costOut=lot.units>0?lot.cost*(amt/lot.units):0,gain=Math.round((amt*rate-costOut)*100)/100;
  db.cash.push({date:when,type:'صرف عملة (بيع)',ref:cur+' × '+rate,currency:cur,units:-amt,amount:-costOut,cost:costOut,boxId:box.id});
  db.cash.push({date:when,type:'استلام بيع عملة',ref:cur+' × '+rate,amount:costOut,boxId:box.id});
  if(gain!==0)db.cash.push({date:when,type:gain>0?'فارق صرف لكم':'فارق صرف عليكم',ref:'صرف '+cur,currency:base,amount:gain,boxId:box.id,fxCurrency:cur});
 } else {
  const paid=amt*rate;
  if(paid>boxCurrencyBalance(box.id,base))return toast('رصيد الصندوق بعملة التطبيق غير كافٍ');
  db.cash.push({date:when,type:'صرف عملة (شراء)',ref:cur+' × '+rate,amount:-paid,boxId:box.id});
  db.cash.push({date:when,type:'شراء عملة',ref:cur+' × '+rate,currency:cur,units:amt,amount:paid,cost:paid,boxId:box.id});
 }
 finishCashOp('تم تسجيل صرف العملة');
}
function saveCashRemit(box,when){
 const base=db.settings.currency,rows=cashOpRows();if(!rows.length)return toast('أدخل مبلغ الحوالة');
 const acc=findCashAccount(cashOp.accountId);if(!acc)return toast('اختر الحساب');
 const fee=Number(cashOp.fee)||0,send=cashOp.direction!=='receive';
 const total=rows.reduce((a,r)=>a+r.amount*r.rate,0);
 if(send){
  if(rows.filter(r=>r.base).reduce((a,r)=>a+r.amount,0)+fee>boxCurrencyBalance(box.id,base))return toast('رصيد الصندوق بعملة التطبيق غير كافٍ');
  for(const r of rows.filter(r=>!r.base)){if(r.amount>currencyLotsFor(box.id,r.name).units+1e-9)return toast('رصيد '+r.name+' غير كافٍ')}
 }
 const ref=(cashOp.ref?' - حوالة '+cashOp.ref:'')+(cashOp.dest?' - '+cashOp.dest:'');
 rows.forEach(r=>{
  if(r.base){db.cash.push({date:when,type:send?'حوالة صادرة':'حوالة واردة',ref:acc.name+ref,currency:base,amount:send?-r.amount:r.amount,boxId:box.id});return}
  const v=r.amount*r.rate;
  if(send){
   const lot=currencyLotsFor(box.id,r.name),costOut=lot.units>0?lot.cost*(r.amount/lot.units):0,g=Math.round((v-costOut)*100)/100;
   db.cash.push({date:when,type:'حوالة صادرة بعملة',ref:acc.name+ref,currency:r.name,units:-r.amount,amount:-v,cost:costOut,boxId:box.id});
   if(g!==0)db.cash.push({date:when,type:g>0?'فارق صرف لكم':'فارق صرف عليكم',ref:acc.name,currency:base,amount:g,boxId:box.id,fxCurrency:r.name});
  } else {
   db.cash.push({date:when,type:'حوالة واردة بعملة',ref:acc.name+ref,currency:r.name,units:r.amount,amount:v,cost:v,boxId:box.id});
  }
 });
 if(fee>0)db.cash.push({date:when,type:'عمولة حوالة',ref:acc.name,currency:base,amount:-fee,boxId:box.id});
 acc.balance=Number(acc.balance||0)-total;
 acc.transactions=acc.transactions||[];
 acc.transactions.push({date:when,type:'حوالة',note:(send?'إرسال':'استلام')+' حوالة'+(cashOp.ref?' - رقم '+cashOp.ref:''),debit:0,credit:total,balance:acc.balance});
 finishCashOp('تم تسجيل الحوالة');
}
function finishCashOp(msg){const id=cashOp?.boxId;closeCashOp();persist();if(id!=null&&activeCashboxId)openCashboxDetail(activeCashboxId);toast(msg)}
// ===== نوافذ الإدخال: ترحيل بين الصناديق / صرف العملة / حوالة للحسابات =====
let cbOpBoxId=null;
function todayKey(){return new Date().toISOString().slice(0,10)}
function curRows(){return [{name:cbBase(),base:true,rate:1},...foreignCurrencies().map(c=>({name:c.name,base:false,rate:Number(c.rate)||1}))]}
function baseCashOf(id){const b=db.cashboxes.find(x=>x.id==id);return Number(b?.opening||0)+db.cash.filter(t=>t.boxId==id&&t.units===undefined).reduce((a,t)=>a+Number(t.amount||0),0)}
function unitsOf(id,cur){return db.cash.filter(t=>t.boxId==id&&t.currency===cur&&t.units!==undefined).reduce((a,t)=>a+Number(t.units||0),0)}
function fmtUnits(n){return Number(n||0).toLocaleString('ar-YE',{maximumFractionDigits:4})}
function boxCurrencyBalance(id,name){return name===boxBase(id)?baseCashOf(id):unitsOf(id,name)}
function balanceLabel(c,id){return c.base?money(baseCashOf(id)):fmtUnits(unitsOf(id,c.name))+' '+c.name}
function cbOpOpen(title,body,onSave){document.getElementById('cbOpDialog').innerHTML=`<div class="cbop-head"><strong>${title}</strong><button class="secondary small" onclick="closeCbOp()">✕</button></div>${body}<div class="foot"><button class="secondary" onclick="closeCbOp()">إلغاء</button><button class="green" id="cbOpSave">حفظ السند</button></div>`;document.getElementById('cbOpSave').onclick=onSave;document.getElementById('cbOpModal').classList.add('show')}
function closeCbOp(){document.getElementById('cbOpModal').classList.remove('show')}

// --- ترحيل بين الصناديق ---
function openTransferDialog(srcId){
 const src=db.cashboxes.find(b=>b.id==srcId);if(!src)return toast('افتح الصندوق أولاً');setCtx(cbScopeOf(src));
 const others=db.cashboxes.filter(b=>b.id!=srcId&&cbScopeOf(b)===cbScopeOf(src));if(!others.length)return toast('لا يوجد صندوق آخر للترحيل إليه');
 const cur=curRows();
 const rows=cur.map((c,i)=>`<tr><td><b>${c.name}</b><div class="muted">الرصيد: ${balanceLabel(c,srcId)}</div></td><td><input type="number" min="0" step="0.01" id="trAmt${i}" value="0"></td></tr>`).join('');
 cbOpOpen('سند ترحيل إلى صندوق آخر',`<div class="formgrid"><div class="field"><label>التاريخ</label><input type="date" id="trDate" value="${todayKey()}"></div><div class="field"><label>من صندوق</label><input value="${src.name}" readonly></div><div class="field" style="grid-column:1/-1"><label>إلى صندوق</label><select id="trTo">${others.map(b=>`<option value="${b.id}">${b.name}</option>`).join('')}</select></div></div><div class="tablewrap"><table><thead><tr><th>العملة</th><th>المبلغ المرحّل</th></tr></thead><tbody>${rows}</tbody></table></div>`,()=>saveTransfer(srcId,cur));
}
function saveTransfer(srcId,cur){
 const dstId=Number(val('trTo')),d=val('trDate')||todayKey(),src=db.cashboxes.find(b=>b.id==srcId),dst=db.cashboxes.find(b=>b.id===dstId);
 if(!dst||dstId===Number(srcId))return toast('اختر صندوقاً مختلفاً');
 const moves=cur.map((c,i)=>({c,a:Number(document.getElementById('trAmt'+i)?.value||0)})).filter(x=>x.a>0);
 if(!moves.length)return toast('أدخل مبلغاً واحداً على الأقل');
 for(const m of moves){const avail=m.c.base?baseCashOf(srcId):unitsOf(srcId,m.c.name);if(m.a>avail+1e-9)return toast('الرصيد غير كافٍ: '+m.c.name)}
 moves.forEach(({c,a})=>{
  if(c.base){db.cash.push({date:d,type:'ترحيل صادر',ref:'إلى '+dst.name,currency:c.name,amount:-a,boxId:Number(srcId)},{date:d,type:'ترحيل وارد',ref:'من '+src.name,currency:c.name,amount:a,boxId:dstId})}
  else{const lot=currencyLotsFor(srcId,c.name),cost=lot.rate*a;db.cash.push({date:d,type:'ترحيل صادر',ref:'إلى '+dst.name,currency:c.name,units:-a,cost,amount:-cost,boxId:Number(srcId)},{date:d,type:'ترحيل وارد',ref:'من '+src.name,currency:c.name,units:a,cost,amount:cost,boxId:dstId})}
 });
 closeCbOp();persist();toast('تم تسجيل الترحيل بين الصندوقين');
}

// --- صرف العملة: بيع وشراء ---
function openExchangeDialog(boxId){
 setCtx(boxScope(boxId));const fx=foreignCurrencies();if(!fx.length)return toast('أضف عملة أجنبية من الإعدادات أولاً');
 cbOpBoxId=boxId;
 cbOpOpen('سند صرف العملة (بيع وشراء)',`<div class="cbop-mode-row"><label><input type="radio" name="fxMode" value="sell" checked onchange="fxModeChanged()"> 💱 بيع عملة (سعر البيع)</label><label><input type="radio" name="fxMode" value="buy" onchange="fxModeChanged()"> 💚 شراء عملة (سعر الشراء)</label></div>
 <div class="formgrid"><div class="field"><label>التاريخ</label><input type="date" id="fxDate" value="${todayKey()}"></div><div class="field"><label>العملة الأجنبية</label><select id="fxCur" onchange="fxCurChanged()">${fx.map(c=>`<option value="${c.name}" data-rate="${c.rate}">${c.name}</option>`).join('')}</select></div><div class="field"><label id="fxAmtLabel">المبلغ المباع (وحدات العملة)</label><input type="number" id="fxAmt" min="0" step="0.01" value="0" oninput="fxPreview()"></div><div class="field"><label id="fxRateLabel">سعر البيع (بعملة التطبيق)</label><input type="number" id="fxRateIn" min="0" step="0.0001" value="" placeholder="اكتب السعر" oninput="fxPreview()"></div></div>
 <div class="cbop-preview" id="fxPreviewBox"></div>`,()=>saveExchange(boxId));
 fxPreview();
}
function fxModeChanged(){const sell=document.querySelector('input[name=fxMode]:checked').value==='sell';document.getElementById('fxAmtLabel').textContent=sell?'المبلغ المباع (وحدات العملة)':'المبلغ المدفوع (بعملة التطبيق)';document.getElementById('fxRateLabel').textContent=sell?'سعر البيع (بعملة التطبيق)':'سعر الشراء (بعملة التطبيق لكل وحدة)';fxPreview()}
function fxCurChanged(){const o=document.querySelector('#fxCur option:checked');document.getElementById('fxRateIn').value='';fxPreview()}
function fxPreview(){
 const box=document.getElementById('fxPreviewBox');if(!box)return;
 const sell=document.querySelector('input[name=fxMode]:checked')?.value==='sell',cur=val('fxCur'),a=num('fxAmt'),r=num('fxRateIn');
 if(sell){const lot=currencyLotsFor(cbOpBoxId,cur),cost=lot.rate*Math.min(a,lot.units),received=a*r,gain=received-cost;
  box.innerHTML=`<div class="out">عليكم – صرف (مباع): −${fmtUnits(a)} ${cur} &nbsp;(الرصيد: ${fmtUnits(lot.units)})</div><div class="in">لكم – إضافة (مستلم من البيع): +${money(received)}</div><div class="info">تكلفة الكاشير: ${money(cost)} — فارق الصرف: ${gain>=0?'لكم':'عليكم'} ${money(Math.abs(gain))}</div>`}
 else{const u=r>0?a/r:0;box.innerHTML=`<div class="out">عليكم – دفع من الصندوق: −${money(a)} &nbsp;(رصيد النقد: ${money(baseCashOf(cbOpBoxId))})</div><div class="in">لكم – إضافة عملة: +${fmtUnits(u)} ${cur}</div>`}
}
function saveExchange(boxId){
 const sell=document.querySelector('input[name=fxMode]:checked').value==='sell',cur=val('fxCur'),a=num('fxAmt'),r=num('fxRateIn'),d=val('fxDate')||todayKey(),base=cbBase();
 if(!(a>0)||!(r>0))return toast('أدخل المبلغ وسعر الصرف');
 if(sell){
  const lot=currencyLotsFor(boxId,cur);if(a>lot.units+1e-9)return toast('رصيد '+cur+' في الصندوق غير كافٍ');
  const cost=lot.rate*a,received=a*r,gain=Math.round((received-cost)*100)/100;
  db.cash.push({date:d,type:'بيع عملة',ref:cur+' × '+r,currency:cur,units:-a,cost,amount:-received,boxId:Number(boxId)});
  db.cash.push({date:d,type:'بيع عملة – مستلم',ref:cur+' × '+r,currency:base,amount:received,boxId:Number(boxId)});
  if(gain!==0)db.cash.push({date:d,type:gain>0?'فارق صرف لكم':'فارق صرف عليكم',ref:cur,currency:base,amount:gain,boxId:Number(boxId),fxCurrency:cur});
 }else{
  if(a>baseCashOf(boxId)+1e-9)return toast('رصيد النقد في الصندوق غير كافٍ');
  db.cash.push({date:d,type:'شراء عملة – مدفوع',ref:cur+' × '+r,currency:base,amount:-a,boxId:Number(boxId)});
  db.cash.push({date:d,type:'شراء عملة – مستلم',ref:cur+' × '+r,currency:cur,units:a/r,cost:a,amount:a,boxId:Number(boxId)});
 }
 closeCbOp();persist();toast('تم حفظ سند الصرف');
}

// --- حوالة داخلية للحسابات ---
function accountOptions(){return [...db.customers.map(c=>({key:'c:'+c.id,name:c.name,kind:'customer'})),...db.suppliers.map(s=>({key:'s:'+s.id,name:s.name,kind:'supplier'}))]}
function openHawalaDialog(boxId){
 setCtx(boxScope(boxId));const accts=accountOptions();if(!accts.length)return toast('أضف حساباً للعملاء أو الموردين أولاً');
 cbOpBoxId=boxId;const cur=curRows();
 const rows=cur.map((c,i)=>`<tr><td><b>${c.name}</b><div class="muted">الرصيد: ${balanceLabel(c,boxId)}</div></td><td><input type="number" min="0" step="0.01" id="hwAmt${i}" value="0" oninput="hawalaTotal()"></td><td>${c.base?'1':`<input type="number" min="0" step="0.0001" id="hwRate${i}" value="" placeholder="اكتب السعر" oninput="hawalaTotal()">`}</td></tr>`).join('');
 cbOpOpen('سند إرسال واستلام حوالة داخلية',`<div class="cbop-mode-row"><label><input type="radio" name="hwDir" value="in" checked onchange="hawalaTotal()"> 📥 إرسال (يدخل النقد إلى الصندوق)</label><label><input type="radio" name="hwDir" value="out" onchange="hawalaTotal()"> 📤 استلام (يخرج النقد من الصندوق)</label></div>
 <div class="formgrid"><div class="field"><label>التاريخ</label><input type="date" id="hwDate" value="${todayKey()}"></div><div class="field"><label>الحساب</label><select id="hwAcct">${accts.map(a=>`<option value="${a.key}">${a.name} (${a.kind==='customer'?'عميل':'مورد'})</option>`).join('')}</select></div><div class="field"><label>اسم المرسل</label><input id="hwSender"></div><div class="field"><label>اسم المستلم</label><input id="hwReceiver"></div><div class="field"><label>رقم الحوالة</label><input id="hwRef"></div><div class="field"><label>جهة الحوالة</label><input id="hwAgent"></div></div>
 <div class="tablewrap"><table><thead><tr><th>العملة</th><th>المبلغ</th><th>سعر الصرف</th></tr></thead><tbody>${rows}</tbody></table></div>
 <div class="formgrid"><div class="field"><label>مبلغ العمولة (بعملة التطبيق)</label><input type="number" id="hwFee" min="0" step="0.01" value="0" oninput="hawalaTotal()"></div><div class="field"><label>ناتج الصرف + العمولة</label><input id="hwTotal" readonly value="0"></div></div>`,()=>saveHawala(boxId,cur));
 hawalaTotal();
}
function hawalaTotal(){const cur=curRows();let v=Number(document.getElementById('hwFee')?.value||0);cur.forEach((c,i)=>{const a=Number(document.getElementById('hwAmt'+i)?.value||0),r=c.base?1:Number(document.getElementById('hwRate'+i)?.value||0);v+=a*r});const t=document.getElementById('hwTotal');if(t)t.value=money(v)}
function saveHawala(boxId,cur){
 const dir=document.querySelector('input[name=hwDir]:checked').value,key=val('hwAcct'),d=val('hwDate')||todayKey(),fee=num('hwFee'),base=cbBase();
 const [kind,id]=key.split(':');const acct=(kind==='c'?db.customers:db.suppliers).find(x=>String(x.id)===id);
 if(!acct)return toast('اختر الحساب');
 const lines=cur.map((c,i)=>({c,a:Number(document.getElementById('hwAmt'+i)?.value||0),r:c.base?1:Number(document.getElementById('hwRate'+i)?.value||0)})).filter(x=>x.a>0);
 if(!lines.length&&!(fee>0))return toast('أدخل مبلغاً');
 if(lines.some(x=>!x.c.base&&!(x.r>0)))return toast('أدخل سعر العملة يدوياً');
 if(dir==='out')for(const x of lines){const avail=x.c.base?baseCashOf(boxId):unitsOf(boxId,x.c.name);if(x.a>avail+1e-9)return toast('رصيد '+x.c.name+' غير كافٍ')}
 const ref=[val('hwRef').trim()&&'رقم '+val('hwRef').trim(),val('hwSender').trim()&&'من: '+val('hwSender').trim(),val('hwReceiver').trim()&&'إلى: '+val('hwReceiver').trim(),val('hwAgent').trim()&&'عبر: '+val('hwAgent').trim()].filter(Boolean).join(' - ')||'حوالة داخلية';
 const type=dir==='in'?'حوالة واردة':'حوالة صادرة';
 let value=0;
 lines.forEach(({c,a,r})=>{
  if(c.base){value+=a;db.cash.push({date:d,type,ref,currency:c.name,amount:dir==='in'?a:-a,boxId:Number(boxId)});return}
  const v=a*r;value+=v;
  if(dir==='in'){db.cash.push({date:d,type,ref,currency:c.name,units:a,cost:v,amount:v,boxId:Number(boxId)})}
  else{const lot=currencyLotsFor(boxId,c.name),cost=lot.rate*a;db.cash.push({date:d,type,ref,currency:c.name,units:-a,cost,amount:-cost,boxId:Number(boxId)})}
 });
 if(fee>0)db.cash.push({date:d,type:'عمولة حوالة',ref,currency:base,amount:fee,boxId:Number(boxId)});
 if(value>0){
  // العميل: الوارد يخفض رصيده والصادر يرفعه. المورد: العكس.
  const effect=(kind==='c'?1:-1)*(dir==='out'?1:-1)*(1);
  acct.balance=Number(acct.balance||0)+effect*value;
  acct.transactions=acct.transactions||[];
  acct.transactions.push({date:d,type:'حوالة',ref,note:ref,debit:effect>0?value:0,credit:effect<0?value:0,balance:acct.balance});
 }
 closeCbOp();persist();toast('تم تسجيل الحوالة');
}
// ===== فاتورة مرتجعة (من الكاشير أو من فواتير البيع) =====
function returnedQtyOf(invId,itemId){return (db.salesReturns||[]).filter(r=>r.invoiceId===invId).reduce((a,r)=>a+r.items.filter(i=>i.itemId===itemId).reduce((b,i)=>b+Number(i.qty||0),0),0)}
function openReturnDialog(preselect){
 const invs=db.sales.filter(x=>x.status!=='ملغاة').slice().reverse().slice(0,300);
 if(!invs.length)return toast('لا توجد فواتير بيع للإرجاع');
 const sel=preselect||invs[0].id;
 cbOpOpen('فاتورة مرتجعة',`<div class="formgrid"><div class="field"><label>التاريخ</label><input type="date" id="rtDate" value="${todayKey()}"></div><div class="field"><label>رقم الفاتورة الأصلية</label><select id="rtInv" onchange="rtRender()">${invs.map(x=>`<option value="${x.id}" ${x.id===sel?'selected':''}>${x.id} — ${x.customer} — ${money(x.total)}</option>`).join('')}</select></div><div class="field"><label>طريقة الرد</label><select id="rtMethod" onchange="rtSummary()"><option value="cash">نقداً من الصندوق (بعد خصم الدين)</option><option value="credit">إضافة إلى رصيد العميل</option></select></div><div class="field"><label>الصندوق الذي يُصرف منه</label><select id="rtBox">${mainCashboxes().map(b=>`<option value="${b.id}">${b.name}</option>`).join('')}</select></div></div><div class="tablewrap"><table><thead><tr><th>الصنف</th><th>المباع</th><th>مرتجع سابق</th><th>المتاح</th><th>سعر البيع</th><th>كمية الإرجاع</th></tr></thead><tbody id="rtRows"></tbody></table></div><div class="cbop-preview" id="rtSummary"></div>`,()=>saveSalesReturn());
 rtRender();
}
function rtRender(){const s=db.sales.find(x=>x.id===val('rtInv'));if(!s)return;document.getElementById('rtRows').innerHTML=s.items.map((x,n)=>{const prev=returnedQtyOf(s.id,x.itemId),avail=Math.max(0,Number(x.qty)-prev);return `<tr><td>${x.name}</td><td>${x.qty}</td><td>${prev}</td><td>${avail}</td><td>${money(x.price)}</td><td><input type="number" min="0" max="${avail}" step="1" id="rtQ${n}" value="0" oninput="rtSummary()" ${avail<=0?'disabled':''}></td></tr>`}).join('');rtSummary()}
function rtSummary(){const s=db.sales.find(x=>x.id===val('rtInv'));const box=document.getElementById('rtSummary');if(!s||!box)return;let total=0;s.items.forEach((x,n)=>{const avail=Math.max(0,Number(x.qty)-returnedQtyOf(s.id,x.itemId));const q=Math.min(Math.max(0,Number(document.getElementById('rtQ'+n)?.value||0)),avail);total+=q*x.price});const applied=Math.min(total,Math.max(0,Number(s.due||0))),cash=val('rtMethod')==='cash'?total-applied:0;box.innerHTML=`<div class="info">إجمالي المرتجع: ${money(total)} — يُخصم من دين الفاتورة: ${money(applied)}</div><div class="${cash>0?'out':'in'}">${val('rtMethod')==='cash'?'يُصرف نقداً للعميل: '+money(cash):'يُضاف إلى رصيد العميل: '+money(total)}</div>`}
function saveSalesReturn(){
 const s=db.sales.find(x=>x.id===val('rtInv'));if(!s||s.status==='ملغاة')return toast('الفاتورة غير صالحة');
 const lines=s.items.map((x,n)=>({x,q:Number(document.getElementById('rtQ'+n)?.value||0)})).filter(l=>l.q>0);
 if(!lines.length)return toast('أدخل كمية للإرجاع');
 for(const l of lines){const avail=Number(l.x.qty)-returnedQtyOf(s.id,l.x.itemId);if(l.q>avail+1e-9)return toast('الكمية تتجاوز المتاح للإرجاع: '+l.x.name)}
 const method=val('rtMethod'),boxId=Number(val('rtBox')),d=val('rtDate')||todayKey();
 const total=lines.reduce((a,l)=>a+l.q*l.x.price,0),cost=lines.reduce((a,l)=>a+l.q*l.x.cost,0);
 const applied=Math.min(total,Math.max(0,Number(s.due||0))),cashPart=method==='cash'?total-applied:0;
 if(cashPart>0&&cashPart>baseCashOf(boxId)+1e-9)return toast('رصيد الصندوق غير كافٍ لصرف المرتجع نقداً');
 db.salesReturns=db.salesReturns||[];
 const retId='RET-'+Date.now().toString().slice(-8);
 lines.forEach(({x,q})=>{
  const i=db.items.find(z=>z.id===x.itemId);
  if(i){i.stock=i.stock||{};i.stock[s.warehouse]=qty(i,s.warehouse)+q;addMove('مرتجع بيع',i.id,s.warehouse,q,0,retId+' - '+s.id)}
  (x.lotAllocations||[]).forEach(a=>{const lot=db.purchases.find(p=>p.id===a.purchaseId);if(lot)lot.remainingQty=Number(lot.remainingQty??0)+a.qty*q/(Number(x.qty)||1)});
 });
 const cust=db.customers.find(c=>c.id===s.customerId);
 if(cust){
  cust.balance=Number(cust.balance||0)-total;cust.transactions=cust.transactions||[];
  cust.transactions.push({date:d,type:'مرتجع مبيعات',ref:retId,note:'مرتجع من فاتورة '+s.id,debit:0,credit:total,balance:cust.balance});
  if(cashPart>0){cust.balance+=cashPart;cust.transactions.push({date:d,type:'صرف مرتجع نقداً',ref:retId,note:'من '+(db.cashboxes.find(b=>b.id===boxId)?.name||''),debit:cashPart,credit:0,balance:cust.balance})}
 }
 if(cashPart>0)db.cash.push({date:d,type:'مرتجع مبيعات',ref:retId+' - فاتورة '+s.id,amount:-cashPart,boxId});
 s.due=Math.max(0,Number(s.due||0)-applied);
 db.salesReturns.push({id:retId,date:d,invoiceId:s.id,customerId:s.customerId,customer:s.customer,warehouse:s.warehouse,items:lines.map(({x,q})=>({itemId:x.itemId,name:x.name,qty:q,price:x.price,cost:x.cost,total:q*x.price})),total,cost,method,applied,cashPart,boxId:cashPart>0?boxId:null});
 closeCbOp();persist();toast('تم حفظ الفاتورة المرتجعة '+retId);
}
function renderReturns(){const el=document.getElementById('returnRows');if(!el)return;el.innerHTML=(db.salesReturns||[]).slice().reverse().map(r=>`<tr><td>${r.id}</td><td>${r.date}</td><td>${r.invoiceId}</td><td>${r.customer}</td><td>${money(r.total)}</td><td>${r.method==='cash'?'نقداً':'رصيد العميل'}</td><td>${money(r.cashPart||0)}</td></tr>`).join('')||'<tr><td colspan="7">لا توجد مرتجعات</td></tr>'}
// ===== حسابات ثابتة في المصروفات: فوارق العملات + بضايع انتهت الصلاحية =====
function isoDay(d){const x=String(d||'');if(/^\d{4}-\d{2}-\d{2}/.test(x))return x.slice(0,10);const m=x.match(/^(\d{2})\/(\d{2})\/(\d{4})/);return m?m[3]+'-'+m[2]+'-'+m[1]:''}
function expLines(a,from='',to=''){
 let lines;
 if(a.fixed==='fx')lines=(db.cash||[]).filter(t=>String(t.type||'').startsWith('فارق صرف')).map(t=>({date:isoDay(t.date),label:Number(t.amount)>=0?'ربح صرف (لكم)':'خسارة صرف (عليكم)',amount:Number(t.amount||0),ref:t.ref||'',note:t.fxCurrency?'العملة: '+t.fxCurrency:''}));
 else if(a.fixed==='expired')lines=(db.expiryLosses||[]).map(l=>({date:l.date,label:'بضاعة منتهية الصلاحية',amount:Number(l.amount||0),ref:l.itemName+' - '+whName(l.wh),note:'كمية '+l.qty+' × '+Number(l.unitCost||0).toFixed(2)}));
 else lines=(db.operatingExpenses||[]).filter(e=>String(e.accountId)===String(a.id)).map(e=>({date:e.date,time:e.time||'',label:'مصروف تشغيلي',amount:Number(e.amount||0),ref:e.ref||'',note:e.note||e.beneficiary||''}));
 return lines.filter(l=>(!from||l.date>=from)&&(!to||l.date<=to));
}
function processExpiredLots(){
 const today=todayKey();let changed=false;
 (db.purchases||[]).forEach(p=>{
  if(!p.expiryDate||String(p.expiryDate)>=today)return;
  const left=Number(p.remainingQty??p.qty??0);if(left<=0)return;
  const i=db.items.find(z=>z.id===p.itemId);if(!i)return;
  const q=Math.min(left,qty(i,p.wh));if(q<=0)return;
  const unit=Number(p.cost||0),amount=Math.round(q*unit*100)/100;
  i.stock[p.wh]=qty(i,p.wh)-q;
  p.remainingQty=left-q;
  db.expiryLosses=db.expiryLosses||[];
  db.expiryLosses.push({id:'EXP-'+(p.id??Date.now())+'-'+Date.now().toString().slice(-6),date:isoDay(p.expiryDate),purchaseId:p.id,itemId:i.id,itemName:i.name,wh:p.wh,qty:q,unitCost:unit,amount,ref:p.ref||''});
  addMove('انتهاء صلاحية',i.id,p.wh,0,q,'بضاعة منتهية - '+(p.ref||''));
  changed=true;
 });
 if(changed)persist();
}
// ===== مرتجعات المشتريات (رد البضاعة للمورد) =====
function purchaseInvoices(){const m=new Map();(db.purchases||[]).forEach(p=>{if(!m.has(p.ref))m.set(p.ref,{ref:p.ref,date:p.date,lines:[]});m.get(p.ref).lines.push(p)});return [...m.values()].reverse()}
function purchaseDueLeft(ref){const lines=(db.purchases||[]).filter(p=>p.ref===ref);const due=Number(lines[0]?.dueAmount||0);const used=(db.purchaseReturns||[]).filter(r=>r.ref===ref).reduce((a,r)=>a+Number(r.applied||0),0);return Math.max(0,due-used)}
function openPurchaseReturnDialog(preselect){
 const invs=purchaseInvoices();
 if(!invs.length)return toast('لا توجد فواتير شراء للإرجاع');
 const sel=preselect||invs[0].ref;
 cbOpOpen('مرتجع مشتريات',`<div class="formgrid"><div class="field"><label>التاريخ</label><input type="date" id="prtDate" value="${todayKey()}"></div><div class="field"><label>فاتورة الشراء</label><select id="prtInv" onchange="prtRender()">${invs.map(x=>`<option value="${escapeHtml(x.ref)}" ${x.ref===sel?'selected':''}>${escapeHtml(x.ref)} — ${x.date||''}</option>`).join('')}</select></div><div class="field"><label>طريقة الاسترداد</label><select id="prtMethod" onchange="prtSummary()"><option value="cash">نقداً من المورد (بعد خصم الدين)</option><option value="credit">خصم كامل من رصيد المورد</option></select></div><div class="field"><label>الصندوق الذي يستلم النقد</label><select id="prtBox">${mainCashboxes().map(b=>`<option value="${b.id}">${b.name}</option>`).join('')}</select></div></div><div class="tablewrap"><table><thead><tr><th>الصنف</th><th>الكمية باليوم للإرجاع</th><th>التكلفة</th><th>كمية الإرجاع</th></tr></thead><tbody id="prtRows"></tbody></table></div><div class="cbop-preview" id="prtSummaryBox"></div>`,()=>savePurchaseReturn());
 prtRender();
}
function prtLines(){const inv=purchaseInvoices().find(x=>x.ref===val('prtInv'));return inv?inv.lines:[]}
function prtRender(){const lines=prtLines();const el=document.getElementById('prtRows');if(!el)return;el.innerHTML=lines.map((p,n)=>{const i=db.items.find(z=>z.id===p.itemId);const avail=Math.min(Number(p.remainingQty??p.qty??0),i?qty(i,p.wh):0);return `<tr><td>${i?escapeHtml(i.name):'—'}</td><td>${avail}</td><td>${money(p.cost)}</td><td><input type="number" min="0" max="${avail}" step="1" id="prtQ${n}" value="0" oninput="prtSummary()" ${avail<=0?'disabled':''}></td></tr>`}).join('');prtSummary()}
function prtSummary(){const box=document.getElementById('prtSummaryBox');if(!box)return;const lines=prtLines();const ref=val('prtInv');let total=0;lines.forEach((p,n)=>{const i=db.items.find(z=>z.id===p.itemId);const avail=Math.min(Number(p.remainingQty??p.qty??0),i?qty(i,p.wh):0);const q=Math.min(Math.max(0,Number(document.getElementById('prtQ'+n)?.value||0)),avail);total+=q*Number(p.cost||0)});const supId=lines[0]?.supplierId;const sup=db.suppliers.find(x=>x.id===supId);const debtCap=sup?Math.max(0,Number(sup.balance||0)):0;const dueLeft=purchaseDueLeft(ref);const applied=val('prtMethod')==='credit'?total:Math.min(total,dueLeft,debtCap);const cash=val('prtMethod')==='credit'?0:total-applied;box.innerHTML=`<div class="info">قيمة المرتجع: ${money(total)} — يُخصم من دين المورد: ${money(applied)}</div><div class="${cash>0?'in':'out'}">${cash>0?'يُسترد نقداً من المورد إلى الصندوق: '+money(cash):'لا يوجد استرداد نقدي'}</div>`}
function savePurchaseReturn(){
 const lines=prtLines();if(!lines.length)return toast('فاتورة غير صالحة');
 const sel=lines.map((p,n)=>({p,n,i:db.items.find(z=>z.id===p.itemId),q:Number(document.getElementById('prtQ'+n)?.value||0)})).filter(x=>x.q>0);
 if(!sel.length)return toast('أدخل كمية للإرجاع');
 for(const x of sel){const avail=Math.min(Number(x.p.remainingQty??x.p.qty??0),x.i?qty(x.i,x.p.wh):0);if(!x.i)return toast('الصنف غير موجود');if(x.q>avail+1e-9)return toast('الكمية تتجاوز المتاح للإرجاع: '+x.i.name)}
 const ref=val('prtInv'),method=val('prtMethod'),boxId=Number(val('prtBox')),d=val('prtDate')||todayKey();
 const total=sel.reduce((a,x)=>a+x.q*Number(x.p.cost||0),0);
 const supId=lines[0]?.supplierId,sup=db.suppliers.find(x=>x.id===supId);
 const debtCap=sup?Math.max(0,Number(sup.balance||0)):0,dueLeft=purchaseDueLeft(ref);
 const applied=method==='credit'?total:Math.min(total,dueLeft,debtCap),cashPart=method==='credit'?0:total-applied;
 if(cashPart>0&&!db.cashboxes.find(b=>b.id===boxId))return toast('اختر الصندوق الذي يستلم النقد');
 const retId='PRT-'+Date.now().toString().slice(-8);
 sel.forEach(({p,i,q})=>{p.remainingQty=Number(p.remainingQty??p.qty??0)-q;i.stock[p.wh]=qty(i,p.wh)-q;addMove('مرتجع شراء',i.id,p.wh,0,q,retId+' - '+ref)});
 if(sup){sup.balance=Number(sup.balance||0)-applied;sup.transactions=sup.transactions||[];sup.transactions.push({date:d,type:'مرتجع مشتريات',ref:retId,note:'من فاتورة '+ref,debit:applied,credit:0,balance:sup.balance})}
 if(cashPart>0)db.cash.push({date:d,type:'مرتجع مشتريات',ref:retId+' - '+ref,amount:cashPart,boxId});
 db.purchaseReturns=db.purchaseReturns||[];
 db.purchaseReturns.push({id:retId,date:d,ref,supplierId:supId||null,supplier:sup?.name||'—',items:sel.map(({p,i,q})=>({itemId:i.id,name:i.name,qty:q,cost:Number(p.cost||0),total:q*Number(p.cost||0)})),total,applied,cashPart,method,boxId:cashPart>0?boxId:null});
 closeCbOp();persist();toast('تم حفظ مرتجع المشتريات '+retId);
}
function renderPurchaseReturns(){const el=document.getElementById('purchaseReturnRows');if(!el)return;el.innerHTML=(db.purchaseReturns||[]).slice().reverse().map(r=>`<tr><td>${r.id}</td><td>${r.date}</td><td>${escapeHtml(r.ref)}</td><td>${escapeHtml(r.supplier||'—')}</td><td>${money(r.total)}</td><td>${money(r.applied||0)}</td><td>${money(r.cashPart||0)}</td></tr>`).join('')||'<tr><td colspan="7">لا توجد مرتجعات مشتريات</td></tr>'}
// ===== صفحتان مستقلتان في القائمة: حساب الفوارق للعملات + بضايع انتهت الصلاحية =====
let fixedFilters={fx:{from:'',to:''},expired:{from:'',to:''}};
function setFixedFilter(kind,which,v){fixedFilters[kind][which]=v;renderFixedAccountPages()}
function renderFixedAccountPages(){
 [['fx','fxAccountView'],['expired','expiredGoodsView']].forEach(([kind,elId])=>{
  const el=document.getElementById(elId);if(!el)return;
  const a=(db.expenseAccounts||[]).find(x=>x.fixed===kind);if(!a)return;
  const {from,to}=fixedFilters[kind];
  const rows=expLines(a,from,to).sort((x,y)=>String(x.date).localeCompare(String(y.date)));
  const total=rows.reduce((n,l)=>n+l.amount,0);
  const isFx=kind==='fx';
  const totalColor=isFx?(total>=0?'var(--green)':'var(--red)'):'var(--red)';
  const color=l=>isFx?(l.amount>=0?'var(--green)':'var(--red)'):'var(--red)';
  let running=0;
  el.innerHTML=`
  <div class="cards"><div class="card"><div class="metric" style="color:${totalColor}">${money(total)}</div></div><div class="card"><div class="muted">عدد العمليات</div><div class="metric">${rows.length}</div></div></div>
  <div class="row" style="margin:10px 0"><div class="field"><label>من تاريخ</label><input type="date" value="${from}" onchange="setFixedFilter('${kind}','from',this.value)"></div><div class="field"><label>إلى تاريخ</label><input type="date" value="${to}" onchange="setFixedFilter('${kind}','to',this.value)"></div></div>
  <div class="tablewrap"><table><thead><tr><th>النوع</th><th>المبلغ</th><th>التفصيل</th><th>الرصيد التراكمي</th><th>التاريخ</th></tr></thead><tbody>${rows.map(l=>{running+=l.amount;return `<tr><td>${l.label}</td><td style="color:${color(l)};font-weight:800">${money(l.amount)}</td><td>${escapeHtml(l.note||l.ref||'—')}${l.ref&&l.note?'<small> — '+escapeHtml(l.ref)+'</small>':''}</td><td>${money(running)}</td><td>${l.date||'—'}</td></tr>`}).join('')||'<tr><td colspan="5">لا توجد عمليات في هذه الفترة</td></tr>'}</tbody></table></div>`;
 });
}
// ===== حذف البضاعة من الايام مع حذف جميع البيانات =====
function takeWipeGoodsFlag(){try{const f=sessionStorage.getItem('yaface_wipe_goods')==='1';sessionStorage.removeItem('yaface_wipe_goods');return f}catch(e){return false}}
function wipeWarehouseGoods(d){d.items=[];d.itemGroups=[];d.movements=[];d.purchases=[];d.purchaseReturns=[];d.salesReturns=[];d.expiryLosses=[];(d.warehouses||[]).forEach(w=>{w.stock={}})}
// ===== أزرار التسديد السريعة في الرئيسية =====


function cashboxScopedOperation(kind,id=activeCashboxId){if(kind==='تعديل')return renameCashbox(Number(id));if(kind==='حوالة')return openHawalaChoice(id);if(kind==='تحويل خارجي')return openXfer(id);if(kind==='توريد')return openRemit('customer',id);if(kind==='ترحيل')return openTransferDialog(id);if(kind==='حوالة')return openHawalaDialog(id);if(kind==='صرف عملات')return openExchangeDialog(id);if(kind==='ترحيل'||kind==='حوالة'||kind==='صرف عملات'){return openCashOp(kind==='ترحيل'?'transfer':kind==='حوالة'?'remit':'exchange',id)}let box=db.cashboxes.find(b=>b.id==id);if(!box){let idInput=Number(prompt('اختر رقم الصندوق:\n'+mainCashboxes().map(b=>b.id+' - '+b.name).join('\n'),String(db.cashboxes[0]?.id||'')));box=db.cashboxes.find(b=>b.id===idInput)}if(!box)return toast('الصندوق غير موجود');if(kind==='ترحيل'||kind==='حوالة'){let targetId=Number(prompt('رقم الصندوق المستلم:\n'+db.cashboxes.filter(b=>b.id!==box.id&&cbScopeOf(b)===cbScopeOf(box)).map(b=>b.id+' - '+b.name).join('\n')));let target=db.cashboxes.find(b=>b.id===targetId&&b.id!==box.id&&cbScopeOf(b)===cbScopeOf(box));if(!target)return toast('اختر صندوقاً آخر صحيحاً');let amount=Number(prompt('المبلغ المراد '+kind+':','0')||0);if(!Number.isFinite(amount)||amount<=0)return toast('أدخل مبلغاً صحيحاً');if(amount>cashboxBalance(box.id))return toast('رصيد الصندوق غير كافٍ');let note=prompt('البيان:')||kind;db.cash.push({date:date(),type:kind+' صادر',ref:note+' إلى '+target.name,amount:-amount,boxId:box.id},{date:date(),type:kind+' وارد',ref:note+' من '+box.name,amount,boxId:target.id});persist();renderCashboxes();if(activeCashboxId)openCashboxDetail(activeCashboxId);toast('تم تسجيل '+kind+' بين الصندوقين');return}let kindCash=kind==='سند قبض'?'قبض':kind==='صرف عملات'?'صرف':'قبض';let amount=Number(prompt(kind==='سند قبض'?'مبلغ سند القبض:':'مبلغ العملية:','0')||0);if(!Number.isFinite(amount)||amount<=0)return toast('أدخل مبلغاً صحيحاً');if(kindCash==='صرف'&&amount>cashboxBalance(box.id))return toast('الرصيد في الصندوق غير كافٍ');let note=prompt('التفاصيل أو رقم السند:')||kind;db.cash.push({date:date(),type:kind,ref:note,amount:kindCash==='صرف'?-amount:amount,boxId:box.id});persist();renderCashboxes();if(activeCashboxId)openCashboxDetail(activeCashboxId);toast('تم تسجيل العملية في '+box.name)}
function printCashboxDetail(){let b=db.cashboxes.find(x=>x.id==activeCashboxId);if(!b)return;let w=window.open('','_blank');if(!w)return toast('اسمح بالنوافذ المنبثقة للطباعة');w.document.write(`<html dir="rtl"><meta charset="utf-8"><title>${b.name}</title><style>body{font-family:Tahoma;padding:20px}table{width:100%;border-collapse:collapse}td,th{border:1px solid #bbb;padding:8px;text-align:right}.cbv{border:1px solid #999;border-radius:8px;margin:8px 0;padding:8px;break-inside:avoid}.cbv-head{display:flex;justify-content:space-between;font-weight:700}.cbv-foot{display:flex;justify-content:space-between;margin-top:6px;font-weight:700}.cbv small{color:#555}</style><h2>${b.name}</h2><h3>الرصيد: ${money(cashboxBalance(b.id))}</h3>${cbEl('cashboxDetailRows').parentElement.outerHTML}<script>window.print()<\/script></html>`);w.document.close()}

function renameCashbox(id){let b=db.cashboxes.find(x=>x.id===id),name=prompt('اسم الصندوق:',b?.name||'');if(name?.trim()){b.name=name.trim();persist();renderCashboxes();if(activeCashboxId===id)openCashboxDetail(id)}}
let editingDayId=null;
function dayNameFromDate(k){return new Date(k+'T00:00:00').toLocaleDateString('ar-YE',{weekday:'long',day:'numeric',month:'long',year:'numeric'})}
function updateDayPreview(){const k=document.getElementById('dayDate').value;document.getElementById('dayPreview').value=k?dayNameFromDate(k):'—'}
let activeDayGroup=null;
function ensureDayGroups(){
 if(!Array.isArray(db.dayGroups))db.dayGroups=[];
 if(!db.dayGroups.length)db.dayGroups.push({id:'dg-general',name:'الأيام العامة',start:'',end:''});
 (db.warehouses||[]).forEach(w=>{if(!w.groupId)w.groupId=db.dayGroups[0].id});
}
function dayGroupRangeText(g){return (g.start?expenseDateLabel(g.start):'بداية مفتوحة')+' ← '+(g.end?expenseDateLabel(g.end):'نهاية مفتوحة')}
let editingDayGroupId=null;
function openDayGroupModal(id){
 ensureDayGroups();const g=id?db.dayGroups.find(x=>String(x.id)===String(id)):null;editingDayGroupId=g?String(g.id):null;
 document.getElementById('dgTitle').textContent=g?'تعديل مجموعة أيام':'إضافة مجموعة أيام';
 document.getElementById('dgName').value=g?.name||'';document.getElementById('dgStart').value=g?.start||'';document.getElementById('dgEnd').value=g?.end||'';
 document.getElementById('dgAccounts').innerHTML=(db.customers||[]).map(c=>`<label style="display:inline-block;margin:4px 8px 4px 0"><input type="checkbox" value="${c.id}"${g&&(g.accountIds||[]).some(a=>String(a)===String(c.id))?' checked':''}> ${escapeHtml(c.name)}</label>`).join('')||'لا توجد حسابات عملاء';
 document.getElementById('dayGroupModal').classList.add('show');
}
function dayHasDocs(id){const k=String(id);return (db.purchases||[]).some(p=>String(p.wh)===k)||(db.expenseInvoices||[]).some(i=>String(i.dayId)===k)||(db.movements||[]).some(m=>String(m.wh)===k)||(db.transfers||[]).some(t=>String(t.from)===k||String(t.to)===k)}
function openDayActionSheet(id){const w=db.warehouses.find(x=>String(x.id)===String(id));if(!w)return;openSheet(w.name||'اليوم',[{icon:'✏️',label:'تعديل',fn:()=>openDayModal(id)},{icon:'🗑️',label:'مسح',danger:true,fn:()=>deleteDay(id)}])}
function deleteDay(id){const w=db.warehouses.find(x=>String(x.id)===String(id));if(!w)return;if(dayHasDocs(id))return toast('لا يمكن مسح يوم يحمل فواتير');if(!confirm('مسح '+(w.name||'اليوم')+'؟'))return;db.warehouses=db.warehouses.filter(x=>String(x.id)!==String(id));persist();try{renderWarehouses();renderSelects()}catch(e){console.error(e)}toast('تم مسح اليوم')}
function openDayGroupActionSheet(id){const g=db.dayGroups.find(x=>String(x.id)===String(id));if(!g)return;openSheet(g.name,[{icon:'✏️',label:'تعديل',fn:()=>openDayGroupModal(id)},{icon:'🗑️',label:'مسح',danger:true,fn:()=>deleteDayGroup(id)}])}
function deleteDayGroup(id){const g=db.dayGroups.find(x=>String(x.id)===String(id));if(!g)return;if(db.warehouses.some(w=>String(w.groupId)===String(id)))return toast('لا يمكن مسح مجموعة تحتوي أياماً');if(!confirm('مسح مجموعة '+g.name+'؟'))return;db.dayGroups=db.dayGroups.filter(x=>String(x.id)!==String(id));persist();showDayGroups();toast('تم مسح المجموعة')}
function closeDayGroupModal(){document.getElementById('dayGroupModal').classList.remove('show')}
function saveDayGroup(){
 ensureDayGroups();
 const name=val('dgName').trim(),start=val('dgStart'),end=val('dgEnd');
 if(!name)return toast('أدخل اسم المجموعة');
 if(!start||!end)return toast('اختر تاريخ البداية والنهاية');
 if(end<start)return toast('تاريخ النهاية لا يمكن أن يسبق البداية');
 if(db.dayGroups.some(g=>String(g.id)!==String(editingDayGroupId)&&g.name.trim().toLowerCase()===name.toLowerCase()))return toast('هذه المجموعة موجودة بالفعل');
 const accountIds=Array.from(document.querySelectorAll('#dgAccounts input:checked')).map(x=>x.value);
  if(editingDayGroupId){const g=db.dayGroups.find(x=>String(x.id)===String(editingDayGroupId));if(g){if(db.warehouses.some(w=>String(w.groupId)===String(g.id)&&(w.date<start||w.date>end)))return toast('توجد أيام داخل المجموعة خارج التاريخ الجديد');g.name=name;g.start=start;g.end=end;g.accountIds=accountIds}editingDayGroupId=null;closeDayGroupModal();persist();showDayGroups();toast('تم تعديل المجموعة');return}
  db.dayGroups.push({id:'dg-'+Date.now(),name,start,end,accountIds});
 closeDayGroupModal();persist();showDayGroups();toast('تمت إضافة المجموعة');
}
function showDayGroups(){ensureDayGroups();activeDayGroup=null;document.getElementById('dayGroupsView').hidden=false;document.getElementById('dayGroupDetailView').hidden=true;renderDayGroups()}
function renderDayGroups(){ensureDayGroups();document.getElementById('dayGroupCards').innerHTML=db.dayGroups.map(g=>{const n=db.warehouses.filter(w=>String(w.groupId)===String(g.id)).length;return `<button class="launcher-card" data-lp="dgroup" data-id="${String(g.id)}" onclick="openDayGroup('${String(g.id)}')"><span class="launcher-icon">📁</span><strong>${escapeHtml(g.name)}</strong><span>${dayGroupRangeText(g)}</span><span>${n} يوم</span></button>`}).join('')}
function openDayGroup(id){const g=db.dayGroups.find(x=>String(x.id)===String(id));if(!g)return;activeDayGroup=g.id;document.getElementById('dayGroupsView').hidden=true;document.getElementById('dayGroupDetailView').hidden=false;document.getElementById('dayGroupDetailTitle').textContent=g.name;document.getElementById('dayGroupDetailRange').textContent='من '+dayGroupRangeText(g);renderWarehouses()}
function syncDayDateLimits(){const g=db.dayGroups.find(x=>String(x.id)===val('dayGroupSelect'));const d=document.getElementById('dayDate');if(g){d.min=g.start||'';d.max=g.end||''}updateDayPreview()}
function openDayModal(id){ensureDayGroups();editingDayId=id?String(id):null;const w=editingDayId?db.warehouses.find(x=>String(x.id)===editingDayId):null;const gid=w?.groupId||activeDayGroup||db.dayGroups[0].id;const g=db.dayGroups.find(x=>String(x.id)===String(gid))||db.dayGroups[0];document.getElementById('dayGroupSelect').innerHTML=db.dayGroups.map(x=>`<option value="${x.id}">${escapeHtml(x.name)}</option>`).join('');document.getElementById('dayGroupSelect').value=g.id;document.getElementById('dayModalTitle').textContent=w?'تعديل تاريخ اليوم':'إضافة يوم جديد';let dv=w?.date||todayKey();if(g.start&&dv<g.start)dv=g.start;if(g.end&&dv>g.end)dv=g.end;document.getElementById('dayDate').value=dv;document.getElementById('dayLocation').value=w?.location||'';syncDayDateLimits();document.getElementById('dayModal').classList.add('show')}
function openDayDetail(id){
 const w=db.warehouses.find(x=>String(x.id)===String(id));if(!w)return;
 expInvEnsure();
 const purchases=(db.purchases||[]).filter(p=>String(p.wh)===String(w.id)).slice().sort((a,b)=>String(b.date).localeCompare(String(a.date)));
 const expenses=expInvLedger().filter(({inv})=>String(inv.dayId)===String(w.id));
 const pTotal=purchases.reduce((s,p)=>s+Number(p.total||0),0);
 const eTotal=expenses.reduce((s,{l})=>s+Number(l.amount||0),0);
 document.getElementById('dayDetailTitle').textContent='يوم: '+w.name;
 document.getElementById('dayDetailSummary').textContent=`عدد فواتير الشراء: ${purchases.length} | عدد بنود المخروجات: ${expenses.length}`;
 document.getElementById('dayDetailPurchases').innerHTML=purchases.map(p=>`<tr class="lp" data-pid="${p.id}"><td>${expenseDateLabel(p.date)}</td><td>${escapeHtml((db.suppliers||[]).find(x=>x.id===p.supplierId)?.name||'—')}</td><td>${escapeHtml(db.items.find(i=>i.id===p.itemId)?.name||'—')}</td><td>${p.qty}</td><td>${money(p.cost)}</td><td>${money(p.total)}</td></tr>`).join('')||'<tr><td colspan="6">لا توجد مشتريات في هذا اليوم</td></tr>';
 document.getElementById('dayDetailPurchaseTotal').textContent=money(pTotal);
 document.getElementById('dayDetailExpenses').innerHTML=expenses.map(({inv,l})=>`<tr class="lp" data-inv="${inv.id}" data-line="${inv.lines.indexOf(l)}"><td>${expenseDateLabel(inv.date)}</td><td>${escapeHtml(l.ownerName||'—')}</td><td>${escapeHtml(l.category)}</td><td>${escapeHtml(l.note||'—')}</td><td>${money(l.amount)}</td></tr>`).join('')||'<tr><td colspan="5">لا توجد مخروجات في هذا اليوم</td></tr>';
 document.getElementById('dayDetailExpenseTotal').textContent=money(eTotal);
 document.getElementById('dayDetailModal').dataset.day=w.id;
 document.getElementById('dayDetailModal').classList.add('show');
}
function closeDayDetail(){document.getElementById('dayDetailModal').classList.remove('show')}
function closeDayModal(){document.getElementById('dayModal').classList.remove('show')}
function addWarehouse(){openDayModal()}
function saveDay(){
  ensureDayGroups();
  const k=document.getElementById('dayDate').value;
  if(!k)return toast('اختر تاريخ اليوم من التقويم');
  const grp=db.dayGroups.find(x=>String(x.id)===val('dayGroupSelect'));
  if(!grp)return toast('اختر المجموعة');
  if((grp.start&&k<grp.start)||(grp.end&&k>grp.end))return toast('التاريخ خارج نطاق المجموعة المختارة');
  if(!Array.isArray(db.warehouses))db.warehouses=[];
  const dup=db.warehouses.find(w=>w.date===k&&String(w.id)!==editingDayId);
  if(dup)return toast('يوجد يوم مسجل بهذا التاريخ مسبقاً');
  const name=dayNameFromDate(k);
  const location=document.getElementById('dayLocation').value.trim();
  if(editingDayId){
    const w=db.warehouses.find(x=>String(x.id)===editingDayId);
    if(!w)return toast('اليوم غير موجود');
    w.date=k;w.name=name;w.location=location;w.groupId=grp.id;
  }else{
    let id=Date.now();while(db.warehouses.some(w=>String(w.id)===String(id)))id++;
    db.warehouses.push({id,name,date:k,location,groupId:grp.id});
  }
  closeDayModal();
  if(persist()){try{renderWarehouses();renderSelects();yafaceSaveQueue.then(()=>toast(yafaceLastSaveSucceeded?'تم حفظ اليوم بنجاح':'تعذر حفظ اليوم؛ لم تُحذف بياناتك'))}catch(e){console.error('Day refresh failed',e);toast('تم حفظ اليوم؛ جارٍ حفظه')}}
}
let activeWarehouseItemsId=null;
function renderWarehouses(){const body=document.getElementById('whRows');if(!body)return;const warehouses=(Array.isArray(db.warehouses)?db.warehouses:[]).filter(w=>activeDayGroup==null||String(w.groupId)===String(activeDayGroup));body.innerHTML=warehouses.map(w=>`<tr data-lp="day" data-id="${w.id}"><td><button class="secondary small" onclick="openWarehouseItems(${JSON.stringify(w.id)})">🏬 ${escapeHtml(w.name||'يوم بدون اسم')}</button></td><td>${db.items.filter(i=>qty(i,w.id)>0).length}</td><td><div class="actions"><button class="small" onclick="openDayDetail(${JSON.stringify(w.id)})">مشتريات ومخروجات</button><button class="small" onclick="openWarehouseItems(${JSON.stringify(w.id)})">عرض اسم الشروات</button></div></td></tr>`).join('')||'<tr><td colspan="3" class="empty">لا توجد أيام مضافة</td></tr>'}
function openWarehouseItems(id){const w=db.warehouses.find(x=>x.id===Number(id));if(!w)return toast('اليوم غير موجود');activeWarehouseItemsId=w.id;document.getElementById('warehouseItemsTitle').textContent='أصناف يوم: '+w.name;document.getElementById('warehouseItemsSearch').value='';document.getElementById('warehouseItemsModal').classList.add('show');renderWarehouseItemsTable()}
function closeWarehouseItems(){document.getElementById('warehouseItemsModal').classList.remove('show');activeWarehouseItemsId=null}
function warehouseItemsData(){
 const w=db.warehouses.find(x=>x.id===activeWarehouseItemsId);if(!w)return [];
 const q=(document.getElementById('warehouseItemsSearch')?.value||'').trim().toLowerCase();
 const dayPurch=(db.purchases||[]).filter(p=>String(p.wh)===String(w.id));
 const dayExp=(db.expenseInvoices||[]).filter(i=>String(i.dayId)===String(w.id)).reduce((a,i)=>a+Number(i.total||0),0);
 const dayQty=dayPurch.reduce((a,p)=>a+Number(p.qty||0),0);
 const share=dayQty>0?dayExp/dayQty:0;
 const map={};
 dayPurch.forEach(p=>{const k=p.itemId+'|'+(p.supplierId||0)+'|'+p.cost;const r=map[k]=map[k]||{name:db.items.find(i=>i.id===p.itemId)?.name||'—',farmer:(db.suppliers||[]).find(x=>x.id===p.supplierId)?.name||'—',qty:0,cost:Number(p.cost||0),share};r.qty+=Number(p.qty||0)});
 return Object.values(map).filter(r=>!q||[r.name,r.farmer].some(v=>String(v||'').toLowerCase().includes(q)));
}
function renderWarehouseItemsTable(){
 const w=db.warehouses.find(x=>x.id===activeWarehouseItemsId);if(!w)return;
 const rows=warehouseItemsData(),total=rows.reduce((s,x)=>s+x.qty,0);
 document.getElementById('warehouseItemsSummary').textContent=`عدد البنود: ${rows.length} | إجمالي الكميات: ${total.toLocaleString('ar-YE')}`;
 document.getElementById('warehouseItemsRows').innerHTML=rows.map(r=>`<tr><td>${escapeHtml(r.name)}</td><td>${escapeHtml(r.farmer)}</td><td><strong>${r.qty.toLocaleString('ar-YE')}</strong></td><td>${money(r.cost)}</td><td>${money(r.share)}</td><td>${money(r.cost+r.share)}</td></tr>`).join('')||'<tr><td colspan="6" class="empty">لا توجد مشتريات في هذا اليوم</td></tr>';
}
function printWarehouseItems(){
 const w=db.warehouses.find(x=>x.id===activeWarehouseItemsId);if(!w)return;const rows=warehouseItemsData();
 const win=window.open('','_blank');if(!win)return toast('اسمح بالنوافذ المنبثقة للطباعة');
 win.document.write(`<html dir="rtl"><meta charset="utf-8"><title>أصناف ${escapeHtml(w.name)}</title><style>body{font-family:Tahoma,Arial;padding:18px}h2{text-align:center}table{width:100%;border-collapse:collapse;font-size:12px}th,td{border:1px solid #aaa;padding:7px;text-align:right}th{background:#eee}</style><h2>${escapeHtml(db.settings.store)}</h2><h3>أصناف اليوم: ${escapeHtml(w.name)}</h3><table><tr><th>اسم الصنف</th><th>اسم الرعوي</th><th>الكمية</th><th>قيمة الشراء للحبة</th><th>قيمة الخرج للحبة</th><th>الإجمالي للحبة</th></tr>${rows.map(r=>`<tr><td>${escapeHtml(r.name)}</td><td>${escapeHtml(r.farmer)}</td><td>${r.qty}</td><td>${r.cost}</td><td>${Math.round(r.share*100)/100}</td><td>${Math.round((r.cost+r.share)*100)/100}</td></tr>`).join('')}</table><script>window.print()<\/script></html>`);
 win.document.close();
}

function makeTransfer(){let from=Number(val('trFrom')),to=Number(val('trTo')),id=Number(val('trItem')),q=num('trQty'),i=db.items.find(x=>x.id===id);if(from===to)return toast('اختر يومين مختلفين');if(q<=0)return toast('أدخل كمية صحيحة');if(q>qty(i,from))return toast('الرصيد غير كافٍ في اليوم المصدر');i.stock[from]=qty(i,from)-q;i.stock[to]=qty(i,to)+q;let t={date:date(),itemId:id,from,to,qty:q};db.transfers.push(t);addMove('تحويل صادر',id,from,0,q,'إلى '+whName(to));addMove('تحويل وارد',id,to,q,0,'من '+whName(from));persist();toast('تم التحويل بنجاح')}

function renderStock(){let w=Number(val('stockWh')||db.warehouses[0]?.id);document.getElementById('stockRows').innerHTML=db.items.map(i=>{let lots=db.purchases.filter(p=>p.itemId===i.id&&p.wh==w&&p.expiryDate&&Number(p.remainingQty??p.qty)>0).sort((a,b)=>a.expiryDate.localeCompare(b.expiryDate)),expiry=lots[0]?.expiryDate||'—';return `<tr><td>${i.name}</td><td>${qty(i,w)} ${i.unit}</td><td>${i.min}</td><td>${qty(i,w)<=i.min?'<span class="pill bad">منخفض</span>':'<span class="pill">جيد</span>'}</td><td>${expiry}</td></tr>`}).join('')}
function adjustStock(){let w=Number(val('stockWh')),id=Number(val('stockItem')),actual=num('stockActual'),i=db.items.find(x=>x.id===id);if(!i||actual<0)return toast('أدخل رصيداً صحيحاً');let old=qty(i,w),diff=actual-old;i.stock[w]=actual;if(diff>0)addMove('تسوية واردة',id,w,diff,0,'جرد يومي');if(diff<0)addMove('تسوية منصرفة',id,w,0,-diff,'جرد يومي');persist();toast('تم حفظ نتيجة الجرد')}
function renderAnnualInventory(){
 const yearEl=document.getElementById('annualYear'),rowsEl=document.getElementById('annualInventoryRows');if(!yearEl||!rowsEl)return;
 const years=new Set([String(new Date().getFullYear())]);
 db.purchases.forEach(p=>{let d=String(p.date||'').slice(0,4);if(/^\d{4}$/.test(d))years.add(d)});
 db.sales.forEach(s=>{let d=String(s.key||s.date||'').slice(0,4);if(/^\d{4}$/.test(d))years.add(d)});
 const old=yearEl.value;yearEl.innerHTML=[...years].sort((a,b)=>b.localeCompare(a)).map(y=>`<option value="${y}">${y}</option>`).join('');yearEl.value=years.has(old)?old:String(new Date().getFullYear());
 const year=yearEl.value,q=(document.getElementById('annualSearch')?.value||'').trim().toLowerCase();
 let totals={buyQty:0,buyValue:0,sellQty:0,sellValue:0,stockQty:0,stockValue:0};
 let rows=db.items.filter(i=>[i.barcode,i.name,i.category].some(v=>String(v||'').toLowerCase().includes(q))).map(i=>{
  const purchases=db.purchases.filter(p=>p.itemId===i.id&&String(p.date||'').startsWith(year));
  const buyQty=purchases.reduce((a,p)=>a+Number(p.qty||0),0),buyValue=purchases.reduce((a,p)=>a+Number(p.total??(Number(p.qty||0)*Number(p.cost||0))),0);
  let sellQty=0,sellValue=0;db.sales.filter(s=>s.status!=='ملغاة'&&String(s.key||s.date||'').startsWith(year)).forEach(s=>(s.items||[]).filter(x=>x.itemId===i.id).forEach(x=>{sellQty+=Number(x.qty||0);sellValue+=Number(x.total??(Number(x.qty||0)*Number(x.price||0)))}));
  const stockQty=totalQty(i),stockValue=stockQty*Number(i.cost||0);
  totals.buyQty+=buyQty;totals.buyValue+=buyValue;totals.sellQty+=sellQty;totals.sellValue+=sellValue;totals.stockQty+=stockQty;totals.stockValue+=stockValue;
  return `<tr><td>${i.barcode||'—'}</td><td>${i.name}</td><td>${i.category||'عام'}</td><td>${i.unit||'—'}</td><td>${buyQty.toLocaleString('ar-YE')}</td><td>${money(buyValue)}</td><td>${sellQty.toLocaleString('ar-YE')}</td><td>${money(sellValue)}</td><td>${stockQty.toLocaleString('ar-YE')}</td><td>${money(stockValue)}</td></tr>`;
 });
 rowsEl.innerHTML=rows.join('')||'<tr><td colspan="10" class="empty">لا توجد أصناف مطابقة</td></tr>';
 document.getElementById('annualInventoryFoot').innerHTML=`<tr><th colspan="4">الإجمالي</th><th>${totals.buyQty.toLocaleString('ar-YE')}</th><th>${money(totals.buyValue)}</th><th>${totals.sellQty.toLocaleString('ar-YE')}</th><th>${money(totals.sellValue)}</th><th>${totals.stockQty.toLocaleString('ar-YE')}</th><th>${money(totals.stockValue)}</th></tr>`;
}
function printAnnualInventory(){const el=document.getElementById('annualInventory');if(!el)return;const title='الجرد السنوي - '+(document.getElementById('annualYear')?.value||'');const w=window.open('','_blank');if(!w)return toast('اسمح بالنوافذ المنبثقة للطباعة');w.document.write(`<html dir="rtl"><head><title>${title}</title><style>body{font-family:Tahoma,Arial;padding:18px}h2{text-align:center}table{width:100%;border-collapse:collapse;font-size:11px}th,td{border:1px solid #999;padding:7px;text-align:right}th{background:#eee}@media print{button{display:none}}</style></head><body><h2>${title}</h2>${el.querySelector('.tablewrap').innerHTML}<div class="exp-acct-modal" id="expenseAccountModal"><div class="exp-acct-dialog"><h3 id="expenseAccountModalTitle">إضافة حساب مصروف تشغيلي</h3><div id="expenseAccountFields" class="exp-acct-form"><div class="field"><label>اسم الحساب *</label><input id="eaName" placeholder="مثال: الكهرباء"></div></div><div class="foot" style="margin-top:16px"><button class="secondary" onclick="closeExpenseAccountModal()">إلغاء</button><button class="green" onclick="saveExpenseAccount()">حفظ</button></div></div></div>
</body></html>`);w.document.close();w.focus();w.print()}
function renderMovement(){let id=Number(val('moveItem')||0),w=Number(val('moveWh')||0);document.getElementById('moveRows').innerHTML=db.movements.filter(m=>(!id||m.itemId===id)&&(!w||m.wh===w)).map(m=>`<tr><td>${m.date}</td><td>${m.type}</td><td>${db.items.find(i=>i.id===m.itemId)?.name||'—'}</td><td>${whName(m.wh)}</td><td>${m.inQty||'—'}</td><td>${m.outQty||'—'}</td><td>${m.note||''}</td></tr>`).join('')||'<tr><td colspan="7">لا توجد حركات</td></tr>'}
let purchaseDraft=[];
function fillBuyLineCost(){let i=db.items.find(x=>x.id==val('buyLineItem'));if(i)document.getElementById('buyLineCost').value=Number(i.cost||0)}
function addPurchaseLine(){let id=Number(val('buyLineItem')),i=db.items.find(x=>x.id===id),q=num('buyLineQty'),cost=num('buyLineCost'),expiry='';if(!i)return toast('اختر الصنف');if(!Number.isFinite(q)||q<=0||!Number.isFinite(cost)||cost<0)return toast('تحقق من الكمية وتكلفة الوحدة');if(expiry&&expiry<(val('buyDate')||new Date().toISOString().slice(0,10)))return toast('تاريخ الانتهاء لا يمكن أن يسبق تاريخ فاتورة الشراء');purchaseDraft.push({itemId:id,qty:q,cost,expiryDate:expiry||'',total:q*cost,supplierId:Number(val('buyLineSupplier')||0)});renderPurchaseDraft();toast('تمت إضافة الصنف إلى الفاتورة')}
function removePurchaseLine(index){purchaseDraft.splice(index,1);renderPurchaseDraft()}
function clearPurchaseDraft(){purchaseDraft=[];renderPurchaseDraft()}
function fillBuyLineSupplier(){const e=document.getElementById('buyLineSupplier');if(!e)return;const old=e.value;e.innerHTML='<option value="">بدون مورد</option>'+(db.suppliers||[]).map(x=>`<option value="${x.id}">${escapeHtml(x.name)}</option>`).join('');if((db.suppliers||[]).some(x=>String(x.id)===old))e.value=old}
function purchaseLineSupplierName(x){const sid=Number(x.supplierId||val('buySupplier')||0);return (db.suppliers||[]).find(z=>z.id===sid)?.name||'—'}
function renderPurchaseDraft(){fillBuyLineSupplier();let body=document.getElementById('purchaseDraftRows');if(!body)return;body.innerHTML=purchaseDraft.map((x,n)=>{let i=db.items.find(z=>z.id===x.itemId);return `<tr><td>${n+1}</td><td>${escapeHtml(purchaseLineSupplierName(x))}</td><td>${i?.name||'—'}</td><td>${x.qty}</td><td>${money(x.cost)}</td><td>${money(x.total)}</td><td><button class="red small" onclick="removePurchaseLine(${n})">حذف</button></td></tr>`}).join('')||'<tr><td colspan="7" class="empty">لم تتم إضافة أصناف إلى الفاتورة بعد</td></tr>';let total=purchaseDraft.reduce((a,x)=>a+x.total,0);document.getElementById('purchaseDraftCount').textContent=purchaseDraft.length;document.getElementById('purchaseDraftTotal').textContent=money(total);renderPurchasePayment()}
function renderPurchasePayment(){renderFxPayments();let total=purchaseDraft.reduce((a,x)=>a+Number(x.total||0),0),paid=Number(document.getElementById('buyPaid')?.value||0)+fxTotal();let due=Math.max(0,total-paid);let dueEl=document.getElementById('buyDue'),status=document.getElementById('buyPayStatus');if(dueEl)dueEl.value=money(due);if(status)status.value=paid<=0?'غير مدفوعة':due<=0?'مدفوعة بالكامل':'مدفوعة جزئياً';let paidEl=document.getElementById('buyPaid');if(paidEl&&paid>total){paidEl.setCustomValidity('المبلغ المدفوع لا يمكن أن يتجاوز إجمالي الفاتورة');}else if(paidEl)paidEl.setCustomValidity('')}
let fxPaymentLines=[];
function foreignCurrencies(){return (db.currencies||[]).filter(c=>c.name!==cbBase())}
// المتوسط المرجح لتكلفة العملة داخل الصندوق (تكلفة الكاشير)
function currencyLotsFor(boxId,cur){let units=0,cost=0;db.cash.forEach(t=>{if(String(t.boxId)!==String(boxId)||t.currency!==cur||t.units===undefined)return;const u=Number(t.units||0);if(u>0){units+=u;cost+=Number(t.cost||0)}else if(u<0&&units>0){const avail=units,take=Math.min(-u,avail),out=cost*(take/avail);units=avail-take;cost-=out}});return {units,cost,rate:units>0?cost/units:0}}
// يحاكي دفعات العملات بالتسلسل: تكلفة كل دفعة ورصيدها بعد الدفعات السابقة
function simulateFxLines(boxId){const state={};return fxPaymentLines.map(l=>{if(!state[l.currency])state[l.currency]=currencyLotsFor(boxId,l.currency);const s=state[l.currency],avail=s.units,shortfall=l.units>avail+1e-9,take=Math.min(l.units,avail),costOut=avail>0?s.cost*(take/avail):0;s.units=avail-take;s.cost-=costOut;return {...l,shortfall,costOut,baseValue:l.units*l.sellRate,gain:l.units*l.sellRate-costOut}})}
function fxTotal(){return simulateFxLines(Number(val('buyCashbox')||0)).reduce((a,l)=>a+l.baseValue,0)}
function updateFxInfo(){const info=document.getElementById('fxInfo');if(!info)return;const cur=val('fxCurrency');if(!cur){info.value='—';return}const lot=currencyLotsFor(Number(val('buyCashbox')||0),cur);info.value=lot.units.toLocaleString('ar-YE',{maximumFractionDigits:4})+' '+cur+' — سعر الكاشير: '+(lot.rate?lot.rate.toFixed(4):'—')}
function fillFxRate(){const cur=val('fxCurrency'),c=(db.currencies||[]).find(x=>x.name===cur),r=document.getElementById('fxRate');if(r&&c)r.value=c.rate;updateFxInfo()}
function renderFxPayments(){const sel=document.getElementById('fxCurrency');if(!sel)return;const cur=foreignCurrencies(),old=sel.value;sel.innerHTML=cur.map(c=>`<option value="${c.name}">${c.name}</option>`).join('')||'<option value="">لا توجد عملات أجنبية</option>';if(cur.some(c=>c.name===old))sel.value=old;const r=document.getElementById('fxRate');if(r&&!r.value&&cur.length)fillFxRate();updateFxInfo();const sim=simulateFxLines(Number(val('buyCashbox')||0));document.getElementById('fxPaymentRows').innerHTML=sim.map((l,n)=>`<tr><td>${l.currency}</td><td>${l.units}</td><td>${l.sellRate}</td><td>${money(l.baseValue)}</td><td>${money(l.costOut)}${l.shortfall?' <span class="pill bad">رصيد غير كافٍ</span>':''}</td><td style="color:${l.gain>=0?'var(--green)':'var(--red)'}">${l.gain>=0?'لكم ':'عليكم '}${money(Math.abs(l.gain))}</td><td><button class="red small" onclick="removeFxLine(${n})">حذف</button></td></tr>`).join('')||'<tr><td colspan="7" class="empty">لا توجد دفعات بعملات</td></tr>';document.getElementById('fxTotal').textContent=money(sim.reduce((a,l)=>a+l.baseValue,0))}
function addFxPaymentLine(){const cur=val('fxCurrency'),u=num('fxUnits'),s=num('fxRate');if(!cur)return toast('لا توجد عملة أجنبية مسجلة في الإعدادات');if(!(u>0))return toast('أدخل الكمية');if(!(s>0))return toast('أدخل سعر البيع');fxPaymentLines.push({currency:cur,units:u,sellRate:s});document.getElementById('fxUnits').value='';renderPurchasePayment()}
function removeFxLine(n){fxPaymentLines.splice(n,1);renderPurchasePayment()}
function makePurchase(){
 if(!purchaseDraft.length)return toast('أضف صنفاً واحداً على الأقل إلى الفاتورة');
 let w=Number(val('buyWh')),warehouse=db.warehouses.find(x=>x.id===w);if(!warehouse)return toast('اختر اليوم');
 let invoiceDate=val('buyDate')||new Date().toISOString().slice(0,10),supplierId=Number(val('buySupplier')||0),supplier=db.suppliers.find(x=>x.id===supplierId),ref=val('buyRef').trim()||'PUR-'+Date.now().toString().slice(-8);
 if(supplierId&&!supplier)return toast('المورد المحدد غير موجود');
 if(purchaseDraft.some(x=>x.expiryDate&&x.expiryDate<invoiceDate))return toast('يوجد تاريخ انتهاء يسبق تاريخ الفاتورة');
 let invoiceTotal=purchaseDraft.reduce((a,x)=>a+x.total,0),cashPaid=Number(val('buyPaid')||0),boxId=Number(val('buyCashbox')),box=db.cashboxes.find(x=>x.id===boxId);
 if(!Number.isFinite(cashPaid)||cashPaid<0)return toast('تحقق من المبلغ المدفوع');
 const fx=simulateFxLines(boxId);
 if(fx.some(l=>l.shortfall))return toast('رصيد العملة في الصندوق غير كافٍ: '+fx.find(l=>l.shortfall).currency);
 const fxTot=fx.reduce((a,l)=>a+l.baseValue,0);
 let paid=cashPaid+fxTot;
 if(paid>invoiceTotal+0.005)return toast('إجمالي المدفوع يتجاوز إجمالي الفاتورة');
 let due=Math.max(0,invoiceTotal-paid);
 if(cashPaid>0&&!box)return toast('اختر الصندوق الذي استلم المبلغ');
 if(fx.length&&!box)return toast('اختر الصندوق الذي تُخصم منه العملات');
 let lines=purchaseDraft.map(x=>({...x,sid:Number(x.supplierId||supplierId||0)}));
 const groups={};lines.forEach(x=>{(groups[x.sid]=groups[x.sid]||{sid:x.sid,total:0}).total+=x.total});
 const gl=Object.values(groups);let paidLeft=paid,cashLeft=cashPaid;
 gl.forEach((g,n)=>{const last=n===gl.length-1;g.paid=last?Math.min(g.total,round2(paidLeft)):round2(Math.min(g.total,paid*g.total/invoiceTotal));paidLeft=round2(paidLeft-g.paid);g.cash=last?Math.max(0,round2(cashLeft)):round2(cashPaid*g.total/invoiceTotal);cashLeft=round2(cashLeft-g.cash);g.due=Math.max(0,round2(g.total-g.paid));g.supplier=db.suppliers.find(x=>x.id===g.sid)||null});
 if(gl.some(g=>g.due>0&&!g.supplier))return toast('اختر المورد لكل صنف حتى يُسجَّل المتبقي ديناً في حسابه');
 lines.forEach(x=>{let i=db.items.find(z=>z.id===x.itemId);i.stock=i.stock||{};i.stock[w]=qty(i,w)+x.qty;i.cost=x.cost;i.price=calcSalePrice(i.cost,i.margin);let p={id:Date.now()+Math.random(),date:invoiceDate,ref,itemId:i.id,wh:w,qty:x.qty,cost:x.cost,total:x.total,supplierId:x.sid||null,expiryDate:x.expiryDate||'',remainingQty:x.qty,invoiceTotal:groups[x.sid].total,paidAmount:groups[x.sid].paid,dueAmount:groups[x.sid].due,boxId:groups[x.sid].paid>0?boxId:null};db.purchases.push(p);addMove('شراء / وارد',i.id,w,x.qty,0,ref+(x.expiryDate?' - انتهاء '+x.expiryDate:''))});
 gl.forEach(g=>{const sp=g.supplier;if(!sp)return;sp.balance=Number(sp.balance||0)+g.due;sp.transactions=sp.transactions||[];sp.transactions.push({date:invoiceDate,type:'فاتورة شراء',ref,debit:g.total,credit:g.paid,balance:sp.balance,note:(()=>{const fm=v=>Number(v).toLocaleString('ar-YE',{maximumFractionDigits:2});const det=lines.filter(x=>x.sid===g.sid).map(x=>fm(x.qty)+' × '+fm(x.cost)).join('\n');return det+(g.paid>0?'\nمدفوع '+fm(g.paid)+'، متبقي '+fm(g.due):'')})()})});
 gl.forEach(g=>{if(g.cash>0)db.cash.push({date:invoiceDate,type:'صرف مشتريات',ref:'مدفوع فاتورة شراء '+ref+(g.supplier?' - '+g.supplier.name:''),amount:-g.cash,boxId})});
 fx.forEach(l=>{
  db.cash.push({date:invoiceDate,type:'صرف عملة لسداد مشتريات',ref:ref+' - '+l.currency+' '+l.units+' × '+l.sellRate,currency:l.currency,units:-l.units,amount:-l.baseValue,cost:l.costOut,boxId});
  const d=Math.round(l.gain*100)/100;
  if(d!==0)db.cash.push({date:invoiceDate,type:d>0?'فارق صرف لكم':'فارق صرف عليكم',ref:ref+' - '+l.currency,currency:db.settings.currency,amount:d,boxId,fxCurrency:l.currency});
 });
 purchaseDraft=[];fxPaymentLines=[];document.getElementById('buyRef').value='';document.getElementById('buyPaid').value='0';persist();renderPurchaseDraft();toast('تم حفظ الفاتورة وتسجيل حركات الصندوق والعملات');
}
function renderPurchases(){fillBuyLineSupplier();renderPurchaseReturns();let rows=document.getElementById('purchaseRows');if(!rows)return;rows.innerHTML=db.purchases.slice().reverse().map(p=>`<tr><td>${p.date}</td><td>${p.ref}</td><td>${db.items.find(i=>i.id===p.itemId)?.name||'—'}</td><td>${whName(p.wh)}</td><td>${p.qty}</td><td>${money(p.cost)}</td><td>${money(p.total)}</td></tr>`).join('')||'<tr><td colspan="7">لا توجد مشتريات</td></tr>';let today=new Date().toISOString().slice(0,10),expiryRows=document.getElementById('expiryRows');if(expiryRows){let lots=db.purchases.filter(p=>p.expiryDate&&Number(p.remainingQty??p.qty)>0).sort((a,b)=>a.expiryDate.localeCompare(b.expiryDate));expiryRows.innerHTML=lots.map(p=>{let days=Math.ceil((new Date(p.expiryDate+'T00:00:00')-new Date(today+'T00:00:00'))/86400000),status=days<0?'<span class="pill bad">منتهي الصلاحية</span>':days===0?'<span class="pill bad">ينتهي اليوم</span>':days<=30?'<span class="pill warn">متبقي '+days+' يوم</span>':'<span class="pill">ساري</span>';return `<tr><td>${db.items.find(i=>i.id===p.itemId)?.name||'—'}</td><td>${p.ref}</td><td>${p.expiryDate}</td><td>${Number(p.remainingQty??p.qty)}</td><td>${status}</td></tr>`}).join('')||'<tr><td colspan="5">لا توجد دفعات بتاريخ انتهاء مسجلة</td></tr>'}}
function consumePurchaseLots(itemId,warehouse,quantity){let left=Number(quantity||0),allocations=[],lots=db.purchases.filter(p=>p.itemId===itemId&&p.wh==warehouse&&Number(p.remainingQty??p.qty)>0).sort((a,b)=>(a.expiryDate||'9999-12-31').localeCompare(b.expiryDate||'9999-12-31'));for(let lot of lots){if(left<=0)break;let available=Number(lot.remainingQty??lot.qty),take=Math.min(available,left);lot.remainingQty=available-take;allocations.push({purchaseId:lot.id,qty:take});left-=take}return allocations}
function restorePurchaseLots(allocations){(allocations||[]).forEach(a=>{let lot=db.purchases.find(p=>p.id===a.purchaseId);if(lot)lot.remainingQty=Number(lot.remainingQty??0)+Number(a.qty||0)})}

function renderSales(){renderReturns();document.getElementById('salesRows').innerHTML=db.sales.slice().reverse().map(s=>`<tr><td>${s.id}</td><td>${s.date}</td><td>${s.customer}</td><td>${whName(s.warehouse)}</td><td>${money(s.total)}</td><td>${money(s.paid)}</td><td>${money(s.due)}</td><td>${s.status==='ملغاة'?'<span class="pill bad">ملغاة</span>':'<span class="pill">مكتملة</span>'}</td><td><div class="actions"><button class="secondary small" onclick="printSaleById('${s.id}')">طباعة</button>${s.status!=='ملغاة'?`<button class="secondary small" onclick="openReturnDialog('${s.id}')">مرتجع</button><button class="red small" onclick="cancelSale('${s.id}')">إلغاء</button>`:''}</div></td></tr>`).join('')||'<tr><td colspan="9">لا توجد فواتير</td></tr>'}
function printSaleById(id){let s=db.sales.find(x=>x.id===id);if(s)printSale(s)}
function cancelSale(id){let s=db.sales.find(x=>x.id===id);if(s&&(db.salesReturns||[]).some(r=>r.invoiceId===s.id))return toast('لا يمكن إلغاء فاتورة عليها مرتجع');if(!s||s.status==='ملغاة'||!confirm('إلغاء الفاتورة وإعادة الكميات للمخزون؟'))return;s.items.forEach(x=>{let i=db.items.find(z=>z.id===x.itemId);i.stock[s.warehouse]=qty(i,s.warehouse)+x.qty;restorePurchaseLots(x.lotAllocations);addMove('عكس بيع',i.id,s.warehouse,x.qty,0,'إلغاء '+s.id)});let c=db.customers.find(x=>x.id===s.customerId);if(c){c.balance-=s.due;c.transactions=c.transactions||[];c.transactions.push({date:date(),type:'إلغاء فاتورة',ref:s.id,note:'عكس مديونية الفاتورة الملغاة',debit:0,credit:s.due,balance:c.balance})}s.status='ملغاة';let cash=db.cash.filter(x=>x.ref===s.id||x.invoiceId===s.id);cash.forEach(x=>{x.amount=0;if(x.units!==undefined){x.units=0;x.cost=0}});persist();toast('تم إلغاء الفاتورة وعكس المخزون')}



function renderSuppliers(){renderAccountModule('supplier')}
function renderSupplierLedger(){/* كشف المورد أصبح داخل شاشة معاملات الحساب */}
function renderCustomers(){renderAccountModule('customer')}
function renderReports(){
 const live=db.sales.filter(s=>s.status!=='ملغاة'),rets=db.salesReturns||[],pRets=db.purchaseReturns||[],invs=purchaseInvoices();
 const sumBy=(arr,f)=>(arr||[]).reduce((n,x)=>n+Number(f(x)||0),0);
 const pv=id=>Number(db.items.find(z=>z.id===id)?.price||0);
 // البضاعة
 const buyCost=sumBy(db.purchases,p=>p.qty*p.cost)-sumBy(pRets,r=>r.total);
 const buyPrice=sumBy(db.purchases,p=>p.qty*pv(p.itemId))-sumBy(pRets,r=>sumBy(r.items,x=>x.qty*pv(x.itemId)));
 const soldCost=sumBy(live,s=>s.cost)-sumBy(rets,r=>r.cost);
 const soldPrice=sumBy(live,s=>s.total)-sumBy(rets,r=>r.total);
 const expCost=sumBy(db.expiryLosses,l=>l.amount),expPrice=sumBy(db.expiryLosses,l=>l.qty*pv(l.itemId));
 let remCost=0,remPrice=0;(db.items||[]).forEach(i=>{const q=Object.keys(i.stock||{}).reduce((n,w)=>n+qty(i,w),0);remCost+=q*Number(i.cost||0);remPrice+=q*Number(i.price||0)});
 // الصناديق
 const custPay=sumBy(db.customers,c=>sumBy((c.transactions||[]).filter(t=>t.type==='تسديد'),t=>t.credit));
 const fxRows=(db.cash||[]).filter(t=>String(t.type||'').startsWith('فارق صرف'));
 const fxGain=sumBy(fxRows.filter(t=>Number(t.amount)>0),t=>t.amount),fxLoss=-sumBy(fxRows.filter(t=>Number(t.amount)<0),t=>t.amount);
 const supPay=sumBy(invs,i=>i.lines[0]?.paidAmount)-sumBy(pRets,r=>r.cashPart)+sumBy(db.supplierPayments,x=>x.amount);
 const opex=sumBy(db.operatingExpenses,e=>e.amount);
 const boxesTotal=sumBy(mainCashboxes(),b=>cashboxBalance(b.id));
 const cashSalesIn=sumBy(live,s=>s.paid)-sumBy(rets,r=>r.cashPart);
 // المشتريات والمبيعات
 const purTotal=sumBy(invs,i=>i.lines[0]?.invoiceTotal)-sumBy(pRets,r=>r.total);
 const purPaid=sumBy(invs,i=>i.lines[0]?.paidAmount)-sumBy(pRets,r=>r.cashPart);
 const purDue=sumBy(invs,i=>purchaseDueLeft(i.ref));
 const cashSold=sumBy(live.filter(s=>Number(s.due)===0),s=>s.total);
 const partPaid=sumBy(live.filter(s=>Number(s.due)>0),s=>s.paid);
 const salesDue=sumBy(live,s=>s.due);
 // الأرباح
 const gross=soldPrice-soldCost,fxNet=fxGain-fxLoss,net=gross+fxNet-opex-expCost;
 const m=v=>money(v);
 const r2=(l,a,b)=>`<tr><td>${l}</td><td>${m(a)}</td>${b===undefined?'':`<td>${m(b)}</td>`}</tr>`;
 document.getElementById('rp-goods').innerHTML=[
  ['إجمالي البضاعة',buyCost,buyPrice],['إجمالي البضاعة المباعة',soldCost,soldPrice],['إجمالي البضاعة المنتهية',expCost,expPrice],['الباقي من البضاعة في اليوم',remCost,remPrice]
 ].map(x=>r2(x[0],x[1],x[2])).join('');
 document.getElementById('rp-boxes').innerHTML=[
  ['البضاعة المباعة نقداً (المحصّل من الفواتير)',cashSalesIn],['إجمالي تسديد العملاء',custPay],['فوارق العملات لكم',fxGain],['فوارق العملات عليكم',fxLoss],['إجمالي تسديد مشتريات الموردين',supPay],['إجمالي سحب مصروفات الخرج عليكم',opex],['الرصيد الباقي في الصناديق',boxesTotal]
 ].map(x=>r2(x[0],x[1])).join('');
 document.getElementById('rp-purch').innerHTML=[
  ['البضاعة المشتراة (صافي المرتجعات)',purTotal],['البضاعة المسددة',purPaid],['الباقي (دين للموردين)',purDue]
 ].map(x=>r2(x[0],x[1])).join('');
 document.getElementById('rp-sales').innerHTML=[
  ['البضاعة المباعة نقد (فواتير مسددة بالكامل)',cashSold],['مبالغ التسديد (فواتير مسددة جزئياً)',partPaid],['المبالغ الباقية على العملاء',salesDue]
 ].map(x=>r2(x[0],x[1])).join('');
 document.getElementById('rp-profit').innerHTML=[
  ['البضاعة المباعة (صافي المبيعات)',soldPrice],['تكلفة شراء البضاعة المباعة',soldCost],['الربح للبضاعة المباعة',gross],['مبالغ صرف العملات (صافي)',fxNet],['مصروفات الخرج',opex],['بضايع منتهية الصلاحية (بسعر الشراء)',expCost],['الباقي ربح',net]
 ].map(x=>r2(x[0],x[1])).join('');
 document.getElementById('reportRows').innerHTML=live.slice().reverse().map(s=>`<tr><td>${s.id}</td><td>${s.date}</td><td>${m(s.total)}</td><td>${m(s.cost)}</td><td>${m(s.profit)}</td><td>${m(s.paid)}</td><td>${m(s.due)}</td></tr>`).join('')||'<tr><td colspan="7">لا توجد بيانات</td></tr>';
 const groups={};(db.operatingExpenses||[]).forEach(e=>{let k=e.category||'مصروفات أخرى';groups[k]=(groups[k]||0)+Number(e.amount||0)});
 document.getElementById('reportExpenseRows').innerHTML=Object.entries(groups).map(([k,v])=>`<tr><td>${k}</td><td>${(db.operatingExpenses||[]).filter(e=>(e.category||'مصروفات أخرى')===k).length}</td><td>${m(v)}</td></tr>`).join('')||'<tr><td colspan="3">لا توجد مصروفات مسجلة</td></tr>';
}
function renderCurrencyOptions(){let base=document.getElementById('currency'),rows=document.getElementById('currencyRows'),pay=document.getElementById('paidCurrency');let cur=db.currencies||[{name:db.settings.currency,rate:1}];if(base){base.innerHTML=cur.map(c=>`<option value="${c.name}">${c.name}</option>`).join('');base.value=db.settings.currency;}if(pay){let prior=pay.value||db.settings.currency;pay.innerHTML=cur.map(c=>`<option value="${c.name}">${c.name}</option>`).join('');pay.value=cur.some(c=>c.name===prior)?prior:db.settings.currency}if(rows)rows.innerHTML=cur.map(c=>`<tr><td>${c.name}</td><td>${Number(c.rate).toLocaleString('en-US',{maximumFractionDigits:6})}</td><td>${c.name===db.settings.currency?'<span class="pill">أساسية</span>':`<button class="secondary small" onclick="editCurrency('${c.name.replace(/'/g,"\\'")}')">تعديل</button> <button class="red small" onclick="deleteCurrency('${c.name.replace(/'/g,"\\'")}')">حذف</button>`}</td></tr>`).join('')}
function renderSettings(){renderCurrencyOptions()}


function editCurrency(name){let c=db.currencies.find(x=>x.name===name);if(!c)return;let r=Number(prompt('سعر صرف '+name+' مقابل '+db.settings.currency+':',String(c.rate)));if(!Number.isFinite(r)||r<=0)return toast('سعر صرف غير صحيح');c.rate=r;persist();toast('تم تحديث سعر الصرف')}
function deleteCurrency(name){if(name===db.settings.currency)return toast('لا يمكن حذف عملة التطبيق الأساسية');if(!confirm('حذف العملة '+name+'؟'))return;db.currencies=db.currencies.filter(c=>c.name!==name);persist();toast('تم حذف العملة')}
let editingExpenseId=null;
function expenseDateLabel(d){if(!d)return '—';let p=String(d).split('-');return p.length===3?p[2]+'/'+p[1]+'/'+p[0]:d}
function saveExpense(){let category=val('expenseCategory'),dateValue=val('expenseDate'),amount=num('expenseAmount'),boxId=Number(val('expenseCashbox')),box=db.cashboxes.find(b=>b.id===boxId),beneficiary=val('expenseBeneficiary').trim(),ref=val('expenseRef').trim(),note=val('expenseNote').trim();if(!dateValue||!category||!box||!Number.isFinite(amount)||amount<=0)return toast('أكمل التاريخ والتصنيف والمبلغ والصندوق بشكل صحيح');let file=document.getElementById('expenseReceipt').files[0],existing=editingExpenseId?db.operatingExpenses.find(e=>e.id===editingExpenseId):null;let oldCash=existing?db.cash.find(t=>t.expenseId===existing.id):null;let available=cashboxBalance(boxId)+(oldCash&&oldCash.boxId===boxId?Math.abs(Number(oldCash.amount||0)):0);if(amount>available)return toast('رصيد الصندوق غير كافٍ');let apply=(receipt)=>{let id=existing?existing.id:'EXP-'+Date.now().toString().slice(-8),record={id,date:dateValue,category,amount,boxId,beneficiary,ref,note,receipt:receipt??existing?.receipt??null};if(existing)Object.assign(existing,record);else db.operatingExpenses.push(record);let cashTx=db.cash.find(t=>t.expenseId===id);if(cashTx){cashTx.date=expenseDateLabel(dateValue);cashTx.type='مصروف تشغيلي';cashTx.ref=id+' - '+category+(beneficiary?' - '+beneficiary:'');cashTx.amount=-amount;cashTx.boxId=boxId}else db.cash.push({date:expenseDateLabel(dateValue),type:'مصروف تشغيلي',ref:id+' - '+category+(beneficiary?' - '+beneficiary:''),amount:-amount,boxId,expenseId:id});editingExpenseId=null;resetExpenseForm();persist();toast(existing?'تم تحديث سند المصروف':'تم حفظ سند المصروف وخصمه من الصندوق')};if(file){if(!file.type.startsWith('image/'))return toast('يرجى اختيار صورة فقط');if(file.size>3*1024*1024)return toast('حجم الصورة يتجاوز 3 ميجابايت');let reader=new FileReader();reader.onload=()=>apply(reader.result);reader.onerror=()=>toast('تعذر قراءة صورة الإيصال');reader.readAsDataURL(file)}else apply(null)}
function resetExpenseForm(){['expenseAmount','expenseBeneficiary','expenseRef','expenseNote'].forEach(id=>document.getElementById(id).value='');document.getElementById('expenseDate').value=new Date().toISOString().slice(0,10);document.getElementById('expenseCategory').selectedIndex=0;document.getElementById('expenseReceipt').value='';document.getElementById('expenseSaveBtn').textContent='حفظ سند الصرف';document.getElementById('expenseCancelEdit').style.display='none'}
function cancelExpenseEdit(){editingExpenseId=null;resetExpenseForm()}
function editExpense(id){let e=db.operatingExpenses.find(x=>x.id===id);if(!e)return;editingExpenseId=id;document.getElementById('expenseDate').value=e.date;document.getElementById('expenseCategory').value=e.category;document.getElementById('expenseAmount').value=e.amount;document.getElementById('expenseCashbox').value=String(e.boxId);document.getElementById('expenseBeneficiary').value=e.beneficiary||'';document.getElementById('expenseRef').value=e.ref||'';document.getElementById('expenseNote').value=e.note||'';document.getElementById('expenseReceipt').value='';document.getElementById('expenseSaveBtn').textContent='حفظ التعديلات';document.getElementById('expenseCancelEdit').style.display='inline-block';document.getElementById('expenseDate').scrollIntoView({behavior:'smooth',block:'center'})}
function deleteExpense(id){let e=db.operatingExpenses.find(x=>x.id===id);if(!e||!confirm('هل تريد حذف سند المصروف '+id+'؟ سيتم عكس أثره في الصندوق.'))return;db.operatingExpenses=db.operatingExpenses.filter(x=>x.id!==id);db.cash=db.cash.filter(t=>t.expenseId!==id);persist();removeUnusedReceipts().catch(()=>{});toast('تم حذف السند وعكس حركة الصندوق')}
function renderExpenses(){let rows=document.getElementById('expenseRows');if(!rows)return;let all=db.operatingExpenses||[],today=new Date().toISOString().slice(0,10),month=today.slice(0,7),sumToday=all.filter(e=>e.date===today).reduce((a,e)=>a+Number(e.amount||0),0),sumMonth=all.filter(e=>String(e.date).startsWith(month)).reduce((a,e)=>a+Number(e.amount||0),0);document.getElementById('expenseToday').textContent=money(sumToday);document.getElementById('expenseMonth').textContent=money(sumMonth);document.getElementById('expenseCount').textContent=all.length;let from=val('expenseFrom')||'',to=val('expenseTo')||'',cat=val('expenseCategoryFilter')||'',box=val('expenseBoxFilter')||'';let filtered=all.filter(e=>(!from||e.date>=from)&&(!to||e.date<=to)&&(!cat||e.category===cat)&&(!box||String(e.boxId)===box)).sort((a,b)=>String(b.date).localeCompare(String(a.date)));document.getElementById('expenseFilteredTotal').textContent=money(filtered.reduce((a,e)=>a+Number(e.amount||0),0));rows.innerHTML=filtered.map(e=>`<tr><td>${e.id}</td><td>${expenseDateLabel(e.date)}</td><td>${e.category}</td><td>${e.beneficiary||'—'}</td><td>${db.cashboxes.find(b=>b.id==e.boxId)?.name||'—'}</td><td>${e.note||e.ref||'—'}</td><td style="color:var(--red);font-weight:800">${money(e.amount)}</td><td>${e.receipt?`<button class="secondary small" onclick="viewExpenseReceipt('${e.id}')">عرض الصورة</button>`:'—'}</td><td><div class="actions"><button class="secondary small" onclick="printExpense('${e.id}')">طباعة</button><button class="secondary small" onclick="editExpense('${e.id}')">تعديل</button><button class="red small" onclick="deleteExpense('${e.id}')">حذف</button></div></td></tr>`).join('')||'<tr><td colspan="9">لا توجد مصروفات ضمن التصفية</td></tr>';let groups={};filtered.forEach(e=>{let k=e.category||'مصروفات أخرى';groups[k]=(groups[k]||0)+Number(e.amount||0)});document.getElementById('expenseCategoryRows').innerHTML=Object.entries(groups).map(([k,v])=>`<tr><td>${k}</td><td>${filtered.filter(e=>(e.category||'مصروفات أخرى')===k).length}</td><td>${money(v)}</td></tr>`).join('')||'<tr><td colspan="3">لا توجد بيانات</td></tr>'}
function clearExpenseFilters(){['expenseFrom','expenseTo','expenseCategoryFilter','expenseBoxFilter'].forEach(id=>document.getElementById(id).value='');renderExpenses()}
async function viewExpenseReceipt(id){let e=db.operatingExpenses.find(x=>String(x.id)===String(id));if(!e?.receipt)return;let w=window.open('','_blank');let src=null;try{src=await readReceiptData(e.receipt)}catch(err){console.error(err)}if(!src){if(w)w.close();return toast('تعذر تحميل الإيصال')}if(w){w.document.write(`<html dir="rtl"><meta charset="utf-8"><title>إيصال ${id}</title><body style="margin:0;text-align:center"><img src="${src}" style="max-width:100%;max-height:100vh;object-fit:contain"><div class="exp-acct-modal" id="expenseAccountModal"><div class="exp-acct-dialog"><h3 id="expenseAccountModalTitle">إضافة حساب مصروف تشغيلي</h3><div id="expenseAccountFields" class="exp-acct-form"><div class="field"><label>اسم الحساب *</label><input id="eaName" placeholder="مثال: الكهرباء"></div></div><div class="foot" style="margin-top:16px"><button class="secondary" onclick="closeExpenseAccountModal()">إلغاء</button><button class="green" onclick="saveExpenseAccount()">حفظ</button></div></div></div>
</body></html>`);w.document.close()}}
function printExpense(id){let e=db.operatingExpenses.find(x=>x.id===id);if(!e)return;let b=db.cashboxes.find(x=>x.id==e.boxId);let w=window.open('','_blank','width=420,height=650');if(!w)return toast('اسمح بالنوافذ المنبثقة للطباعة');w.document.write(`<html dir="rtl"><meta charset="utf-8"><title>سند صرف ${e.id}</title><style>body{font-family:Tahoma,Arial;padding:24px;color:#172536}h2{text-align:center;color:#07549b}.line{border-bottom:1px dashed #aaa;padding:12px 0}.amount{text-align:center;font-size:24px;font-weight:bold;margin:22px}</style><body><h2>${db.settings.store}</h2><h3 style="text-align:center">سند صرف مصروف تشغيلي</h3><div class="line">رقم السند: ${e.id}</div><div class="line">التاريخ: ${expenseDateLabel(e.date)}</div><div class="line">التصنيف: ${e.category}</div><div class="line">المستفيد: ${e.beneficiary||'—'}</div><div class="line">الصندوق: ${b?.name||'—'}</div><div class="line">البيان: ${e.note||e.ref||'—'}</div><div class="amount">المبلغ: ${money(e.amount)}</div><p style="margin-top:55px">توقيع المستلم: ____________________</p><script>window.print()<\/script><div class="exp-acct-modal" id="expenseAccountModal"><div class="exp-acct-dialog"><h3 id="expenseAccountModalTitle">إضافة حساب مصروف تشغيلي</h3><div id="expenseAccountFields" class="exp-acct-form"><div class="field"><label>اسم الحساب *</label><input id="eaName" placeholder="مثال: الكهرباء"></div></div><div class="foot" style="margin-top:16px"><button class="secondary" onclick="closeExpenseAccountModal()">إلغاء</button><button class="green" onclick="saveExpenseAccount()">حفظ</button></div></div></div>
</body></html>`);w.document.close()}
function printExpenses(){let list=(db.operatingExpenses||[]).slice().sort((a,b)=>String(a.date).localeCompare(String(b.date)));let total=list.reduce((a,e)=>a+Number(e.amount||0),0);let w=window.open('','_blank','width=900,height=700');if(!w)return toast('اسمح بالنوافذ المنبثقة للطباعة');w.document.write(`<html dir="rtl"><meta charset="utf-8"><title>كشف مصروفات الخرج</title><style>body{font-family:Tahoma,Arial;padding:20px}h2{text-align:center}table{width:100%;border-collapse:collapse}td,th{border:1px solid #bbb;padding:8px;text-align:right}th{background:#eee}</style><body><h2>${db.settings.store}</h2><h3>كشف مصروفات الخرج</h3><table><tr><th>السند</th><th>التاريخ</th><th>التصنيف</th><th>المستفيد</th><th>الصندوق</th><th>المبلغ</th></tr>${list.map(e=>`<tr><td>${e.id}</td><td>${expenseDateLabel(e.date)}</td><td>${e.category}</td><td>${e.beneficiary||'—'}</td><td>${db.cashboxes.find(b=>b.id==e.boxId)?.name||'—'}</td><td>${money(e.amount)}</td></tr>`).join('')}</table><h3>الإجمالي: ${money(total)}</h3><script>window.print()<\/script><div class="exp-acct-modal" id="expenseAccountModal"><div class="exp-acct-dialog"><h3 id="expenseAccountModalTitle">إضافة حساب مصروف تشغيلي</h3><div id="expenseAccountFields" class="exp-acct-form"><div class="field"><label>اسم الحساب *</label><input id="eaName" placeholder="مثال: الكهرباء"></div></div><div class="foot" style="margin-top:16px"><button class="secondary" onclick="closeExpenseAccountModal()">إلغاء</button><button class="green" onclick="saveExpenseAccount()">حفظ</button></div></div></div>
</body></html>`);w.document.close()}

// Unified folder/account workflow for customers and suppliers
let accountKind='supplier',activeFolderId=null,activeAccountId=null,accountSort='name',accountCurrencyCode='';
function accCfg(kind){if(kind==='rentOwner')return {plural:'اجارات الخرج',one:'حساب الإجار',icon:'🏷️',home:'rentHome',folder:'rentFolder',account:'rentAccount',list:'rentOwners',folders:'rentOwnerFolders'};if(kind==='expenseOwner')return {plural:'العمال والمواد',one:'صاحب حساب',icon:'🧾',home:'expenseOwnerHome',folder:'expenseOwnerFolder',account:'expenseOwnerAccount',list:'expenseOwners',folders:'expenseOwnerFolders'};return kind==='supplier'?{plural:'الموردين',one:'المورد',icon:'🏭',home:'supplierHome',folder:'supplierFolder',account:'supplierAccount',list:'suppliers',folders:'supplierFolders'}:{plural:'البياعين',one:'البياع',icon:'👥',home:'customerHome',folder:'customerFolder',account:'customerAccount',list:'customers',folders:'customerFolders'}}
function accData(kind){let c=accCfg(kind);if(!Array.isArray(db[c.folders]))db[c.folders]=[];if(!Array.isArray(db[c.list]))db[c.list]=[];return {cfg:c,folders:db[c.folders],accounts:db[c.list]}}
function accountHome(kind){accountKind=kind;activeFolderId=null;activeAccountId=null;renderAccountModule(kind)}
function renderAccountModule(kind){renderAccountModuleCore(kind);const cfgF=accCfg(kind),homeF=document.getElementById(cfgF.home);if(homeF&&!homeF.hidden&&!activeFolderId&&kind!=='customer'&&!homeF.querySelector('.account-fab-folder'))homeF.insertAdjacentHTML('beforeend',`<button class="account-fab account-fab-folder" onclick="openAccountFolderModal('${kind}')" aria-label="إضافة مجلد">+</button>`)}
function renderAccountModuleCore(kind){let {cfg,folders,accounts}=accData(kind),home=document.getElementById(cfg.home),folder=document.getElementById(cfg.folder),account=document.getElementById(cfg.account);if(!home)return;home.hidden=!!activeFolderId;folder.hidden=!activeFolderId||!!activeAccountId;account.hidden=!activeAccountId;
const pagebar=(title,sub,back)=>`<div class="account-pagebar"><button onclick="${back}" aria-label="رجوع">➜</button><div><span class="bar-sub">${sub}</span></div><span class="bar-spacer"></span></div>`;
if(!activeFolderId&&kind==='customer'){let total=accounts.reduce((a,x)=>a+Number(x.balance||0),0);home.innerHTML=`${pagebar('حسابات '+cfg.plural,'','go(\'dashboard\')')}<button class="account-fab" onclick="openAddAccount('customer')" aria-label="إضافة حساب" title="إضافة حساب">＋</button><div class="account-list">${accounts.map(a=>accountRowHtml(a,'customer',accountCurrencyOptions()[0])).join('')||`<div class="account-empty"><div class="empty-icon">${cfg.icon}</div><strong>لا توجد حسابات عملاء</strong><small>اضغط على إضافة حساب جديد للبدء</small></div>`}</div>`;
}else if(!activeFolderId){let total=accounts.reduce((a,x)=>a+Number(x.balance||0),0);home.innerHTML=`${pagebar('حسابات '+cfg.plural,'','go(\'dashboard\')')}<div class="account-toolbar"></div>${folders.length?`<div class="folder-grid">${folders.map(f=>{let n=accounts.filter(a=>String(a.folderId)===String(f.id)).length;return `<button class="folder-card" data-lp="folder" data-kind="${kind}" data-id="${f.id}" onclick="openAccountFolder('${kind}','${f.id}')"><span class="folder-icon">📁</span><strong>${f.name}</strong><small>${n} حساب</small></button>`}).join('')}</div>`:`<div class="account-empty"><div class="empty-icon">${cfg.icon}</div><strong>لا توجد مجلدات لحسابات ${cfg.plural}</strong><small>اضغط على إضافة مجلد جديد للبدء</small></div>`}`;
}else if(!activeAccountId){let f=folders.find(x=>String(x.id)===String(activeFolderId));let list=accounts.filter(a=>String(a.folderId)===String(activeFolderId));let currencies=accountCurrencyOptions();let chosen=currencies.find(c=>c.code===accountCurrencyCode)||currencies[0];let positive=list.reduce((v,a)=>v+Math.max(0,Number(a.balance||0)),0),negative=list.reduce((v,a)=>v+Math.max(0,-Number(a.balance||0)),0);let owedUs=kind!=='customer'?negative:positive,owedThem=kind!=='customer'?positive:negative,net=owedUs-owedThem;let remainingLabel=net>0?'الباقي لكم':net<0?'الباقي عليكم':'الرصيد متعادل';folder.innerHTML=`${pagebar(f?.name||'المجلد','',`accountHome('${kind}')`)}<div class="account-bar account-currency-bar"><label>العملة</label><select id="accountCurrencySelect" onchange="accountCurrencyCode=this.value;renderAccountModule('${kind}')">${currencies.map(c=>`<option value="${c.code}" ${chosen.code===c.code?'selected':''}>${c.name}</option>`).join('')}</select></div><div class="account-stats account-folder-totals"><div class="card"><small>المبالغ لكم</small><strong class="metric" style="color:var(--green)">${accountMoney(owedUs,chosen)}</strong></div><div class="card"><small>المبالغ عليكم</small><strong class="metric" style="color:var(--red)">${accountMoney(owedThem,chosen)}</strong></div><div class="card"><small>${remainingLabel}</small><strong class="metric" style="color:${net>=0?'var(--green)':'var(--red)'}">${accountMoney(Math.abs(net),chosen)}</strong></div></div><div class="account-bar account-sort-bar"><label>ترتيب حسب</label><select id="accountSortSelect" onchange="accountSort=this.value;filterFolderAccounts('${kind}')"><option value="name" ${accountSort==='name'?'selected':''}>الاسم</option><option value="balanceDesc" ${accountSort==='balanceDesc'?'selected':''}>الرصيد الأعلى</option><option value="balanceAsc" ${accountSort==='balanceAsc'?'selected':''}>الرصيد الأقل</option></select><button class="secondary" onclick="accountSort='name';document.getElementById('accountSortSelect').value='name';filterFolderAccounts('${kind}')">إعادة الترتيب</button></div><div class="account-bar account-date-bar"><label>فلترة التواريخ</label><input type="date" id="accountFolderFrom" onchange="filterFolderAccounts('${kind}')"><span>إلى</span><input type="date" id="accountFolderTo" onchange="filterFolderAccounts('${kind}')"></div><div class="account-list" id="accountFolderList">${list.map(a=>accountRowHtml(a,kind,chosen)).join('')||`<div class="account-empty"><div class="empty-icon">${cfg.icon}</div><strong>لا توجد حسابات في هذا المجلد</strong><small>اضغط على إضافة ${cfg.one} جديد</small></div>`}</div><button class="account-fab" onclick="openAddAccount('${kind}')">＋</button>`;
}else{renderLedgerPage(kind)}}


function accountRowHtml(a,kind,currency){return `<div class="account-row" data-lp="account" data-kind="${kind}" data-id="${a.id}" onclick="openAccountLedger('${kind}',${a.id})"><div style="display:flex;align-items:center;gap:10px;min-width:0"><span class="account-avatar">${String(a.name||'؟').trim().charAt(0)}</span><div><strong>${a.name}</strong><small>${a.phone||'بدون هاتف'}</small></div></div><div style="text-align:left"><strong class="account-balance">${accountMoney(a.balance,currency||accountCurrencyOptions()[0])}</strong><small>الرصيد</small></div></div>`}
function openAccountFolder(kind,id){accountKind=kind;activeFolderId=id;activeAccountId=null;renderAccountModule(kind)}
function openAccountLedger(kind,id){
 if(kind==='customer'){branchCustomerId=id;activeBranch='ctl';activeBranchGroup=null;activeCtl=null;go('accountBranches');renderBranches();return}
 accountKind=kind;ledgerSel=new Set();ledgerView.offset=0;const oa=accData(kind).accounts.find(x=>String(x.id)===String(id));if(oa&&oa.folderId!=null)activeFolderId=oa.folderId;activeAccountId=id;renderAccountModule(kind)
}
function openAccountFolderModal(kind,id=null){accountKind=kind;let f=id?accData(kind).folders.find(x=>String(x.id)===String(id)):null;document.getElementById('accountFolderModalTitle').textContent=f?'تعديل المجلد':'إضافة مجلد جديد';document.getElementById('accountFolderName').value=f?.name||'';document.getElementById('accountFolderModal').dataset.editId=f?.id||'';document.getElementById('accountFolderDelete').style.display=f?'block':'none';document.getElementById('accountFolderModal').classList.add('show')}
function saveAccountFolder(){let name=val('accountFolderName').trim(),id=document.getElementById('accountFolderModal').dataset.editId,{folders}=accData(accountKind);if(!name)return toast('اكتب اسم المجلد');if(id){let f=folders.find(x=>String(x.id)===String(id));if(f)f.name=name}else folders.push({id:accountKind.slice(0,3)+'-'+Date.now(),name});closeAccountModal('accountFolderModal');persist();renderAccountModule(accountKind);toast('تم حفظ المجلد')}
function openAddAccount(kind){accountKind=kind;document.getElementById('accountAddTitle').textContent='إضافة حساب '+(kind==='supplier'?'مورد':kind==='expenseOwner'?'صاحب حساب':kind==='rentOwner'?'حساب إجار':'عميل')+' جديد';['accountName','accountPhone'].forEach(id=>document.getElementById(id).value='');document.getElementById('accountOpening').value='0';document.getElementById('accountCreditLimit').value='0';document.getElementById('accountAddModal').dataset.editId='';document.getElementById('accountAddModal').classList.add('show')}
function editAccount(kind,id){let a=accData(kind).accounts.find(x=>x.id===id);if(!a)return;accountKind=kind;document.getElementById('accountAddTitle').textContent='تعديل بيانات الحساب';document.getElementById('accountName').value=a.name;document.getElementById('accountPhone').value=a.phone||'';document.getElementById('accountOpening').value=0;document.getElementById('accountCreditLimit').value=a.creditLimit||0;document.getElementById('accountAddModal').dataset.editId=id;document.getElementById('accountAddModal').classList.add('show')}
function saveAccount(){let {cfg,accounts}=accData(accountKind),name=val('accountName').trim(),phone=val('accountPhone').trim(),opening=Number(val('accountOpening')||0),limit=Number(val('accountCreditLimit')||0),editId=document.getElementById('accountAddModal').dataset.editId;if(!name)return toast('أدخل اسم الحساب');if(opening<0||limit<0)return toast('تحقق من المبالغ');if(editId){let a=accounts.find(x=>String(x.id)===String(editId));if(a){a.name=name;a.phone=phone;a.creditLimit=limit}}else{let a={id:Date.now(),name,phone,balance:opening,creditLimit:limit,folderId:activeFolderId||accData(accountKind).folders[0]?.id,transactions:[],messageMethod:val('accountMessageMethod'),messageTiming:val('accountMessageTiming')};if(opening)a.transactions.push({date:new Date().toISOString().slice(0,10),type:'رصيد افتتاحي',note:'رصيد افتتاحي',debit:accountKind!=='customer'?opening:0,credit:accountKind==='customer'?opening:0,balance:opening});accounts.push(a)}closeAccountModal('accountAddModal');persist();renderAccountModule(accountKind);toast('تم حفظ الحساب')}
function openAccountTxn(kind,type){accountKind=kind;setTxnEditMode(false);let {cfg}=accData(kind),a=accData(kind).accounts.find(x=>x.id===activeAccountId);if(!a)return;document.getElementById('accountTxnTitle').textContent=(type==='credit'?'تسديد / استلام من ':'إضافة مديونية لـ ')+a.name;document.getElementById('accountTxnType').value=type;document.getElementById('accountTxnAmount').value='';document.getElementById('accountTxnDate').value=new Date().toISOString().slice(0,10);document.getElementById('accountTxnNote').value='';let box=document.getElementById('accountTxnBox');box.innerHTML=mainCashboxes().map(b=>`<option value="${b.id}">${b.name}</option>`).join('');document.getElementById('accountTxnModal').classList.add('show')}
function saveAccountTxn(){if(document.getElementById('accountTxnModal').dataset.editTxn)return saveTxnEdit();let a=accData(accountKind).accounts.find(x=>x.id===activeAccountId),type=val('accountTxnType'),amount=Number(val('accountTxnAmount')),d=val('accountTxnDate'),boxId=Number(val('accountTxnBox')),note=val('accountTxnNote').trim();if(!a||!d||!Number.isFinite(amount)||amount<=0)return toast('أدخل مبلغاً وتاريخاً صحيحين');let debit=type==='debit'?amount:0,credit=type==='credit'?amount:0;if(accountKind!=='customer')a.balance=Number(a.balance||0)+debit-credit;else a.balance=Number(a.balance||0)+debit-credit;if(type==='credit'){if(!db.cashboxes.some(b=>b.id===boxId))return toast('اختر الصندوق');if(accountKind!=='customer'&&amount>cashboxBalance(boxId))return toast('رصيد الصندوق غير كافٍ للسداد');db.cash.push({date:d,type:accountKind!=='customer'?'صرف':'قبض',ref:(accountKind!=='customer'?'سداد للمورد ':'تحصيل من العميل ')+a.name+(note?' - '+note:''),amount:accountKind!=='customer'?-amount:amount,boxId})}a.transactions=a.transactions||[];a.transactions.push({date:d,type:type==='debit'?'مديونية':'تسديد',note:note||'معاملة حساب',debit,credit,balance:a.balance});closeAccountModal('accountTxnModal');persist();renderAccountModule(accountKind);toast('تم تسجيل المعاملة وتحديث الرصيد')}
function closeAccountModal(id){document.getElementById(id).classList.remove('show')}
function accountCurrencyOptions(){let cs=Array.isArray(db.currencies)?db.currencies:[];let base=cs.find(c=>c.code===db.settings.currency||c.name===db.settings.currency)||{code:'BASE',name:db.settings.currency||'العملة الأساسية',rate:1};return [base,...cs.filter(c=>c!==base).map(c=>({code:c.code||c.name,name:c.name||c.code,rate:Number(c.rate||1)}))]}
function accountMoney(amount,c){let base=Number(amount||0),rate=Number(c?.rate||1);return (base/rate).toLocaleString('ar-YE',{maximumFractionDigits:2})+' '+(c?.name||db.settings.currency)}
function filterFolderAccounts(kind){let q=(val('accountFolderSearch')||'').toLowerCase(),from=val('accountFolderFrom'),to=val('accountFolderTo'),list=document.getElementById('accountFolderList');if(!list)return;let cur=accountCurrencyOptions().find(c=>c.code===accountCurrencyCode)||accountCurrencyOptions()[0];let rows=accData(kind).accounts.filter(a=>String(a.folderId)===String(activeFolderId)&&(String(a.name||'').toLowerCase().includes(q)||String(a.phone||'').includes(q))&&(!(from||to)||!(a.transactions||[]).length||(a.transactions||[]).some(t=>(!from||String(t.date)>=from)&&(!to||String(t.date)<=to))));rows.sort((a,b)=>accountSort==='balanceDesc'?Number(b.balance||0)-Number(a.balance||0):accountSort==='balanceAsc'?Number(a.balance||0)-Number(b.balance||0):String(a.name||'').localeCompare(String(b.name||''),'ar'));list.innerHTML=rows.map(a=>accountRowHtml(a,kind,cur)).join('')||'<div class="empty">لا توجد نتائج ضمن التصفية</div>'}


function printAccountLedger(kind,id){let a=accData(kind).accounts.find(x=>x.id===id);if(!a)return;let w=window.open('','_blank');if(!w)return toast('اسمح بالنوافذ المنبثقة للطباعة');w.document.write(`<html dir="rtl"><meta charset="utf-8"><title>كشف حساب ${a.name}</title><style>body{font-family:Tahoma;padding:20px}table{width:100%;border-collapse:collapse}td,th{border:1px solid #bbb;padding:8px;text-align:right}</style><h2>${db.settings.store}</h2><h3>كشف حساب ${a.name}</h3><p>الرصيد الحالي: ${money(a.balance)}</p><table><tr><th>التاريخ</th><th>النوع</th><th>البيان</th><th>${kind==='customer'?'مدين':'لكم'}</th><th>${kind==='customer'?'دائن':'عليكم'}</th><th>الرصيد</th></tr>${(a.transactions||[]).map(t=>`<tr><td>${t.date}</td><td>${t.type||''}</td><td style="white-space:pre-line">${t.note||t.ref||''}</td><td>${money(t.debit)}</td><td>${money(t.credit)}</td><td>${money(t.balance)}</td></tr>`).join('')}</table><script>window.print()<\/script></html>`);w.document.close()}


let activeExpenseAccountId=null,expenseAccountSort='name',expenseAccountFrom='',expenseAccountTo='';
function expenseAcctBalance(id,from='',to=''){const fa=(db.expenseAccounts||[]).find(x=>String(x.id)===String(id));if(fa?.fixed)return expLines(fa,from,to).reduce((n,l)=>n+l.amount,0);return (db.operatingExpenses||[]).filter(e=>String(e.accountId)===String(id)&&(!from||e.date>=from)&&(!to||e.date<=to)).reduce((n,e)=>n+Number(e.amount||0),0)}
function renderExpenseAccounts(){
 const home=document.getElementById('expenseAccountsHome'),detail=document.getElementById('expenseAccountDetail');if(!home||!detail)return;
 home.hidden=!!activeExpenseAccountId;detail.hidden=!activeExpenseAccountId;
 if(!activeExpenseAccountId){
  let accounts=(db.expenseAccounts||[]).filter(a=>!a.fixed),shown=accounts.slice().sort((a,b)=>expenseAccountSort==='name'?a.name.localeCompare(b.name,'ar'):expenseAccountSort==='high'?expenseAcctBalance(b.id,expenseAccountFrom,expenseAccountTo)-expenseAcctBalance(a.id,expenseAccountFrom,expenseAccountTo):expenseAcctBalance(a.id,expenseAccountFrom,expenseAccountTo)-expenseAcctBalance(b.id,expenseAccountFrom,expenseAccountTo));
  let total= (db.operatingExpenses||[]).reduce((n,e)=>n+Number(e.amount||0),0),today=new Date().toISOString().slice(0,10),month=today.slice(0,7),todayTotal=(db.operatingExpenses||[]).filter(e=>e.date===today).reduce((n,e)=>n+Number(e.amount||0),0),monthTotal=(db.operatingExpenses||[]).filter(e=>String(e.date||'').startsWith(month)).reduce((n,e)=>n+Number(e.amount||0),0);
  home.innerHTML=`<div class="exp-acct-page"><div class="exp-acct-top"><button onclick="go('accountsHub')">➜</button><h2>حسابات المصروفات للعمال والمواد</h2><button onclick="printExpenses()">🖨</button></div>
  <div class="exp-acct-totals"><div class="exp-acct-total"><small>مصروفات اليوم</small><strong style="color:var(--red)">${money(todayTotal)}</strong></div><div class="exp-acct-total"><small>مصروفات الشهر</small><strong>${money(monthTotal)}</strong></div><div class="exp-acct-total"><small>إجمالي المصروفات</small><strong>${money(total)}</strong></div></div>
  <div class="exp-acct-sort"><label>ترتيب حسب</label><select onchange="expenseAccountSort=this.value;renderExpenseAccounts()"><option value="name" ${expenseAccountSort==='name'?'selected':''}>الاسم</option><option value="high" ${expenseAccountSort==='high'?'selected':''}>الرصيد الأعلى</option><option value="low" ${expenseAccountSort==='low'?'selected':''}>الرصيد الأقل</option></select></div>
  <div class="exp-acct-dates"><label>فلترة التواريخ</label><input type="date" value="${expenseAccountFrom}" onchange="expenseAccountFrom=this.value;renderExpenseAccounts()"><span>إلى</span><input type="date" value="${expenseAccountTo}" onchange="expenseAccountTo=this.value;renderExpenseAccounts()"></div><div class="exp-acct-list">${shown.map(a=>`<button class="exp-acct-row" onclick="openExpenseAccount(${a.id})"><span><span class="name">${a.name}</span><span class="sub">${expLines(a,expenseAccountFrom,expenseAccountTo).length} عملية</span></span><strong class="balance">${money(expenseAcctBalance(a.id,expenseAccountFrom,expenseAccountTo))}</strong></button>`).join('')||'<div class="empty">لا توجد حسابات بعد</div>'}</div>
  <button class="exp-acct-fab" onclick="openExpenseAccountModal()">＋</button></div>`;
 }else renderExpenseAccountDetail();
}
function openExpenseAccount(id){activeExpenseAccountId=id;renderExpenseAccounts()}
function renderExpenseAccountDetail(){
 const el=document.getElementById('expenseAccountDetail'),a=(db.expenseAccounts||[]).find(x=>String(x.id)===String(activeExpenseAccountId));if(!a){activeExpenseAccountId=null;renderExpenseAccounts();return}
 let from=expenseAccountFrom,to=expenseAccountTo,rows=(a.fixed?expLines(a,from,to):(db.operatingExpenses||[]).filter(e=>String(e.accountId)===String(a.id)&&(!from||e.date>=from)&&(!to||e.date<=to))).sort((x,y)=>expenseAccountSort==='dateDesc'?String(y.date).localeCompare(String(x.date)):String(x.date).localeCompare(String(y.date)));
 let running=0;let html=rows.map(e=>{running+=Number(e.amount||0);const c=a.fixed==='fx'?(Number(e.amount)>=0?'var(--green)':'var(--red)'):'var(--red)';return `<tr><td>${e.label||'مصروف تشغيلي'}</td><td style="color:${c};font-weight:800">${money(e.amount)}</td><td>${e.note||e.ref||'—'}</td><td>${money(running)}</td><td>${e.date||'—'}${e.time?'<small> '+e.time+'</small>':''}</td></tr>`}).join('');
 let total=rows.reduce((n,e)=>n+Number(e.amount||0),0);
 el.innerHTML=`<div class="exp-acct-page"><div class="exp-acct-top"><button onclick="activeExpenseAccountId=null;renderExpenseAccounts()">➜</button><h2>${a.name}</h2><button onclick="printExpenseAccount(${a.id})">🖨</button></div>
 <div class="exp-acct-toolbar"><label>العملة</label><select disabled><option>${db.settings.currency||'العملة الأساسية'}</option></select></div>
 <div class="exp-acct-totals"><div class="exp-acct-total"><small>إجمالي المصروفات</small><strong style="color:var(--red)">${money(total)}</strong></div><div class="exp-acct-total"><small>عدد العمليات</small><strong>${rows.length}</strong></div><div class="exp-acct-total"><small>الرصيد التراكمي</small><strong>${money(total)}</strong></div></div>
 <div class="exp-acct-sort"><label>ترتيب حسب</label><select onchange="expenseAccountSort=this.value;renderExpenseAccountDetail()"><option value="dateDesc">التاريخ الأحدث</option><option value="dateAsc">التاريخ الأقدم</option></select></div>
 <div class="exp-acct-dates"><label>فلترة التواريخ</label><input type="date" value="${from}" onchange="expenseAccountFrom=this.value;renderExpenseAccountDetail()"><span>إلى</span><input type="date" value="${to}" onchange="expenseAccountTo=this.value;renderExpenseAccountDetail()"></div>
 ${a.fixed?'':'<div class="exp-acct-actions"><button class="green" onclick="openOperatingExpense(${a.id})">＋ إضافة تسجيل مصروف تشغيلي</button><button class="secondary" onclick="openExpenseAccountModal(${a.id})">✎ تعديل الحساب</button></div>'}
 <div class="exp-acct-ledger"><table><thead><tr><th>النوع</th><th>المبلغ</th><th>التفصيل</th><th>الرصيد التراكمي</th><th>التاريخ</th></tr></thead><tbody>${html||'<tr><td colspan="5">لا توجد مصروفات في هذه الفترة</td></tr>'}</tbody></table></div>
 <div class="exp-acct-footer"><span>الإجمالي: ${money(total)}</span><span>عدد العمليات: ${rows.length}</span></div>${a.fixed?'':'<button class="exp-acct-fab" onclick="openOperatingExpense(${a.id})">＋</button>'}</div>`;
}
function openExpenseAccountModal(id=null){let a=id?(db.expenseAccounts||[]).find(x=>x.id===id):null;document.getElementById('expenseAccountModalTitle').textContent=a?'تعديل حساب مصروف تشغيلي':'إضافة حساب مصروف تشغيلي';document.getElementById('expenseAccountFields').innerHTML='<div class="field"><label>اسم الحساب *</label><input id="eaName" placeholder="مثال: الكهرباء" value="'+(a?.name||'')+'"></div>';document.getElementById('expenseAccountModal').dataset.editId=a?.id||'';document.getElementById('expenseAccountModal').classList.add('show')}
function closeExpenseAccountModal(){document.getElementById('expenseAccountModal').classList.remove('show')}
function saveExpenseAccount(){let name=val('eaName').trim(),id=document.getElementById('expenseAccountModal').dataset.editId;if(!name)return toast('أدخل اسم الحساب');if(!Array.isArray(db.expenseAccounts))db.expenseAccounts=[];if(id){let a=db.expenseAccounts.find(x=>String(x.id)===String(id));if(a?.fixed)return toast('حساب ثابت لا يمكن تعديله');if(a)a.name=name}else db.expenseAccounts.push({id:Date.now(),name});closeExpenseAccountModal();persist();renderExpenseAccounts();toast('تم حفظ حساب المصروفات')}
function openOperatingExpense(accountId){
 let a=(db.expenseAccounts||[]).find(x=>String(x.id)===String(accountId));if(!a)return;
 const cashOptions=(db.cashboxes||[]).map(b=>`<option value="${b.id}">${b.name}</option>`).join('');
 const accOptions=(db.expenseAccounts||[]).filter(x=>!x.fixed).map(x=>`<option value="${x.id}" ${String(x.id)===String(a.id)?'selected':''}>${x.name}</option>`).join('');
 const now=new Date(),pad=n=>String(n).padStart(2,'0');
 const nowLocal=`${now.getFullYear()}-${pad(now.getMonth()+1)}-${pad(now.getDate())}T${pad(now.getHours())}:${pad(now.getMinutes())}`;
 document.getElementById('expenseAccountModalTitle').textContent='تسجيل مصروف تشغيلي جديد';
 document.getElementById('expenseAccountFields').innerHTML=`<div class="field"><label>التاريخ والوقت *</label><input type="datetime-local" id="eaDateTime" value="${nowLocal}"></div><div class="field"><label>المبلغ *</label><input type="number" id="eaAmount" min="0.01" step="0.01" placeholder="أدخل المبلغ"></div><div class="field"><label>الصندوق الذي تم الصرف منه *</label><select id="eaBox">${cashOptions}</select></div><div class="field"><label>الحساب (نوع المصروف) *</label><select id="eaAccount">${accOptions}</select></div><div class="field"><label>اسم المستفيد</label><input id="eaBeneficiary" placeholder="اسم العامل أو الجهة"></div><div class="field"><label>رقم الفاتورة / المرجع</label><input id="eaRef" placeholder="اختياري"></div><div class="field" style="grid-column:1/-1"><label>البيان والتفاصيل</label><textarea id="eaNote" placeholder="اكتب سبب المصروف أو تفاصيله"></textarea></div><div class="field" style="grid-column:1/-1"><label>صورة الإيصال (اختياري)</label><input type="file" id="eaReceipt" accept="image/*"></div>`;
 document.getElementById('expenseAccountModal').dataset.mode='expense';
 document.getElementById('expenseAccountModal').dataset.accountId=accountId;
 document.querySelector('#expenseAccountModal .foot').innerHTML='<button class="secondary" onclick="closeExpenseAccountModal()">إلغاء</button><button class="green" onclick="saveOperatingExpenseForAccount()">حفظ سند الصرف</button>';
 document.getElementById('expenseAccountModal').classList.add('show');
}
function saveOperatingExpenseForAccount(){
 const accountId=Number(val('eaAccount')||document.getElementById('expenseAccountModal').dataset.accountId),a=db.expenseAccounts.find(x=>x.id===accountId);
 const dt=val('eaDateTime')||'',date=dt.slice(0,10),time=dt.slice(11,16);
 const amount=Number(val('eaAmount')),boxId=Number(val('eaBox')),box=db.cashboxes.find(x=>x.id===boxId),file=document.getElementById('eaReceipt')?.files?.[0];
 if(!a||a.fixed||!date||!Number.isFinite(amount)||amount<=0||!box)return toast('أدخل التاريخ والمبلغ واختر الصندوق والحساب');
 if(amount>cashboxBalance(boxId))return toast('رصيد الصندوق غير كافٍ');
 const save=receipt=>{
  const id=Date.now(),beneficiary=val('eaBeneficiary').trim(),ref=val('eaRef').trim(),note=val('eaNote').trim();
  db.operatingExpenses.push({id,date,time,category:a.name,accountId,amount,boxId,beneficiary,ref,note,receipt:receipt||null});
  db.cash.push({date:expenseDateLabel(date)+(time?' '+time:''),type:'مصروف تشغيلي',ref:id+' - '+a.name+(beneficiary?' - '+beneficiary:''),amount:-amount,boxId,expenseId:id});
  closeExpenseAccountModal();
  document.querySelector('#expenseAccountModal .foot').innerHTML='<button class="secondary" onclick="closeExpenseAccountModal()">إلغاء</button><button class="green" onclick="saveExpenseAccount()">حفظ</button>';
  persist();renderExpenseAccounts();toast('تم حفظ المصروف وخصمه من الصندوق');
 };
 if(file){if(!file.type.startsWith('image/'))return toast('اختر صورة إيصال صحيحة');if(file.size>3*1024*1024)return toast('حجم الصورة أكبر من 3 ميجابايت');const r=new FileReader();r.onload=()=>save(r.result);r.readAsDataURL(file)}else save(null);
}
function printExpenseAccount(id){let a=db.expenseAccounts.find(x=>x.id===id);if(!a)return;let rows=a.fixed?expLines(a):db.operatingExpenses.filter(e=>String(e.accountId)===String(id));let w=window.open('','_blank');if(!w)return toast('اسمح بالنوافذ المنبثقة للطباعة');w.document.write(`<html dir="rtl"><meta charset="utf-8"><title>${a.name}</title><body style="font-family:Tahoma;padding:20px"><h2>${db.settings.store}</h2><h3>كشف حساب المصروفات: ${a.name}</h3><table border="1" cellpadding="8" cellspacing="0" width="100%"><tr><th>النوع</th><th>المبلغ</th><th>التفصيل</th><th>التاريخ</th></tr>${rows.map(e=>`<tr><td>${e.label||'مصروف تشغيلي'}</td><td>${money(e.amount)}</td><td>${e.note||e.ref||'—'}</td><td>${e.date}</td></tr>`).join('')}</table><h3>الإجمالي: ${money(rows.reduce((n,e)=>n+Number(e.amount||0),0))}</h3><script>window.print()<\/script></body></html>`);w.document.close()}
let expenseDraft=[];
function expInvEnsure(){
 if(!Array.isArray(db.expenseInvoices))db.expenseInvoices=[];
 if(!Array.isArray(db.expenseOwners))db.expenseOwners=[];
 if(!Array.isArray(db.expenseOwnerFolders)||!db.expenseOwnerFolders.length)db.expenseOwnerFolders=[{id:'eo-general',name:'العمال والمواد'}];
 db.expenseOwners.forEach(o=>{if(!o.folderId)o.folderId=db.expenseOwnerFolders[0].id;o.balance=Number(o.balance||0);if(!Array.isArray(o.transactions))o.transactions=[]});
}
function applyDayExpenseShares(){
 if(!Array.isArray(db.expenseInvoices)||!Array.isArray(db.purchases))return;
 const dayExp={},dayQty={};
 db.expenseInvoices.forEach(i=>{const k=String(i.dayId);dayExp[k]=(dayExp[k]||0)+Number(i.total||0)});
 db.purchases.forEach(p=>{const k=String(p.wh);dayQty[k]=(dayQty[k]||0)+Number(p.qty||0)});
 const share={};
 Object.keys(dayExp).forEach(k=>{const q=dayQty[k]||0;if(q>0)share[k]=dayExp[k]/q});
 const latest={};
 db.purchases.forEach(p=>{const k=String(p.wh);if(share[k]===undefined)return;const cur=latest[p.itemId];if(!cur||String(p.date)>=String(cur.date))latest[p.itemId]=p});
 Object.entries(latest).forEach(([itemId,p])=>{const it=db.items.find(i=>String(i.id)===String(itemId));if(!it)return;it.price=Math.round((Number(p.cost||0)+share[String(p.wh)])*100)/100});
}
function openExpenseInvoice(){go('expenseInvoice');initExpenseInvoice()}
function initExpenseInvoice(){
 expInvEnsure();
 const accs=(db.expenseAccounts||[]).filter(x=>!x.fixed);
 document.getElementById('exDate').value=todayKey();
 document.getElementById('exDay').innerHTML=(db.warehouses||[]).map(w=>`<option value="${w.id}">${escapeHtml(w.name)}</option>`).join('');
 document.getElementById('exLineType').innerHTML=accs.map(x=>`<option value="${x.id}">${escapeHtml(x.name)}</option>`).join('');
 document.getElementById('exLineOwner').innerHTML=db.expenseOwners.map(o=>`<option value="${o.id}">${escapeHtml(o.name)}</option>`).join('');
 renderExpenseDraft();renderExpenseInvoiceRecords();
}
function addExpenseLine(){
 const acc=(db.expenseAccounts||[]).find(x=>String(x.id)===val('exLineType'));
 const owner=db.expenseOwners.find(o=>String(o.id)===val('exLineOwner'));
 const amount=num('exLineAmount'),note=val('exLineNote').trim();
 if(!acc)return toast('أضف حساب مصروف أولاً');
 if(!owner)return toast('أضف حساباً من حسابات المصروفات للعمال والمواد أولاً');
 if(!Number.isFinite(amount)||amount<=0)return toast('أدخل مبلغاً صحيحاً');
 expenseDraft.push({accountId:acc.id,category:acc.name,ownerId:owner.id,ownerName:owner.name,note,amount});
 document.getElementById('exLineAmount').value='';document.getElementById('exLineNote').value='';
 renderExpenseDraft();toast('تمت إضافة البند');
}
function removeExpenseLine(i){expenseDraft.splice(i,1);renderExpenseDraft()}
function clearExpenseDraft(){expenseDraft=[];renderExpenseDraft()}
function renderExpenseDraft(){
 const body=document.getElementById('expenseDraftRows');if(!body)return;
 body.innerHTML=expenseDraft.map((x,n)=>`<tr><td>${n+1}</td><td>${escapeHtml(x.category)}</td><td>${escapeHtml(x.ownerName||'—')}</td><td>${escapeHtml(x.note||'—')}</td><td>${money(x.amount)}</td><td><button class="red small" onclick="removeExpenseLine(${n})">حذف</button></td></tr>`).join('')||'<tr><td colspan="6" class="empty">لم تتم إضافة بنود بعد</td></tr>';
 const total=expenseDraft.reduce((a,x)=>a+Number(x.amount||0),0);
 document.getElementById('expenseDraftCount').textContent=expenseDraft.length;
 document.getElementById('expenseDraftTotal').textContent=money(total);
}
function saveExpenseInvoice(){
 expInvEnsure();
 const date=val('exDate'),dayId=val('exDay');
 if(!date)return toast('اختر تاريخ الفاتورة');
 if(!expenseDraft.length)return toast('أضف بنداً واحداً على الأقل');
 const total=expenseDraft.reduce((a,x)=>a+Number(x.amount||0),0);
 const id='EXI-'+Date.now().toString().slice(-8);
 const ref=val('exRef').trim()||id;
 db.expenseInvoices.push({id,ref,date,dayId,total,lines:expenseDraft.map(x=>({accountId:x.accountId,category:x.category,ownerId:x.ownerId,ownerName:x.ownerName,note:x.note,amount:x.amount}))});
 expenseDraft.forEach(x=>{const o=db.expenseOwners.find(z=>String(z.id)===String(x.ownerId));if(!o)return;const amt=Number(x.amount||0);o.balance=Number(o.balance||0)+amt;o.transactions.push({date,type:'فاتورة مصروفات',ref,debit:amt,credit:0,balance:o.balance,note:x.note||x.category})});
 expenseDraft=[];
 renderExpenseDraft();renderExpenseInvoiceRecords();
 persist();toast('تم حفظ فاتورة المصروفات وترحيلها إلى الحسابات');
}
function expInvLedger(){
 expInvEnsure();
 return db.expenseInvoices.slice().sort((a,b)=>String(b.date).localeCompare(String(a.date))).flatMap(inv=>inv.lines.map(l=>({inv,l})));
}
function renderExpenseInvoiceRecords(){
 const body=document.getElementById('expenseInvoiceRows');if(!body)return;
 const rows=expInvLedger().slice(0,20);
 body.innerHTML=rows.map(({inv,l})=>`<tr><td>${expenseDateLabel(inv.date)}</td><td>${escapeHtml(inv.ref)}</td><td>${escapeHtml(l.category)}</td><td>${escapeHtml(whName(inv.dayId))}</td><td>${escapeHtml(l.note||'—')}</td><td>${money(l.amount)}</td></tr>`).join('')||'<tr><td colspan="6">لا توجد فواتير مصروفات</td></tr>';
}

let activeBranch='inv',activeBranchGroup=null,branchCustomerId=null;
function round2(x){return Math.round(Number(x||0)*100)/100}
function bCust(){return (db.customers||[]).find(x=>String(x.id)===String(branchCustomerId))}
function copiedGroups(c){ensureDayGroups();return db.dayGroups.filter(g=>(g.accountIds||[]).some(id=>String(id)===String(c.id)))}
function invsIn(c,g){c.dayInvoices=c.dayInvoices||[];return c.dayInvoices.filter(i=>(!g.start||i.date>=g.start)&&(!g.end||i.date<=g.end)).sort((a,b)=>String(a.date).localeCompare(String(b.date)))}
function calcTransfer(c,g){
 const t=(c.transfers||{})[g.id]||{};
 const rows=invsIn(c,g);
 const days={};rows.forEach(i=>{const d=days[i.date]||(days[i.date]={date:i.date,qty:0,buy:0,exp:0});d.qty+=Number(i.qty||0);d.buy+=Number(i.buy||0);d.exp+=Number(i.exp||0)});
 if(g.start&&g.end){let cur=new Date(g.start+'T00:00:00'),end=new Date(g.end+'T00:00:00');while(cur<=end){const k=cur.toISOString().slice(0,10);if(!days[k])days[k]={date:k,qty:0,buy:0,exp:0};cur.setDate(cur.getDate()+1)}}
 const dayRows=Object.values(days).sort((a,b)=>String(a.date).localeCompare(String(b.date)));
 const oldTotal=round2(dayRows.reduce((s,d)=>s+d.buy+d.exp,0));
 const oldPrice=Number(t.oldPrice||0),newPrice=Number(t.newPrice||0),rentRada=Number(t.rentRada||0),rentShip=Number(t.rentShip||0),weeklySale=Number(t.weeklySale||0);
 const exchange=oldPrice>0?Math.round(oldTotal/oldPrice*1e6)/1e6:0;
 const newTotal=round2(exchange*newPrice);
 const totalExpenses=round2(newTotal+rentRada+rentShip);
 const diff=round2(weeklySale-totalExpenses);
 const label=diff>1e-6?'ربح':diff<-1e-6?'خسارة':'متوازن';
 const qty=rows.reduce((s,i)=>s+Number(i.qty||0),0);
 return {t,dayRows,oldTotal,oldPrice,newPrice,rentRada,rentShip,weeklySale,exchange,newTotal,totalExpenses,diff,label,qty,gap:round2(weeklySale-newTotal)};
}

function backFromBranches(){const c=bCust();go('customers');accountKind='customer';activeAccountId=null;if(c){activeFolderId=c.folderId}renderAccountModule('customer')}
let activeCtl=null;
function branchBtnStyle(active){return `background:linear-gradient(#8B4513,#5C3317);color:#fff;border:2px solid ${active?'#E0A526':'#8B1E3F'};border-radius:14px;padding:18px 8px;font-weight:700;font-size:16px;cursor:pointer;`}

const BRANCH_NAMES={inv:'فرع الفواتير',trf:'فرع تحويل الشراء',ann:'فرع الكشف السنوي',ctl:'المتحكم'};
function updateBranchBar(c){
 const t=document.getElementById('branchTitle'),sub=document.getElementById('branchSub'),back=document.getElementById('branchBack');
 if(!t||!c)return;
 const g=activeBranch!=='ctl'&&activeBranchGroup?db.dayGroups.find(x=>String(x.id)===String(activeBranchGroup)):null;
 if(g){t.textContent=g.name;sub.textContent=BRANCH_NAMES[activeBranch]+' — '+dayGroupRangeText(g);back.onclick=closeBranchGroup}
 else if(activeBranch!=='ctl'){t.textContent=c.name;sub.textContent=BRANCH_NAMES[activeBranch];back.onclick=backToBranchHome}
 else{t.textContent=c.name;sub.textContent=BRANCH_NAMES[activeBranch]||'فروع الحساب';back.onclick=backFromBranches}
}
function renderBranches(){
 const c=bCust();if(!c)return;
 document.getElementById('branchTitle').textContent=c.name;
 document.getElementById('branchSub').textContent='فروع الحساب';
 const top=[['inv','الفواتير'],['trf','تحويل الشراء'],['ann','الكشف السنوي']];
 document.getElementById('branchNav').innerHTML=(activeBranchGroup||activeBranch!=='ctl')?'':`<div style="display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:12px">${top.map(([k,l])=>`<button onclick="setBranch('${k}')" style="${branchBtnStyle(activeBranch===k)}">${l}</button>`).join('')}</div>`;
 renderBranchBody();
}
function printHtmlBlock(title,el){
 if(!el)return;
 const clone=el.cloneNode(true);
 clone.querySelectorAll('button,.actions,select,script').forEach(n=>n.remove());
 clone.querySelectorAll('input').forEach(n=>{const t=document.createElement('span');t.textContent=n.value;n.replaceWith(t)});
 const w=window.open('','_blank');if(!w)return toast('اسمح بالنوافذ المنبثقة للطباعة');
 w.document.write(`<html dir="rtl"><meta charset="utf-8"><title>${escapeHtml(title)}</title><style>body{font-family:Tahoma,Arial;padding:20px;color:#111}h2,h3{margin:8px 0}table{width:100%;border-collapse:collapse;margin:8px 0}td,th{border:1px solid #bbb;padding:6px;text-align:right}@media print{body{padding:8px}}</style><h2>${escapeHtml(db.settings?.store||'')}</h2>${clone.innerHTML}<script>window.onload=function(){window.print()}<\/script></html>`);
 w.document.close();
}
function printBranchView(){
 const c=bCust();const el=document.getElementById('branchBody');
 printHtmlBlock(((c&&c.name)||'')+' — '+(BRANCH_NAMES[activeBranch]||''),el);
}
function printControlPage(){
 const c=bCust();const el=document.getElementById('controlPageBody');
 printHtmlBlock(((c&&c.name)||'')+' — '+(CTL_TITLES[activeCtl]||''),el);
}
let rtAccountId=null;
function closeRentTxn(){document.getElementById('rentTxnModal').classList.remove('show')}
function rtCustomersFor(gid){return (db.customers||[]).filter(c=>copiedGroups(c).some(x=>String(x.id)===String(gid)))}
function openRentTxn(){
 if(!activeAccountId)return toast('افتح حساب الإيجار أولاً');
 rtAccountId=activeAccountId;
 document.getElementById('rtGroup').innerHTML=(db.dayGroups||[]).map(g=>`<option value="${g.id}">${escapeHtml(g.name)} — ${dayGroupRangeText(g)}</option>`).join('')||'<option value="">لا توجد مجموعات أيام</option>';
 document.getElementById('rtType').value='ship';
 document.getElementById('rtTotal').value='';
 document.getElementById('rentTxnModal').dataset.gid='';
 document.getElementById('rentTxnModal').classList.add('show');
 rtRefresh();
}
function rtRefresh(){
 const modal=document.getElementById('rentTxnModal');
 const gid=document.getElementById('rtGroup').value;
 const g=(db.dayGroups||[]).find(x=>String(x.id)===String(gid));
 const box=document.getElementById('rtCustomers');
 if(!g){box.innerHTML='اختر مجموعة أيام';document.getElementById('rtPreview').innerHTML='';return}
 const changedGroup=modal.dataset.gid!==String(g.id);
 const prev=new Set([...box.querySelectorAll('input:checked')].map(i=>String(i.value)));
 modal.dataset.gid=String(g.id);
 const list=rtCustomersFor(g.id);
 box.innerHTML=list.length?list.map(c=>{const q=calcTransfer(c,g).qty;const chk=changedGroup?true:prev.has(String(c.id));return `<label style="display:flex;gap:8px;align-items:center;padding:4px 0;color:#111"><input type="checkbox" value="${c.id}" ${chk?'checked':''} onchange="rtRefresh()" style="width:auto"> ${escapeHtml(c.name)} <span class="muted">(${q} حبة)</span></label>`}).join(''):'لا توجد حسابات عملاء منسوخة لهذه المجموعة';
 const rows=rtAllocations();
 document.getElementById('rtPreview').innerHTML=rows.length?`<table><thead><tr><th>الحساب</th><th>عدد الحبة</th><th>المبلغ</th></tr></thead><tbody>${rows.map(r=>`<tr><td>${escapeHtml(r.name)}</td><td>${r.qty}</td><td>${money(r.amount)}</td></tr>`).join('')}</tbody><tfoot><tr><th>الجملة</th><th>${rows.reduce((s,r)=>s+r.qty,0)}</th><th>${money(rows.reduce((s,r)=>s+r.amount,0))}</th></tr></tfoot></table>`:'';
}
function rtAllocations(){
 const gid=document.getElementById('rtGroup')?.value;
 const g=(db.dayGroups||[]).find(x=>String(x.id)===String(gid));
 const total=Number(document.getElementById('rtTotal')?.value||0);
 if(!g||!(total>0))return [];
 const picked=[...document.querySelectorAll('#rtCustomers input:checked')].map(i=>String(i.value));
 const rows=rtCustomersFor(g.id).filter(c=>picked.includes(String(c.id))).map(c=>({customerId:c.id,name:c.name,qty:Number(calcTransfer(c,g).qty||0)})).filter(r=>r.qty>0);
 const totalQty=rows.reduce((s,r)=>s+r.qty,0);
 if(!totalQty)return [];
 let used=0;
 rows.forEach(r=>{r.amount=round2(total*r.qty/totalQty);used+=r.amount});
 const diff=round2(total-used);
 if(diff){const big=rows.reduce((a,b)=>b.amount>a.amount?b:a);big.amount=round2(big.amount+diff)}
 return rows;
}
function saveRentTxn(){
 const gid=document.getElementById('rtGroup').value;
 const g=(db.dayGroups||[]).find(x=>String(x.id)===String(gid));
 const total=Number(document.getElementById('rtTotal').value||0);
 const a=accData('rentOwner').accounts.find(x=>String(x.id)===String(rtAccountId));
 if(!g)return toast('اختر المجموعة');
 if(!a)return toast('افتح حساب الإيجار أولاً');
 if(!(total>0))return toast('أدخل المبلغ الكلي');
 const rows=rtAllocations();
 if(!rows.length)return toast('حدد حساباً واحداً على الأقل بكمية حبات');
 const type=document.getElementById('rtType').value==='rada'?'rada':'ship';
 const field=type==='rada'?'rentRada':'rentShip';
 rows.forEach(r=>{
  const cu=db.customers.find(x=>String(x.id)===String(r.customerId));if(!cu)return;
  cu.transfers=cu.transfers||{};
  const t=cu.transfers[g.id]=cu.transfers[g.id]||{};
  t[field]=round2(Number(t[field]||0)+r.amount);
 });
 a.transactions=a.transactions||[];
 const txn={id:'RE-'+Date.now(),date:g.end||todayKey(),type:type==='rada'?'خرج رداع':'خرج شحن',note:`${g.name} — من ${expenseDateLabel(g.start)} إلى ${expenseDateLabel(g.end)} — `+rows.map(r=>`عند ${r.name} ${r.qty} حبة ${money(r.amount)}`).join('، '),debit:total,credit:0,allocations:rows.map(r=>({customerId:r.customerId,qty:r.qty,amount:r.amount})),field,groupId:g.id};
 a.balance=round2(Number(a.balance||0)+total);
 txn.balance=a.balance;
 a.transactions.push(txn);
 persist();closeRentTxn();renderAccountModule('rentOwner');toast('تم تسجيل المعاملة وتوزيعها على الحسابات');
}
let remitState=null;
const REMIT_TITLES={supplier:'سند إرسال حوالة تسديد مورد',rentOwner:'سند ارسال حواله تسديد اجارات خرج',customer:'سند استلام من بياع',expense:'سند ارسال حواله تسديد مخروجات'};
function remitAccounts(kind){
 if(kind==='expense')return accData('expenseOwner').accounts||[];
 return accData(kind).accounts||[];
}
function openHawalaChoice(id){
 openSheet('حوالة',[{icon:'🧾',label:'تسديد مصروف',fn:()=>openRemit('expense',id)},{icon:'🏠',label:'تسديد اجارات خرج',fn:()=>openRemit('rentOwner',id)},{icon:'🏭',label:'تسديد مورد',fn:()=>openRemit('supplier',id)}]);
}
function openRemit(kind,boxId){
 const accounts=remitAccounts(kind);
 if(!accounts.length)return toast(kind==='expense'?'لا توجد حسابات للعمال والمواد بعد':kind==='customer'?'لا توجد حسابات بياعين بعد':kind==='rentOwner'?'لا توجد حسابات اجارات خرج بعد':'لا توجد حسابات موردين بعد');
 const boxes=(db.cashboxes||[]).filter(b=>cbScopeOf(b)==='main');
 const base=db.settings.currency;
 remitState={kind,scope:'main',accountId:'',boxId:boxes[0]?String(boxes[0].id):'',cur:base,date:todayKey(),sender:'',receiver:'',ref:'',dest:'',photo:'',picked:[base],rows:{}};
 const pb=boxId!=null&&(db.cashboxes||[]).find(b=>String(b.id)===String(boxId));if(pb){remitState.scope=cbScopeOf(pb);remitState.boxId=String(pb.id)}
 renderRemit();
 document.getElementById('remitModal').classList.add('show');
}
function remitCurrency(name){if(!remitState)return;remitState.cur=name;remitState.picked=[name];renderRemit()}
function remitScope(sc){if(!remitState)return;remitState.scope=sc;const first=(db.cashboxes||[]).find(b=>cbScopeOf(b)===sc);remitState.boxId=first?String(first.id):'';renderRemit()}
function closeRemit(){remitState=null;document.getElementById('remitModal').classList.remove('show')}
function remitSet(k,v){if(remitState)remitState[k]=v}
function remitRow(name,k,v){if(!remitState)return;remitState.rows[name]=remitState.rows[name]||{};remitState.rows[name][k]=v;remitTotalUpdate()}

function remitTotalUpdate(){const el=document.getElementById('remitTotal');if(el)el.textContent=money(remitTotal())}
function remitTotal(){if(!remitState)return 0;return round2(remitLines().reduce((s,l)=>s+l.amount*l.rate,0))}
function remitLines(){
 if(!remitState)return [];
 const base=db.settings.currency;
 return (db.currencies||[]).filter(c=>remitState.picked.includes(c.name)).map(c=>{const r=remitState.rows[c.name]||{};const isBase=c.name===base;return {name:c.name,amount:Number(r.amount||0),rate:isBase?1:Number(r.rate??c.rate??1)}}).filter(l=>l.amount>0);
}
function remitPhoto(file){
 if(!file||!remitState)return;
 const fr=new FileReader();
 fr.onload=()=>{const img=new Image();img.onload=()=>{const m=800/Math.max(img.width,img.height,1);const c=document.createElement('canvas');c.width=Math.round(img.width*Math.min(1,m));c.height=Math.round(img.height*Math.min(1,m));c.getContext('2d').drawImage(img,0,0,c.width,c.height);remitState.photo=c.toDataURL('image/jpeg',0.7);renderRemit();toast('تم إرفاق الصورة')};img.src=fr.result};
 fr.readAsDataURL(file);
}
function renderRemit(){
 const st=remitState;if(!st)return;
 const base=db.settings.currency,box=db.cashboxes.find(b=>String(b.id)===String(st.boxId));
 const accounts=remitAccounts(st.kind);
 const accOpts='<option value="">اختر الحساب</option>'+accounts.map(a=>`<option value="${a.id}" ${String(a.id)===String(st.accountId)?'selected':''}>${escapeHtml(a.name)}</option>`).join('');
 const scopeBoxes=(db.cashboxes||[]).filter(b=>cbScopeOf(b)===st.scope);const boxOpts=scopeBoxes.map(b=>`<option value="${b.id}" ${String(b.id)===String(st.boxId)?'selected':''}>${escapeHtml(b.name)}</option>`).join('')||'<option value="">لا توجد صناديق في هذا الموقع</option>';
 const curOpts=(db.currencies||[]).map(c=>`<option value="${escapeHtml(c.name)}" ${c.name===st.cur?'selected':''}>${escapeHtml(c.name)}</option>`).join('');
 const rows=(db.currencies||[]).filter(c=>st.picked.includes(c.name)).map(c=>{const isBase=c.name===base,r=st.rows[c.name]||{},bal=box?boxCurrencyBalance(box.id,c.name):0,nm=escapeHtml(c.name);return `<tr><td><b>${nm}</b><div class="muted">الرصيد: ${fmtN(bal)}</div></td><td><input type="number" min="0" step="0.01" value="${r.amount??''}" placeholder="0" oninput="remitRow('${nm}','amount',this.value)"></td><td>${isBase?'<span class="muted">1</span>':`<input type="number" min="0" step="0.0001" value="${r.rate??c.rate??1}" oninput="remitRow('${nm}','rate',this.value)">`}</td></tr>`}).join('');
 document.getElementById('remitModal').innerHTML=`<div class="remit-sheet">
 <div class="remit-head"><strong>${REMIT_TITLES[st.kind]}</strong><button type="button" onclick="closeRemit()" aria-label="إغلاق">✕</button></div>
 <div class="remit-body">
  <div class="remit-scope"><button type="button" class="${st.scope==='main'?'on':''}" onclick="remitScope('main')">الصرافين شمال</button><button type="button" class="${st.scope==='south'?'on':''}" onclick="remitScope('south')">الصرافين جنوب</button></div>
  <div class="remit-grid">
   <div class="remit-field"><label>الحساب</label><select onchange="remitSet('accountId',this.value)">${accOpts}</select></div>
   <div class="remit-field"><label>الصندوق</label><select onchange="remitSet('boxId',this.value);renderRemit()">${boxOpts}</select></div>
   <div class="remit-field"><label>اسم المرسل</label><input value="${escapeHtml(st.sender)}" oninput="remitSet('sender',this.value)"></div>
   <div class="remit-field"><label>اسم المستلم</label><input value="${escapeHtml(st.receiver)}" oninput="remitSet('receiver',this.value)"></div>
   <div class="remit-field"><label>رقم الحوالة</label><input value="${escapeHtml(st.ref)}" oninput="remitSet('ref',this.value)"></div>
   <div class="remit-field"><label>جهة الحوالة</label><input value="${escapeHtml(st.dest)}" oninput="remitSet('dest',this.value)"></div>
  </div>
  <div class="remit-top">
   <label class="remit-photo">📷 صورة<input type="file" accept="image/*" capture="environment" style="display:none" onchange="remitPhoto(this.files[0])"></label>
   <div class="remit-field"><label>التاريخ</label><input type="date" value="${st.date}" onchange="remitSet('date',this.value)"></div>
  </div>
  ${st.photo?'<div class="muted" style="margin-top:6px">✔ الصورة مرفقة</div>':''}
  <div class="remit-field" style="margin:12px 0"><label>العملة المحول فيها</label><select onchange="remitCurrency(this.value)">${curOpts}</select></div>
  <table class="remit-table"><thead><tr><th>العملة</th><th>المبلغ</th><th>سعر البيع</th></tr></thead><tbody>${rows||'<tr><td colspan="3">اختر عملة واحدة على الأقل</td></tr>'}</tbody></table>
  <div class="remit-total">الإجمالي (${escapeHtml(base)}): <b id="remitTotal">${money(remitTotal())}</b></div>
 </div>
 <div class="remit-foot"><button type="button" class="secondary" onclick="closeRemit()">إلغاء</button><button type="button" class="remit-save" onclick="saveRemit()">حفظ</button></div>
</div>`;
}
function saveRemit(){
 const st=remitState;if(!st)return;
 const a=remitAccounts(st.kind).find(x=>String(x.id)===String(st.accountId));
 const box=db.cashboxes.find(b=>String(b.id)===String(st.boxId));
 if(!a)return toast('اختر الحساب');
 if(!box||cbScopeOf(box)!==st.scope)return toast('اختر الصندوق من الموقع المحدد');
 if(!st.date)return toast('اختر التاريخ');
 const lines=remitLines();if(!lines.length)return toast('أدخل مبلغاً في عملة واحدة على الأقل');
 const total=remitTotal();if(!(total>0))return toast('تحقق من المبلغ');
 const detail=st.kind==='customer'?`${st.sender||'—'} — ${st.dest||'—'}\n${st.receiver||'—'} — ${st.ref||'—'}\n${lines.map(l=>`${l.name} ${l.amount} × ${l.rate}`).join('، ')}`:`${st.ref?'حوالة '+st.ref:'حوالة'}${st.sender?' من '+st.sender:''}${st.receiver?' إلى '+st.receiver:''}${st.dest?' — '+st.dest:''} — `+lines.map(l=>`${l.name} ${l.amount}×${l.rate}`).join('، ');
 const isPay=st.kind!=='customer';
 if(isPay&&total>cashboxBalance(box.id))return toast('رصيد الصندوق غير كافٍ');
 if(false&&st.kind==='expense'){
  const id=Date.now();
  db.operatingExpenses.push({id,date:st.date,time:'',category:a.name,accountId:a.id,amount:total,boxId:box.id,beneficiary:st.receiver||'',ref:st.ref||'',note:detail,receipt:st.photo||null});
  db.cash.push({date:st.date,type:'مصروف تشغيلي',ref:id+' - '+a.name+(st.receiver?' - '+st.receiver:''),amount:-total,boxId:box.id,expenseId:id});
 }else{
  a.balance=round2(Number(a.balance||0)+(isPay?-total:total));
  a.transactions=a.transactions||[];
  a.transactions.push({date:st.date,type:isPay?'تسديد':'حوالات المبيعات',kind:isPay?undefined:'sales',ref:detail,note:detail,debit:isPay?0:total,credit:isPay?total:0,balance:a.balance,receipt:st.photo||null});
  db.cash.push({date:st.date,type:isPay?'صرف':'حوالات المبيعات',ref:(isPay?'سداد لـ ':'استلام من بياع ')+a.name+' - '+detail,amount:isPay?-total:total,boxId:box.id,receipt:st.photo||null});
 }
 persist();
 const kind=st.kind;closeRemit();
 renderAccountModule(kind==='expense'?'expenseOwner':kind);
 renderCashboxes();if(document.body.classList.contains('cashbox-detail-active')&&activeCashboxId)openCashboxDetail(activeCashboxId);
 toast('تم حفظ السند');
}

// ===== تحويل بين صرافين الشمال والجنوب (من صندوق إلى صندوق) =====
let xferState=null;
function xferScopeFrom(){return xferState.dir==='ns'?'main':'south'}
function xferScopeTo(){return xferState.dir==='ns'?'south':'main'}
function xferBoxes(sc){return (db.cashboxes||[]).filter(b=>cbScopeOf(b)===sc)}
function openXfer(boxId){
 if(!xferBoxes('main').length||!xferBoxes('south').length)return toast('أضف صندوقاً واحداً على الأقل في الصرافين شمال وجنوب');
 const base=db.settings.currency;
 xferState={dir:'ns',fromId:'',toId:'',date:todayKey(),sender:'',receiver:'',ref:'',dest:'',fee:'',photo:'',picked:[base],rows:{}};
 xferState.fromId=String(xferBoxes('main')[0].id);xferState.toId=String(xferBoxes('south')[0].id);
 const pb=boxId!=null&&(db.cashboxes||[]).find(b=>String(b.id)===String(boxId));if(pb){xferState.dir=cbScopeOf(pb)==='main'?'ns':'sn';xferState.fromId=String(pb.id);xferState.toId=String(xferBoxes(xferScopeTo())[0].id)}
 renderXfer();document.getElementById('xferModal').classList.add('show');
}
function closeXfer(){xferState=null;document.getElementById('xferModal').classList.remove('show')}
function xferDir(d){if(!xferState)return;xferState.dir=d;xferState.fromId=String(xferBoxes(xferScopeFrom())[0]?.id||'');xferState.toId=String(xferBoxes(xferScopeTo())[0]?.id||'');renderXfer()}
function xferSet(k,v){if(!xferState)return;xferState[k]=v;if(k==='fee')xferTotalUpdate()}
function xferPickBox(k,v){if(!xferState)return;xferState[k]=v;renderXfer()}
function xferCurrency(name){if(!xferState||!name)return;xferState.picked=[name];renderXfer()}
function xferToggle(name){if(!xferState)return;const i=xferState.picked.indexOf(name);if(i>=0)xferState.picked.splice(i,1);else xferState.picked.push(name);renderXfer()}
function xferRow(name,k,v){if(!xferState)return;xferState.rows[name]=xferState.rows[name]||{};xferState.rows[name][k]=v;xferTotalUpdate()}
function xferLines(){
 if(!xferState)return [];const base=db.settings.currency;
 return (db.currencies||[]).filter(c=>xferState.picked.includes(c.name)).map(c=>{const r=xferState.rows[c.name]||{},isBase=c.name===base;return {name:c.name,base:isBase,amount:Number(r.amount||0),rate:isBase?1:Number(r.rate??c.rate??1)}}).filter(l=>l.amount>0);
}
function xferTotal(){if(!xferState)return 0;return round2(xferLines().reduce((s,l)=>s+l.amount*l.rate,0)+(Number(xferState.fee)||0))}
function xferTotalUpdate(){const el=document.getElementById('xferTotal');if(el)el.textContent=money(xferTotal())}
function xferPhoto(file){
 if(!file||!xferState)return;
 const fr=new FileReader();
 fr.onload=()=>{const img=new Image();img.onload=()=>{const m=800/Math.max(img.width,img.height,1);const c=document.createElement('canvas');c.width=Math.round(img.width*Math.min(1,m));c.height=Math.round(img.height*Math.min(1,m));c.getContext('2d').drawImage(img,0,0,c.width,c.height);xferState.photo=c.toDataURL('image/jpeg',0.7);renderXfer();toast('تم إرفاق الصورة')};img.src=fr.result};
 fr.readAsDataURL(file);
}
function renderXfer(){
 const st=xferState;if(!st)return;
 const base=db.settings.currency,from=db.cashboxes.find(b=>String(b.id)===String(st.fromId));
 const opts=(sc,sel)=>xferBoxes(sc).map(b=>`<option value="${b.id}" ${String(b.id)===String(sel)?'selected':''}>${escapeHtml(b.name)}</option>`).join('')||'<option value="">لا توجد صناديق</option>';
 const chips=(db.currencies||[]).map(c=>`<button type="button" class="remit-chip ${st.picked.includes(c.name)?'on':''}" data-cur="${escapeHtml(c.name)}" onclick="xferToggle(this.dataset.cur)">${escapeHtml(c.name)}</button>`).join('');
 const rows=(db.currencies||[]).filter(c=>st.picked.includes(c.name)).map(c=>{const isBase=c.name===base,r=st.rows[c.name]||{},bal=from?boxCurrencyBalance(from.id,c.name):0,nm=escapeHtml(c.name);return `<tr><td><b>${nm}</b><div class="muted">الرصيد: ${fmtN(bal)}</div></td><td><input type="number" min="0" step="0.01" value="${r.amount??''}" placeholder="0" oninput="xferRow('${nm}','amount',this.value)"></td><td>${isBase?'<span class="muted">1</span>':`<input type="number" min="0" step="0.0001" value="${r.rate??c.rate??1}" oninput="xferRow('${nm}','rate',this.value)">`}</td></tr>`}).join('');
 document.getElementById('xferModal').innerHTML=`<div class="remit-sheet">
 <div class="remit-head"><strong>سند تحويل بين صرافين الشمال والجنوب</strong><button type="button" onclick="closeXfer()" aria-label="إغلاق">✕</button></div>
 <div class="remit-body">
  <div class="remit-scope"><button type="button" class="${st.dir==='ns'?'on':''}" onclick="xferDir('ns')">من شمال إلى جنوب</button><button type="button" class="${st.dir==='sn'?'on':''}" onclick="xferDir('sn')">من جنوب إلى شمال</button></div>
  <div class="remit-top">
   <label class="remit-photo">📷 صورة<input type="file" accept="image/*" capture="environment" style="display:none" onchange="xferPhoto(this.files[0])"></label>
   <div class="remit-field"><label>التاريخ</label><input type="date" value="${st.date}" onchange="xferSet('date',this.value)"></div>
  </div>
  ${st.photo?'<div class="muted" style="margin-top:6px">✔ الصورة مرفقة</div>':''}
  <div class="remit-grid" style="margin-top:12px">
   <div class="remit-field"><label>من صندوق (${st.dir==='ns'?'الصرافين شمال':'الصرافين جنوب'})</label><select onchange="xferPickBox('fromId',this.value)">${opts(xferScopeFrom(),st.fromId)}</select></div>
   <div class="remit-field"><label>إلى صندوق (${st.dir==='ns'?'الصرافين جنوب':'الصرافين شمال'})</label><select onchange="xferPickBox('toId',this.value)">${opts(xferScopeTo(),st.toId)}</select></div>
   <div class="remit-field"><label>اسم المرسل</label><input value="${escapeHtml(st.sender)}" oninput="xferSet('sender',this.value)"></div>
   <div class="remit-field"><label>اسم المستلم</label><input value="${escapeHtml(st.receiver)}" oninput="xferSet('receiver',this.value)"></div>
   <div class="remit-field"><label>رقم الحوالة</label><input value="${escapeHtml(st.ref)}" oninput="xferSet('ref',this.value)"></div>
   <div class="remit-field"><label>جهة الحوالة</label><input value="${escapeHtml(st.dest)}" oninput="xferSet('dest',this.value)"></div>
  </div>
  <div class="remit-field" style="margin-top:12px"><label>اختيار العملة</label><select onchange="xferCurrency(this.value)"><option value="">— اختر العملة —</option>${(db.currencies||[]).map(c=>`<option value="${escapeHtml(c.name)}" ${st.picked.length===1&&st.picked[0]===c.name?'selected':''}>${escapeHtml(c.name)}</option>`).join('')}</select></div>
  <div class="remit-chips">${chips}</div>
  <table class="remit-table"><thead><tr><th>العملة</th><th>المبلغ</th><th>سعر البيع</th></tr></thead><tbody>${rows||'<tr><td colspan="3">اختر عملة واحدة على الأقل</td></tr>'}</tbody></table>
  <div class="remit-grid" style="margin-top:12px">
   <div class="remit-field"><label>مبلغ العمولة (${escapeHtml(base)}) — تُخصم من الصندوق المرسِل</label><input type="number" min="0" step="0.01" value="${st.fee}" oninput="xferSet('fee',this.value)"></div>
   <div class="remit-total" style="margin:0;align-self:end">ناتج الصرف + العمولة<br><b id="xferTotal">${money(xferTotal())}</b></div>
  </div>
 </div>
 <div class="remit-foot"><button type="button" class="secondary" onclick="closeXfer()">إلغاء</button><button type="button" class="remit-save" onclick="saveXfer()">حفظ</button></div>
</div>`;
}
function saveXfer(){
 const st=xferState;if(!st)return;
 const from=db.cashboxes.find(b=>String(b.id)===String(st.fromId)),to=db.cashboxes.find(b=>String(b.id)===String(st.toId));
 if(!from||cbScopeOf(from)!==xferScopeFrom())return toast('اختر الصندوق المرسِل');
 if(!to||cbScopeOf(to)!==xferScopeTo())return toast('اختر الصندوق المستلِم');
 if(!st.date)return toast('اختر التاريخ');
 const lines=xferLines();if(!lines.length)return toast('أدخل مبلغاً في عملة واحدة على الأقل');
 const base=db.settings.currency,fee=Number(st.fee)||0;
 for(const l of lines){let need=l.amount;if(l.base)need+=fee;if(need>boxCurrencyBalance(from.id,l.name)+1e-9)return toast('رصيد '+l.name+' في الصندوق المرسِل غير كافٍ')}
 if(fee>0&&!lines.some(l=>l.base)&&fee>baseCashOf(from.id)+1e-9)return toast('رصيد '+base+' غير كافٍ للعمولة');
 const fromLbl=st.dir==='ns'?'شمال':'جنوب',toLbl=st.dir==='ns'?'جنوب':'شمال';
 const detail=[st.ref.trim()&&'حوالة '+st.ref.trim(),st.sender.trim()&&'من: '+st.sender.trim(),st.receiver.trim()&&'إلى: '+st.receiver.trim(),st.dest.trim()&&'عبر: '+st.dest.trim()].filter(Boolean).join(' - ');
 const outRef='إلى '+to.name+' ('+toLbl+')'+(detail?' - '+detail:''),inRef='من '+from.name+' ('+fromLbl+')'+(detail?' - '+detail:'');
 const rc=st.photo?{receipt:st.photo}:{};
 lines.forEach(l=>{
  if(l.base){
   db.cash.push({date:st.date,type:'تحويل بين الصرافين صادر',ref:outRef,currency:l.name,amount:-l.amount,boxId:from.id,...rc},{date:st.date,type:'تحويل بين الصرافين وارد',ref:inRef,currency:l.name,amount:l.amount,boxId:to.id,...rc});return}
  const lot=currencyLotsFor(from.id,l.name),cost=lot.rate*l.amount;
  db.cash.push({date:st.date,type:'تحويل بين الصرافين صادر',ref:outRef+' — '+l.name+' ×'+l.rate,currency:l.name,units:-l.amount,amount:-cost,cost,boxId:from.id,...rc},{date:st.date,type:'تحويل بين الصرافين وارد',ref:inRef+' — '+l.name+' ×'+l.rate,currency:l.name,units:l.amount,amount:cost,cost,boxId:to.id,...rc});
 });
 if(fee>0)db.cash.push({date:st.date,type:'عمولة تحويل بين الصرافين',ref:outRef,currency:base,amount:-fee,boxId:from.id});
 persist();closeXfer();renderCashboxes();if(document.body.classList.contains('cashbox-detail-active')&&activeCashboxId)openCashboxDetail(activeCashboxId);toast('تم حفظ سند التحويل بين الصرافين');
}
let ledgerSel=new Set();
let lpTimer=null,lpStart=null,lpFired=false;
document.addEventListener('pointerdown',e=>{lpFired=false;clearTimeout(lpTimer);lpTimer=null;const el=e.target.closest&&e.target.closest('[data-lp]');if(!el)return;lpStart={x:e.clientX,y:e.clientY};lpTimer=setTimeout(()=>{lpTimer=null;lpFired=true;if(navigator.vibrate)navigator.vibrate(15);lpHandle(el)},480)},{passive:true});
['pointerup','pointercancel'].forEach(t=>document.addEventListener(t,()=>{clearTimeout(lpTimer);lpTimer=null;if(lpFired)setTimeout(()=>{lpFired=false},250)},true));
document.addEventListener('pointermove',e=>{if(lpTimer&&lpStart&&Math.hypot(e.clientX-lpStart.x,e.clientY-lpStart.y)>10){clearTimeout(lpTimer);lpTimer=null}},{passive:true});
document.addEventListener('click',e=>{if(lpFired){lpFired=false;e.preventDefault();e.stopPropagation()}},true);
document.addEventListener('contextmenu',e=>{if(e.target.closest&&e.target.closest('[data-lp]'))e.preventDefault()});
function lpHandle(el){const k=el.dataset.kind,id=el.dataset.id;if(el.dataset.lp==='day')return openDayActionSheet(id);if(el.dataset.lp==='dgroup')return openDayGroupActionSheet(id);if(el.dataset.lp==='folder')return openAccountFolderModal(k,id);if(el.dataset.lp==='account')return openAccountActionSheet(k,id);if(el.dataset.lp==='txn')return openTxnActionSheet(accountKind,Number(el.dataset.idx))}
function openSheet(title,items){document.getElementById('lpSheetTitle').textContent=title;const list=document.getElementById('lpSheetList');list.innerHTML=items.map((it,i)=>`<button class="${it.danger?'danger':''}" data-i="${i}"><span>${it.icon||''}</span><span>${it.label}</span></button>`).join('');list.onclick=e=>{const b=e.target.closest('button[data-i]');if(!b)return;const it=items[+b.dataset.i];closeAccountModal('lpSheet');it.fn()};document.getElementById('lpSheet').classList.add('show')}
function ledgerAcc(){return accData(accountKind).accounts.find(x=>String(x.id)===String(activeAccountId))}
function recomputeLedger(a){a.transactions=a.transactions||[];const tx=a.transactions;const net=tx.reduce((v,t)=>v+Number(t.debit||0)-Number(t.credit||0),0);let run=Number(a.balance||0)-net;tx.map((t,i)=>({t,i})).sort((x,y)=>String(x.t.date).localeCompare(String(y.t.date))||x.i-y.i).forEach(({t})=>{run+=Number(t.debit||0)-Number(t.credit||0);t.balance=run})}
function txnRemove(a,idx){const set=new Set(idx);a.transactions=(a.transactions||[]).filter((t,i)=>{if(!set.has(i))return true;a.balance=Number(a.balance||0)-(Number(t.debit||0)-Number(t.credit||0));return false})}
function finishLedger(msg,accs=[ledgerAcc()]){accs.forEach(x=>x&&recomputeLedger(x));ledgerSel=new Set();persist();renderAccountModule(accountKind);toast(msg)}
function ledgerTap(i){if(!ledgerSel.size)return;ledgerSel.has(i)?ledgerSel.delete(i):ledgerSel.add(i);renderAccountModule(accountKind)}
function ledgerSelAll(){const a=ledgerAcc();if(!a)return;ledgerSel=new Set((a.transactions||[]).map((t,i)=>i));renderAccountModule(accountKind)}
function ledgerClear(){ledgerSel=new Set();renderAccountModule(accountKind)}
function ledgerBarHtml(){return `<div class="ledger-selbar"><strong>محدد: ${ledgerSel.size}</strong><button onclick="ledgerSelAll()">تحديد الكل</button><button onclick="ledgerBulk('move')">📂 نقل</button><button onclick="ledgerBulk('copy')">⎘ نسخ</button><button class="danger" onclick="ledgerBulk('delete')">🗑 حذف</button><button onclick="ledgerClear()">إلغاء</button></div>`}
function ledgerBulk(op){const a=ledgerAcc();if(!a||!ledgerSel.size)return;const idx=[...ledgerSel].sort((x,y)=>x-y);if(op==='delete'){if(!confirm('حذف '+idx.length+' معاملة؟'))return;txnRemove(a,idx);return finishLedger('تم حذف المعاملات',[a])}pickAccountFor(accountKind,a.id,op,idx)}
function pickAccountFor(kind,srcId,op,idx){const {accounts}=accData(kind);const src=accounts.find(x=>String(x.id)===String(srcId));if(!src)return;const targets=accounts.filter(x=>String(x.id)!==String(srcId));if(!targets.length)return toast('لا توجد حسابات أخرى');openSheet(op==='copy'?'نسخ إلى حساب':'نقل إلى حساب',targets.map(t=>({icon:'👤',label:t.name,fn:()=>txnTransfer(kind,src,t,idx,op)})))}
function txnTransfer(kind,src,dst,idx,op){const picked=idx.map(i=>(src.transactions||[])[i]).filter(Boolean);if(!picked.length)return;const delta=picked.reduce((v,t)=>v+Number(t.debit||0)-Number(t.credit||0),0);const copies=picked.map(t=>JSON.parse(JSON.stringify(t)));if(op==='move')txnRemove(src,idx);dst.transactions=dst.transactions||[];dst.transactions.push(...copies);dst.balance=Number(dst.balance||0)+delta;finishLedger(op==='copy'?'تم نسخ المعاملة':'تم نقل المعاملة',[src,dst])}
function openTxnActionSheet(kind,idx){const a=ledgerAcc();const t=a&&(a.transactions||[])[idx];if(!t)return;accountKind=kind;openSheet(`${t.type||'معاملة'} — ${money(Math.abs(Number(t.debit||0)-Number(t.credit||0)))}`,[
 {icon:'🖨',label:'طباعة سند المعاملة',fn:()=>printTxnVoucher(a,t)},
 {icon:'✎',label:'تعديل المعاملة',fn:()=>editTxn(kind,idx)},
 {icon:'☑',label:'تحديد المعاملة',fn:()=>{ledgerSel.add(idx);renderAccountModule(kind)}},
 {icon:'▣',label:'تحديد الكل في الحساب الحالي',fn:()=>ledgerSelAll()},
 {icon:'🖼',label:'إضافة صورة للمعاملة',fn:()=>attachTxnPhoto(idx)},
 {icon:'📂',label:'نقل المعاملة إلى حساب آخر',fn:()=>pickAccountFor(kind,a.id,'move',[idx])},
 {icon:'⎘',label:'نسخ المعاملة إلى حساب آخر',fn:()=>pickAccountFor(kind,a.id,'copy',[idx])},
 {icon:'🗑',label:'حذف المعاملة',danger:true,fn:()=>{if(confirm('حذف هذه المعاملة؟')){txnRemove(a,[idx]);finishLedger('تم حذف المعاملة',[a])}}}
])}
function setTxnEditMode(on){const m=document.getElementById('accountTxnModal');['accountTxnType','accountTxnAmount','accountTxnBox'].forEach(id=>{const e=document.getElementById(id);if(e)e.disabled=on});if(on===false)delete m.dataset.editTxn}
function editTxn(kind,idx){const a=ledgerAcc();const t=a&&(a.transactions||[])[idx];if(!t)return;accountKind=kind;openAccountTxn(kind,t.debit?'debit':'credit');setTxnEditMode(true);const m=document.getElementById('accountTxnModal');m.dataset.editTxn=String(idx);document.getElementById('accountTxnTitle').textContent='تعديل المعاملة (التاريخ والبيان)';document.getElementById('accountTxnType').value=t.debit?'debit':'credit';document.getElementById('accountTxnAmount').value=Math.abs(Number(t.debit||0)-Number(t.credit||0));document.getElementById('accountTxnDate').value=t.date||'';document.getElementById('accountTxnNote').value=t.note||''}
function saveTxnEdit(){const m=document.getElementById('accountTxnModal');const a=ledgerAcc();const t=a&&(a.transactions||[])[Number(m.dataset.editTxn)];if(!t)return toast('تعذر العثور على المعاملة');const d=val('accountTxnDate');if(!d)return toast('أدخل التاريخ');t.date=d;t.note=val('accountTxnNote').trim()||'معاملة حساب';recomputeLedger(a);closeAccountModal('accountTxnModal');setTxnEditMode(false);persist();renderAccountModule(accountKind);toast('تم تعديل المعاملة')}
function printTxnVoucher(a,t){const w=window.open('','_blank');if(!w)return toast('اسمح بالنوافذ المنبثقة للطباعة');w.document.write(`<html dir="rtl"><meta charset="utf-8"><title>سند معاملة</title><style>body{font-family:Tahoma;padding:24px}table{width:100%;border-collapse:collapse}td{border:1px solid #bbb;padding:10px}</style><h2>${escapeHtml(db.settings.store||'')}</h2><h3>سند معاملة — ${escapeHtml(a.name)}</h3><table><tr><td>النوع</td><td>${escapeHtml(t.type||'')}</td></tr><tr><td>المبلغ</td><td>${money(Math.abs(Number(t.debit||0)-Number(t.credit||0)))}</td></tr><tr><td>البيان</td><td>${escapeHtml(t.note||t.ref||'—')}</td></tr><tr><td>التاريخ</td><td>${escapeHtml(t.date||'—')}</td></tr><tr><td>الرصيد بعد المعاملة</td><td>${money(t.balance)}</td></tr></table><script>window.print()<\/script></html>`);w.document.close()}
function attachTxnPhoto(idx){const inp=document.createElement('input');inp.type='file';inp.accept='image/*';inp.onchange=()=>{const f=inp.files&&inp.files[0];if(!f)return;const fr=new FileReader();fr.onload=()=>{const img=new Image();img.onload=()=>{const m=800/Math.max(img.width,img.height,1);const c=document.createElement('canvas');c.width=Math.round(img.width*Math.min(1,m));c.height=Math.round(img.height*Math.min(1,m));c.getContext('2d').drawImage(img,0,0,c.width,c.height);const a=ledgerAcc();if(a&&a.transactions[idx]){a.transactions[idx].photo=c.toDataURL('image/jpeg',0.7);persist();renderAccountModule(accountKind);toast('تم إرفاق الصورة')}};img.src=fr.result};fr.readAsDataURL(f)};inp.click()}
function showTxnPhoto(idx){const a=ledgerAcc();const p=a&&a.transactions[idx]&&a.transactions[idx].photo;if(!p)return;const w=window.open('','_blank');if(w)w.document.write('<img src="'+p+'" style="max-width:100%">')}
function openAccountActionSheet(kind,id){const {accounts}=accData(kind);const a=accounts.find(x=>String(x.id)===String(id));if(!a)return;accountKind=kind;const items=[{icon:'✎',label:'تعديل الحساب',fn:()=>editAccount(kind,a.id)}];if(kind!=='customer')items.push({icon:'🗑',label:'حذف الحساب',danger:true,fn:()=>deleteAccountItem(kind,a.id)});items.push({icon:'🖨',label:'طباعة كشف للفترة المحددة',fn:()=>printAccountLedger(kind,a.id)},{icon:'✔',label:'طباعة مصادقة حساب للفترة المحددة',fn:()=>printAccountLedger(kind,a.id)});if(kind!=='customer')items.push({icon:'⎘',label:'نسخ الحساب إلى مجلد آخر',fn:()=>pickFolderFor(kind,a.id,'copy')},{icon:'📁',label:'نقل الحساب إلى مجلد آخر',fn:()=>pickFolderFor(kind,a.id,'move')});openSheet(a.name,items)}
function deleteAccountItem(kind,id){const {accounts}=accData(kind);const i=accounts.findIndex(x=>String(x.id)===String(id));if(i<0)return;if(!confirm('حذف الحساب "'+accounts[i].name+'" وكل معاملاته؟'))return;accounts.splice(i,1);if(String(activeAccountId)===String(id))activeAccountId=null;persist();renderAccountModule(kind);toast('تم حذف الحساب')}
function pickFolderFor(kind,id,mode){const {folders,accounts}=accData(kind);const a=accounts.find(x=>String(x.id)===String(id));if(!a)return;const others=folders.filter(f=>String(f.id)!==String(a.folderId));if(!others.length)return toast('لا توجد مجلدات أخرى');openSheet(mode==='copy'?'نسخ الحساب إلى مجلد':'نقل الحساب إلى مجلد',others.map(f=>({icon:'📁',label:f.name,fn:()=>{if(mode==='move'){a.folderId=f.id}else{const c=JSON.parse(JSON.stringify(a));c.id=Date.now()*1000+Math.floor(Math.random()*1000);c.folderId=f.id;accounts.push(c)}persist();renderAccountModule(kind);toast(mode==='move'?'تم نقل الحساب':'تم نسخ الحساب')}})))}
function deleteAccountFolder(){const m=document.getElementById('accountFolderModal');const id=m.dataset.editId;if(!id)return;const {folders,accounts}=accData(accountKind);if(accounts.some(a=>String(a.folderId)===String(id)))return toast('انقل حسابات المجلد أو احذفها أولاً');if(!confirm('حذف المجلد؟'))return;const i=folders.findIndex(f=>String(f.id)===String(id));if(i>=0)folders.splice(i,1);activeFolderId=null;closeAccountModal('accountFolderModal');persist();renderAccountModule(accountKind);toast('تم حذف المجلد')}

let ledgerView={cur:0,sort:'date',dir:'desc',period:'all',carry:false,offset:0};
const ACC_KIND_LABEL={customer:'عميل',supplier:'مورد',expenseOwner:'صاحب حساب',rentOwner:'حساب إجار'};
function ledgerSet(k,v){ledgerView[k]=v;if(k==='period')ledgerView.offset=0;renderAccountModule(accountKind)}
function ledgerNav(d){ledgerView.offset+=d;renderAccountModule(accountKind)}
function ledgerRange(){const v=ledgerView;if(v.period==='all')return null;const now=new Date();const pad=n=>String(n).padStart(2,'0');if(v.period==='month'){const d=new Date(now.getFullYear(),now.getMonth()+v.offset,1);const y=d.getFullYear(),m=d.getMonth()+1;const e=new Date(y,m,1);return {start:`${y}-${pad(m)}-01`,end:`${e.getFullYear()}-${pad(e.getMonth()+1)}-01`,label:`${y}-${pad(m)}`}}const y=now.getFullYear()+v.offset;return {start:`${y}-01-01`,end:`${y+1}-01-01`,label:String(y)}}
function verifyAccount(kind,id){const a=accData(kind).accounts.find(x=>String(x.id)===String(id));if(!a)return;if(a.verifiedAt){delete a.verifiedAt;toast('تم إلغاء المصادقة')}else{a.verifiedAt=todayKey();toast('تمت مصادقة الحساب')}persist();renderAccountModule(kind)}
function openLedgerAddSheet(kind){openSheet('معاملة جديدة',[{icon:'＋',label:'مديونية',fn:()=>openAccountTxn(kind,'debit')},{icon:'💵',label:'تسديد',fn:()=>openAccountTxn(kind,'credit')}])}
function renderLedgerPage(kind){
 const {cfg,accounts}=accData(kind);const account=document.getElementById(cfg.account);
 const a=accounts.find(x=>String(x.id)===String(activeAccountId));
 if(!a){activeAccountId=null;renderAccountModule(kind);return}
 a.transactions=a.transactions||[];
 if(kind==='customer'){
  let migrated=false;
  a.transactions.forEach(t=>{if(t.kind==='sales'||t.type==='حوالات المبيعات'){const v=Math.abs(Number(t.debit||0)-Number(t.credit||0));if(Number(t.debit||0)!==0||Number(t.credit||0)!==v){t.debit=0;t.credit=v;migrated=true}}});
  if(migrated){recomputeLedger(a);persist()}
 }
 const opts=accountCurrencyOptions();const cur=opts[ledgerView.cur]||opts[0];const fmt=v=>accountMoney(v,cur);
 const typeOf=t=>{const ty=t.type||((Number(t.credit||0)>0)?'تسديد':'مديونية');if(kind==='customer'&&(ty==='حوالات المبيعات'||t.kind==='sales'))return 'لكم';if(kind!=='customer'){if(ty==='فاتورة شراء'||ty==='مديونية')return 'لكم';if(ty==='تسديد')return 'عليكم'}return ty};
 const dFmt=d=>/^\d{4}-\d{2}-\d{2}$/.test(String(d||''))?String(d).split('-').reverse().join('-'):(d||'—');
 const amtOf=t=>(t.type==='فاتورة شراء'||t.type==='فاتورة بيع')?Number(t.debit||0):Math.abs(Number(t.debit||0)-Number(t.credit||0));
 const net=a.transactions.reduce((v,t)=>v+Number(t.debit||0)-Number(t.credit||0),0);
 const opening=Number(a.balance||0)-net;
 const rg=ledgerRange();
 let rows=a.transactions.map((t,i)=>({t,i})).filter(({t})=>!rg||(String(t.date)>=rg.start&&String(t.date)<rg.end));
 let prior=null;
 if(rg&&ledgerView.carry)prior=opening+a.transactions.filter(t=>String(t.date)<rg.start).reduce((v,t)=>v+Number(t.debit||0)-Number(t.credit||0),0);
 const dir=ledgerView.dir==='asc'?1:-1;
 rows.sort((x,y)=>{let r;if(ledgerView.sort==='amount')r=amtOf(x.t)-amtOf(y.t);else if(ledgerView.sort==='type')r=typeOf(x.t).localeCompare(typeOf(y.t));else r=String(x.t.date).localeCompare(String(y.t.date));return (r||x.i-y.i)*dir});
 const debit=rows.reduce((v,{t})=>v+Number(t.debit||0),0),credit=rows.reduce((v,{t})=>v+Number(t.credit||0),0);
 const body=rows.map(({t,i})=>`<tr class="ledger-row${ledgerSel.has(i)?' selected':''}" data-lp="txn" data-idx="${i}" onclick="ledgerTap(${i})"><td>${escapeHtml(typeOf(t))}<small class="txn-date">${escapeHtml(dFmt(t.date))}</small></td><td>${fmt(amtOf(t))}</td><td style="white-space:pre-line">${escapeHtml(t.note||t.ref||'—')}${t.photo?` <span class="txn-photo" onclick="event.stopPropagation();showTxnPhoto(${i})">🖼</span>`:''}</td><td>${fmt(Number(t.balance??0))}</td></tr>`).join('');
 const priorRow=prior!==null?`<tr class="ledger-prior"><td>رصيد سابق</td><td></td><td></td><td>${fmt(prior)}</td></tr>`:'';
 const per=(k,l)=>`<button class="${ledgerView.period===k?'on':''}" onclick="ledgerSet('period','${k}')">${l}</button>`;
 const ver=!!a.verifiedAt;
 const fab=kind==='rentOwner'?`<button class="account-fab ledger-fab" onclick="openRentTxn()" style="width:auto;height:auto;padding:12px 18px;border-radius:999px;font-size:16px;font-weight:700">＋ معاملة خرج</button>`:`<button class="account-fab ledger-fab" onclick="openLedgerAddSheet('${kind}')">＋</button>`;
 account.innerHTML=`<div class="ledger-wrap">
 <div class="ledger-top"><button onclick="activeAccountId=null;renderAccountModule('${kind}')" aria-label="رجوع">➜</button><div class="ledger-top-title"><strong>${escapeHtml(a.name)}</strong><small>${escapeHtml(a.phone||'')}</small></div><div class="ledger-top-icons">${kind!=='rentOwner'?`<button title="تعديل" onclick="editAccount('${kind}',${a.id})">✎</button>`:''}<button class="${ver?'verified':''}" title="مصادقة" onclick="verifyAccount('${kind}',${a.id})">✔</button><button title="طباعة" onclick="printAccountLedger('${kind}',${a.id})">🖨</button><button title="تحويل" onclick="openTransferBetween('${kind}',${a.id})">⇄</button><button title="صرف عملة" onclick="openExchangeWindow()">💱</button></div></div>
 <div class="lf-card"><button onclick="openSettingsPage('currencies')">إدارة العملات</button><select onchange="ledgerSet('cur',+this.value)">${opts.map((c,i)=>`<option value="${i}"${i===ledgerView.cur?' selected':''}>${escapeHtml(c.name)}</option>`).join('')}</select></div>
 <div class="lf-card"><span>ترتيب حسب:</span><select onchange="ledgerSet('sort',this.value)"><option value="date"${ledgerView.sort==='date'?' selected':''}>التاريخ</option><option value="amount"${ledgerView.sort==='amount'?' selected':''}>المبلغ</option><option value="type"${ledgerView.sort==='type'?' selected':''}>النوع</option></select><button class="${ledgerView.dir==='desc'?'on':''}" onclick="ledgerSet('dir','desc')">تنازلي</button><button class="${ledgerView.dir==='asc'?'on':''}" onclick="ledgerSet('dir','asc')">تصاعدي</button></div>
 <div class="lf-card"><label><input type="checkbox"${ledgerView.carry?' checked':''} onchange="ledgerSet('carry',this.checked)"> رصيد سابق</label>${per('year','سنوي')}${per('month','شهري')}${per('all','الكل')}</div>
 ${rg?`<div class="lf-card"><button onclick="ledgerNav(-1)">السابق</button><strong style="flex:1;text-align:center">${rg.label}</strong><button onclick="ledgerNav(1)">التالي</button></div>`:''}
 ${ledgerSel.size?ledgerBarHtml():''}
 <div class="tablewrap account-ledger-table"><table><thead><tr><th>النوع</th><th>المبلغ</th><th>التفصيل</th><th>الرصيد التراكمي</th></tr></thead><tbody>${priorRow}${body||'<tr><td colspan="4" class="empty">لا توجد معاملات في هذه الفترة</td></tr>'}</tbody></table></div>
 </div>
 <div class="ledger-bottom">${kind==='customer'?`<span>عليكم: ${fmt(debit)}</span><span>لكم: ${fmt(credit)}</span>`:`<span>لكم: ${fmt(debit)}</span><span>عليكم: ${fmt(credit)}</span>`}<span>الرصيد: ${fmt(a.balance)}</span></div>
 ${fab}`;
}
function tbOptions(){const o=[];['supplier','expenseOwner','rentOwner','customer'].forEach(k=>accData(k).accounts.forEach(a=>o.push({v:'a|'+k+'|'+a.id,l:ACC_KIND_LABEL[k]+': '+a.name})));(db.cashboxes||[]).forEach(b=>o.push({v:'b|'+b.id,l:'صندوق: '+b.name+(cbScopeOf(b)==='south'?' (جنوب)':' (شمال)')}));return o}
function tbEnd(v){const p=String(v).split('|');if(p[0]==='a'){const a=accData(p[1]).accounts.find(x=>String(x.id)===p[2]);return {type:'a',kind:p[1],acc:a,name:a?.name}}const b=(db.cashboxes||[]).find(x=>String(x.id)===p[1]);return {type:'b',box:b,name:b?.name}}
function openTransferBetween(kind,id){const o=tbOptions();const html=o.map(x=>`<option value="${x.v}">${escapeHtml(x.l)}</option>`).join('');const from=document.getElementById('tbFrom'),to=document.getElementById('tbTo');from.innerHTML=html;to.innerHTML=html;const fv=id!=null?`a|${kind}|${id}`:(o[0]?.v||'');from.value=fv;const other=o.find(x=>x.v!==fv);to.value=other?other.v:'';const cur=document.getElementById('tbCur');cur.innerHTML=accountCurrencyOptions().map((c,i)=>`<option value="${i}">${escapeHtml(c.name)}</option>`).join('');cur.value=ledgerView.cur;document.getElementById('tbAmount').value='';document.getElementById('tbNote').value='';document.getElementById('tbDate').value=todayKey();document.getElementById('transferBetweenModal').classList.add('show')}
function swapTransferEnds(){const f=document.getElementById('tbFrom'),t=document.getElementById('tbTo');[f.value,t.value]=[t.value,f.value]}
function saveTransferBetween(){const fv=val('tbFrom'),tv=val('tbTo');if(!fv||!tv||fv===tv)return toast('اختر طرفين مختلفين');const f=tbEnd(fv),t=tbEnd(tv);if(!f.name||!t.name)return toast('اختر الطرفين');const cur=accountCurrencyOptions()[Number(val('tbCur'))]||accountCurrencyOptions()[0];const amt=Number(val('tbAmount'));if(!(amt>0))return toast('أدخل مبلغاً صحيحاً');const base=amt*Number(cur.rate||1);const date=val('tbDate')||todayKey();const note=val('tbNote').trim()||'تحويل';
 if(f.type==='b'&&baseCashOf(f.box.id)<base)return toast('رصيد الصندوق غير كافٍ');
 if(f.type==='a'){const a=f.acc;a.transactions=a.transactions||[];a.balance=Number(a.balance||0)+base;a.transactions.push({date,type:'تحويل إلى '+t.name,note,debit:base,credit:0,balance:a.balance});recomputeLedger(a)}
 else db.cash.push({date,type:'تحويل إلى '+t.name,ref:note,amount:-base,boxId:f.box.id});
 if(t.type==='a'){const a=t.acc;a.transactions=a.transactions||[];a.balance=Number(a.balance||0)-base;a.transactions.push({date,type:'تحويل من '+f.name,note,debit:0,credit:base,balance:a.balance});recomputeLedger(a)}
 else db.cash.push({date,type:'تحويل من '+f.name,ref:note,amount:base,boxId:t.box.id});
 closeAccountModal('transferBetweenModal');persist();if(activeAccountId!=null)renderAccountModule(accountKind);toast('تم تنفيذ التحويل')}
function openExchangeWindow(){const bx=document.getElementById('exBox');bx.innerHTML=(db.cashboxes||[]).map(b=>`<option value="${b.id}">${escapeHtml(b.name)}</option>`).join('');const cs=foreignCurrencies();const cu=document.getElementById('exCur');cu.innerHTML=cs.map(c=>`<option value="${escapeHtml(c.name)}">${escapeHtml(c.name)}</option>`).join('');document.getElementById('exDate').value=todayKey();document.getElementById('exAmt').value='';document.getElementById('exRate').value=cs[0]?currencyRate(cs[0].name):'';cu.onchange=()=>{document.getElementById('exRate').value=currencyRate(cu.value)};document.getElementById('exchangeWinModal').classList.add('show')}
function saveExchangeWindow(){const box=(db.cashboxes||[]).find(b=>String(b.id)===val('exBox'));if(!box)return toast('اختر الصندوق');const before=db.cash.length;cashOp={kind:'exchange',boxId:box.id,mode:val('exMode'),cur:val('exCur'),amount:val('exAmt'),rate:val('exRate')};saveCashExchange(box,val('exDate')||todayKey());if(db.cash.length!==before)closeAccountModal('exchangeWinModal')}

function backToBranchHome(){activeBranch='ctl';activeBranchGroup=null;renderBranches()}
function setBranch(k){activeBranch=activeBranch===k?'ctl':k;activeBranchGroup=null;renderBranches()}

function ctlCard(k,title,sub,value,color){return `<button onclick="openCtlPage('${k}')" style="background:linear-gradient(#ffffff,#f5f0e1);border:2px solid #d9c99b;border-radius:18px;padding:18px 10px;text-align:center;cursor:pointer;color:#111827"><div style="font-weight:700;font-size:16px">${title}</div>${sub?`<div style="font-size:13px;color:#475569;margin-top:4px">${sub}</div>`:''}<div style="font-size:20px;font-weight:700;color:${color};margin-top:12px;direction:ltr">${value}</div></button>`}
function renderBranchController(c){
 const gs=copiedGroups(c);
 const sum=k=>gs.reduce((s,g)=>s+controlAmount(k,calcTransfer(c,g)).amount,0);
 return `<div style="border:2px solid #e0d3a8;border-radius:20px;padding:16px;background:#f7f5ef;margin-top:14px"><h2 style="text-align:center;margin:0 0 14px">المتحكم <button class="secondary small" onclick="printBranchView()" style="margin-inline-start:8px">🖨 طباعة</button></h2><div style="display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:12px">${ctlCard('sales','حوالات المبيعات','',money(sum('sales')),'#2e7d32')}${ctlCard('p1','الأرباح والسحوبات','قسم المورد',money(sum('p1')),'#c0392b')}${ctlCard('p2','الأرباح والسحوبات','قسم البائع',money(sum('p2')),'#c0392b')}</div></div>`;
}

function openBranchGroup(id){activeBranchGroup=id;renderBranches()}
function closeBranchGroup(){activeBranchGroup=null;renderBranches()}
function renderBranchBody(){
 const c=bCust(),body=document.getElementById('branchBody');if(!c||!body)return;updateBranchBar(c);
 if(activeBranch==='ctl'){body.innerHTML=renderBranchController(c);return}
 const map={inv:renderBranchInvoices,trf:renderBranchTransfer,ann:renderBranchAnnual};
 body.innerHTML=(map[activeBranch]||renderBranchInvoices)(c);
}
function groupCardsHtml(c){
 const gs=copiedGroups(c);
 return `<div class="launcher-grid">${gs.map(g=>`<button class="launcher-card" onclick="openBranchGroup('${g.id}')"><span class="launcher-icon">📁</span><strong>${escapeHtml(g.name)}</strong><span>${dayGroupRangeText(g)}</span></button>`).join('')}</div>`;
}
function groupPageHead(g,extra){return `<div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;margin:10px 0"><div class="muted">${dayGroupRangeText(g)}</div><div class="actions">${extra||''}<button class="secondary" onclick="printBranchView()">🖨 طباعة</button></div></div>`}
function noGroupsMsg(){return '<div class="panel">لا توجد مجموعات أيام منسوخة لهذا الحساب بعد. أضف مجموعة من الأيام واختر هذا الحساب في نافذة الإضافة.</div>'}
function renderBranchInvoices(c){
 const gs=copiedGroups(c);if(!gs.length)return noGroupsMsg();
 if(!activeBranchGroup)return `<div class="launcher-grid">${gs.map(g=>`<button class="launcher-card" onclick="openBranchGroup('${g.id}')"><span class="launcher-icon">📁</span><strong>${escapeHtml(g.name)}</strong><span>${dayGroupRangeText(g)}</span></button>`).join('')}</div>`;
 const g=gs.find(x=>String(x.id)===String(activeBranchGroup));if(!g){activeBranchGroup=null;return renderBranchInvoices(c)}
 const rows=invsIn(c,g);
 return groupPageHead(g,'')+`<div class="tablewrap"><table><thead><tr><th>التاريخ</th><th>عدد الحبة</th><th>سعر الشراء</th><th>الخرج</th><th>الإجمالي</th></tr></thead><tbody>${rows.map(i=>`<tr><td>${expenseDateLabel(i.date)}</td><td>${i.qty}</td><td>${money(i.buy)}</td><td>${money(i.exp)}</td><td>${money(Number(i.buy||0)+Number(i.exp||0))}</td></tr>`).join('')||'<tr><td colspan="5">لا توجد فواتير في هذه المجموعة</td></tr>'}</tbody></table></div>`;
}

function closeBranchInvoice(){document.getElementById('branchInvModal').classList.remove('show')}
function saveBranchInvoice(){
 const c=bCust(),g=db.dayGroups.find(x=>String(x.id)===String(activeBranchGroup));if(!c||!g)return;
 const date=val('biDate'),qty=num('biQty'),buy=num('biBuy'),exp=Number(val('biExp')||0);
 if(!date)return toast('اختر التاريخ');
 if((g.start&&date<g.start)||(g.end&&date>g.end))return toast('التاريخ خارج نطاق المجموعة');
 if(!Number.isFinite(qty)||qty<=0)return toast('أدخل عدد الحبة');
 if(!Number.isFinite(buy)||buy<0)return toast('أدخل سعر الشراء');
 c.dayInvoices=c.dayInvoices||[];
 c.dayInvoices.push({id:'BI-'+Date.now(),date,qty,buy,exp:Number.isFinite(exp)?exp:0});
 closeBranchInvoice();persist();renderBranchBody();toast('تمت إضافة فاتورة التقسيم');
}
function renderBranchTransfer(c){
 const gs=copiedGroups(c);if(!gs.length)return noGroupsMsg();
 if(!activeBranchGroup)return groupCardsHtml(c);
 const g=gs.find(x=>String(x.id)===String(activeBranchGroup));if(!g){activeBranchGroup=null;return groupCardsHtml(c)}
 return groupPageHead(g)+trfBlock(c,g);
}
function trfBlock(c,g){
 const r=calcTransfer(c,g),id=(k)=>`tr_${g.id}_${k}`;
 const inp=(k,label,v)=>`<div class="field"><label>${label}</label><input id="${id(k)}" type="number" step="0.01" value="${v||0}"></div>`;
 const days=r.dayRows.map(d=>`<tr><td>${expenseDateLabel(d.date)}</td><td>${d.qty}</td><td>${money(d.buy)}</td><td>${money(d.exp)}</td><td>${money(d.buy+d.exp)}</td></tr>`).join('')||'<tr><td colspan="5">لا توجد فواتير لهذه المجموعة</td></tr>';
 const res=(lbl,v)=>`<tr><td>${lbl}</td><td><strong>${typeof v==='number'?money(v):v}</strong></td></tr>`;
 return `<div class="panel" style="margin-bottom:14px"><h2>${escapeHtml(g.name)} <small class="muted">${dayGroupRangeText(g)}</small></h2>
 <div class="tablewrap"><table><thead><tr><th>اليوم / التاريخ</th><th>عدد الحبة</th><th>سعر الشراء</th><th>خرج</th><th>إجمالي الشراء</th></tr></thead><tbody>${days}</tbody><tfoot><tr><th>الجملة</th><th>${r.qty}</th><th></th><th></th><th>${money(r.oldTotal)}</th></tr></tfoot></table></div>
 <h3 style="margin-top:12px">المدخلات اليدوية</h3>
 <div class="formgrid">${inp('op','سعر السعودي القديم',r.t.oldPrice)}${inp('np','سعر شراء السعودي جديد',r.t.newPrice)}${inp('rr','خرج إيجار رداع جديد',r.t.rentRada)}${inp('rs','خرج إيجار شحن جديد',r.t.rentShip)}${inp('ws','بيع الأسبوع المفصل (إجمالي البيع الأسبوعي)',r.t.weeklySale)}</div>
 <div class="foot"><button onclick="saveTransfer('${g.id}')">حفظ المدخلات</button></div>
 <h3 style="margin-top:12px">التفصيل النهائي</h3>
 <div class="tablewrap"><table><tbody>${res('مبلغ الشراء القديم',r.oldTotal)}${res('معامل الصرف',r.exchange)}${res('إجمالي الشراء الجديد',r.newTotal)}${res('إجمالي المصروفات (الشراء الجديد + الرداع + الشحن)',r.totalExpenses)}${res('الفارق (البيع الأسبوعي − المصروفات)',r.diff)}${res('النتيجة',r.label)}</tbody></table></div></div>`;
}
function saveTransfer(gid){
 const c=bCust();if(!c)return;
 const get=k=>Number(document.getElementById(`tr_${gid}_${k}`)?.value||0);
 c.transfers=c.transfers||{};
 c.transfers[gid]={oldPrice:get('op'),newPrice:get('np'),rentRada:get('rr'),rentShip:get('rs'),weeklySale:get('ws')};
 persist();renderBranchBody();toast('تم حفظ المدخلات');
}
function annualRowHtml(g,r){
 return `<tr><td>${expenseDateLabel(g.start)}</td><td>${expenseDateLabel(g.end)}</td><td>${r.qty}</td><td>${money(r.totalExpenses)}</td><td>${money(r.weeklySale)}</td><td>${r.label} ${money(Math.abs(r.diff))}</td><td>${money(r.gap)}</td></tr>`;
}
function renderBranchAnnual(c){
 const gs=copiedGroups(c);if(!gs.length)return noGroupsMsg();
 const rs=gs.map(g=>({g,r:calcTransfer(c,g)}));
 const tot={qty:0,buy:0,sale:0,diff:0,gap:0};
 rs.forEach(({r})=>{tot.qty+=r.qty;tot.buy+=r.totalExpenses;tot.sale+=r.weeklySale;tot.diff+=r.diff;tot.gap+=r.gap});
 const rows=rs.map(({g,r})=>annualRowHtml(g,r)).join('');
 return `<div class="panel"><h2 style="display:flex;justify-content:space-between;align-items:center;gap:8px">الكشف السنوي <button class="secondary small" onclick="printBranchView()">🖨 طباعة</button></h2><div class="tablewrap"><table><thead><tr><th>من</th><th>إلى</th><th>عدد الحبة</th><th>الشراء الجديد</th><th>البيع الجديد</th><th>ربح/خسارة</th><th>الفارق</th></tr></thead><tbody>${rows}</tbody><tfoot><tr><th colspan="2">الجملة</th><th>${tot.qty}</th><th>${money(tot.buy)}</th><th>${money(tot.sale)}</th><th>${money(tot.diff)}</th><th>${money(tot.gap)}</th></tr></tfoot></table></div></div>`;
}
function controlAmount(kind,r){
 if(kind==='sales')return {amount:round2(r.weeklySale),debit:false,title:'حوالات المبيعات',note:'لكم'};
 const half=round2(Math.abs(r.diff)/2);
 if(r.diff>0)return {amount:half,debit:false,title:kind==='p1'?'أرباح وسحوبات 1':'أرباح وسحوبات 2',note:'لكم'};
 if(r.diff<0)return {amount:half,debit:true,title:kind==='p1'?'أرباح وسحوبات 1':'أرباح وسحوبات 2',note:'عليكم (خسارة)'};
 return {amount:0,debit:false,title:'',note:''};
}

function postControl(kind,gid){
 const c=bCust(),g=db.dayGroups.find(x=>String(x.id)===String(gid));if(!c||!g)return;
 c.postedBranch=c.postedBranch||{};
 const key=kind+'_'+gid;if(c.postedBranch[key])return toast('تم الترحيل مسبقاً');
 const a=controlAmount(kind,calcTransfer(c,g));if(!a.amount)return toast('لا يوجد مبلغ للترحيل');
 const d=a.debit?a.amount:0,cr=a.debit?0:a.amount;
 c.balance=Number(c.balance||0)+d-cr;c.transactions=c.transactions||[];
 c.transactions.push({date:g.end||todayKey(),type:a.title,kind,ref:g.name,note:a.note,debit:d,credit:cr,balance:c.balance});
 c.postedBranch[key]=true;persist();afterCtlChange();toast('تم الترحيل إلى حساب العميل');
}

let ctlFrom='',ctlTo='',ctlSort='asc';
const CTL_TYPES={sales:'لكم',p1:'أرباح وسحوبات 1',p2:'أرباح وسحوبات 2'};
const CTL_TITLES={sales:'حوالات المبيعات',p1:'الأرباح والسحوبات قسم المورد',p2:'الأرباح والسحوبات قسم البائع'};
function afterCtlChange(){const pg=document.getElementById('controlPage');if(pg&&pg.classList.contains('active'))renderControlPage();else renderBranchBody()}
function openCtlPage(kind){activeCtl=kind;ctlFrom='';ctlTo='';ctlSort='asc';go('controlPage');renderControlPage()}
function backFromCtlPage(){activeCtl=null;go('accountBranches');activeBranch='ctl';renderBranches()}
function setCtlRange(){ctlFrom=val('ctlFrom');ctlTo=val('ctlTo');renderControlPage()}
function setCtlSort(dir){ctlSort=dir;renderControlPage()}
function postAllPending(kind){const c=bCust();if(!c)return;copiedGroups(c).forEach(g=>{c.postedBranch=c.postedBranch||{};if(!c.postedBranch[kind+'_'+g.id]&&controlAmount(kind,calcTransfer(c,g)).amount)postControl(kind,g.id)})}
function renderControlPage(){
 const c=bCust(),kind=activeCtl,body=document.getElementById('controlPageBody');
 if(!c||!kind||!body)return;
 c.postedBranch=c.postedBranch||{};
 const gs=copiedGroups(c);
 const inRange=d=>(!ctlFrom||d>=ctlFrom)&&(!ctlTo||d<=ctlTo);
 const posted=(c.transactions||[]).filter(t=>t.kind===kind||(kind==='sales'&&t.type==='حوالات المبيعات')||(!t.kind&&t.type===CTL_TYPES[kind])).map(t=>{const isSales=kind==='sales',v=Math.abs(Number(t.debit||0)-Number(t.credit||0));return {date:t.date,type:CTL_TYPES[kind],amount:isSales?v:Number(t.debit||0)-Number(t.credit||0),debit:isSales?0:Number(t.debit||0),credit:isSales?v:Number(t.credit||0),note:t.ref||'',pending:false}}).filter(r=>inRange(String(r.date)));
 const pending=gs.filter(g=>!c.postedBranch[kind+'_'+g.id]).map(g=>{const a=controlAmount(kind,calcTransfer(c,g));return a.amount?{date:g.end||todayKey(),type:CTL_TYPES[kind]+' (معلّق)',amount:a.debit?a.amount:-a.amount,debit:a.debit?a.amount:0,credit:a.debit?0:a.amount,note:g.name,pending:true,gid:g.id}:null}).filter(Boolean).filter(r=>inRange(String(r.date)));
 const sumD=posted.reduce((s,r)=>s+r.debit,0),sumC=posted.reduce((s,r)=>s+r.credit,0);
 let run=0;
 const all=[...posted,...pending].sort((a,b)=>String(a.date).localeCompare(String(b.date))||(a.pending-b.pending));
 all.forEach(r=>{if(!r.pending){run+=r.debit-r.credit;r.bal=run}});
 const shown=all.slice().sort((a,b)=>ctlSort==='asc'?String(a.date).localeCompare(String(b.date)):String(b.date).localeCompare(String(a.date)));
 const card=(lbl,v,col)=>`<div style="background:#fff;border:2px solid #334155;border-radius:14px;padding:10px;text-align:center"><div style="font-size:12px;color:#475569">${lbl}</div><div style="font-size:18px;font-weight:700;color:${col};direction:ltr">${money(v)}</div></div>`;
 const rowsHtml=shown.map(r=>`<tr style="${r.pending?'opacity:.6':''}"><td><b>${r.type}</b><small style="display:block;color:#718096;font-size:10px;margin-top:4px">${expenseDateLabel(r.date)}</small></td><td>${money(Math.abs(r.amount))}</td><td style="white-space:pre-line">${escapeHtml(r.note||'—')}</td><td>${r.pending?'—':money(kind==='sales'?Math.abs(r.bal):r.bal)}</td></tr>`).join('');
 body.innerHTML=`
 <div style="background:linear-gradient(#7a3f17,#5a2d10);color:#fff;border-radius:14px;padding:12px 14px;display:flex;align-items:center;justify-content:space-between;gap:8px;flex-wrap:wrap"><button onclick="backFromCtlPage()" style="background:rgba(255,255,255,.15);color:#fff;border:1px solid rgba(255,255,255,.35);border-radius:50%;width:42px;height:42px;font-size:18px;cursor:pointer">➜</button><strong style="font-size:17px">${CTL_TITLES[kind]} — ${escapeHtml(c.name)}</strong><div style="display:flex;gap:8px"><button onclick="printControlPage()" style="background:rgba(255,255,255,.15);color:#fff;border:1px solid rgba(255,255,255,.35);border-radius:12px;padding:8px 12px;cursor:pointer">🖨 طباعة</button><button onclick="postAllPending('${kind}')" style="background:#E0A526;color:#2b1505;border:none;border-radius:12px;padding:8px 12px;font-weight:700;cursor:pointer">＋ ترحيل المعلّق</button></div></div>
 <div style="display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:10px;margin-top:12px">${kind==='sales'?card('الإجمالي عليكم',0,'#c0392b'):card('الإجمالي عليكم',sumD,'#c0392b')}${kind==='sales'?card('الإجمالي لكم',sumD+sumC,'#2e7d32'):card('الإجمالي لكم',sumC,'#2e7d32')}${card(sumD-sumC===0?'لا يوجد رصيد':'الرصيد',Math.abs(sumD-sumC),'#1e3a8a')}</div>
 <div style="background:#5a2d10;border-radius:14px;padding:10px;margin-top:12px;display:flex;gap:8px;flex-wrap:wrap;align-items:center;color:#fff"><span>ترتيب حسب التاريخ:</span><button onclick="setCtlSort('asc')" style="${ctlSort==='asc'?'background:#E0A526;color:#2b1505':'background:#fff;color:#2b1505'};border:none;border-radius:10px;padding:6px 12px;cursor:pointer">↑ تصاعدي</button><button onclick="setCtlSort('desc')" style="${ctlSort==='desc'?'background:#E0A526;color:#2b1505':'background:#fff;color:#2b1505'};border:none;border-radius:10px;padding:6px 12px;cursor:pointer">↓ تنازلي</button><div style="display:grid;grid-template-columns:1fr 1fr;flex:1;min-width:260px;background:#fff;border-radius:12px;overflow:hidden"><label style="display:flex;align-items:center;gap:6px;padding:6px 10px;color:#2b1505;font-weight:600">من <input id="ctlFrom" type="date" value="${ctlFrom}" onchange="setCtlRange()" style="border:none;outline:none;background:transparent;flex:1;min-width:0"></label><label style="display:flex;align-items:center;gap:6px;padding:6px 10px;color:#2b1505;font-weight:600;border-right:1px solid #d6c2a8">إلى <input id="ctlTo" type="date" value="${ctlTo}" onchange="setCtlRange()" style="border:none;outline:none;background:transparent;flex:1;min-width:0"></label></div></div>
 <div class="tablewrap" style="margin-top:12px"><table><thead><tr><th>النوع</th><th>المبلغ</th><th>البيان</th><th>الرصيد التراكمي</th></tr></thead><tbody>${rowsHtml||'<tr><td colspan="4">لا توجد حركات ضمن الفترة المحددة</td></tr>'}</tbody></table></div>`;
}

function renderExpenseAccountsPage(){
 expInvEnsure();
 const accs=(db.expenseAccounts||[]).filter(a=>!a.fixed);
 const rows=accs.map(a=>{const lines=expInvLedger().filter(({l})=>String(l.accountId)===String(a.id));return {a,count:new Set(lines.map(({inv})=>inv.id)).size,bal:lines.reduce((s,{l})=>s+Number(l.amount||0),0)}});
 const total=rows.reduce((s,r)=>s+r.bal,0);
 const t=document.getElementById('expAccTotal');if(!t)return;
 t.textContent=money(total);
 document.getElementById('expAccCount').textContent=db.expenseInvoices.length;
 document.getElementById('expAccRows').innerHTML=rows.map(r=>`<tr class="lp" data-acc="${r.a.id}"><td>${escapeHtml(r.a.name)}</td><td>${r.count}</td><td>${money(r.bal)}</td></tr>`).join('')||'<tr><td colspan="3">لا توجد حسابات مصروفات</td></tr>';
 document.getElementById('expAccLedger').innerHTML=expInvLedger().map(({inv,l})=>`<tr><td>${expenseDateLabel(inv.date)}</td><td>${escapeHtml(inv.ref)}</td><td>${escapeHtml(l.category)}</td><td>${escapeHtml(whName(inv.dayId))}</td><td>${escapeHtml(l.note||'—')}</td><td>${money(l.amount)}</td></tr>`).join('')||'<tr><td colspan="6">لا توجد فواتير مصروفات</td></tr>';
}
function exportBackup(){let b=new Blob([JSON.stringify(db,null,2)],{type:'application/json'}),a=document.createElement('a');a.href=URL.createObjectURL(b);a.download='yaface-retail-backup.json';a.click();URL.revokeObjectURL(a.href);toast('تم تنزيل النسخة الاحتياطية')}
function restoreBackup(e){let f=e.target.files[0];if(!f)return;let r=new FileReader();r.onload=()=>{try{let x=JSON.parse(r.result);if(!x.items||!x.warehouses||!x.sales)throw 0;if(confirm('سيتم استبدال بيانات النظام الحالية. متابعة؟')){db=x;persist();removeUnusedReceipts().catch(()=>{});toast('تمت استعادة البيانات')}}catch(err){toast('ملف النسخة الاحتياطية غير صالح')}e.target.value=''};r.readAsText(f)}

{const _ck=()=>{const e=document.getElementById('clock');if(e)e.textContent=new Date().toLocaleString('ar-YE')};_ck();setInterval(_ck,1000)}
document.getElementById('expenseDate').value=new Date().toISOString().slice(0,10);renderAll();document.getElementById('buyDate').value=new Date().toISOString().slice(0,10);fillBuyLineCost();paymentChanged();

function applyYafaceGlobalSettings(){
 const root=document.documentElement,body=document.body;
 const theme=db?.settings?.themeColor||'#173b8f';
 root.style.setProperty('--primary',theme);root.style.setProperty('--nav',theme);root.style.setProperty('--nav2',theme);root.style.setProperty('--yaface-primary',theme);
 const dark=localStorage.getItem('yaface_setting_darkMode')==='1';
 const compact=localStorage.getItem('yaface_setting_compactUi')==='1';
 const shadows=localStorage.getItem('yaface_setting_shadows')!=='0';
 body.classList.toggle('yaface-dark-mode',dark);body.classList.toggle('yaface-compact-mode',compact);body.classList.toggle('yaface-no-shadows',!shadows);
 const lang=localStorage.getItem('yaface_language')||'ar';root.lang=lang;root.dir=lang==='en'?'ltr':'rtl';body.dataset.language=lang;
 const bg=localStorage.getItem('yaface_background_data'),bgOn=localStorage.getItem('yaface_setting_backgroundEnabled')==='1';
 const frameColor=localStorage.getItem('yaface_frame_color')||'#d8c27d',frameWidth={thin:'1px',medium:'2px',thick:'3px'}[localStorage.getItem('yaface_frame_width')]||'1px',frameStyle=localStorage.getItem('yaface_frame_style')||'solid',shape={square:'0',soft:'6px',rounded:'14px',round:'24px'}[localStorage.getItem('yaface_frame_shape')]||'14px',buttonShape={classic:'10px',rounded:'24px',simple:'3px'}[localStorage.getItem('yaface_button_shape')]||'10px';
 root.style.setProperty('--yaface-frame-color',frameColor);root.style.setProperty('--yaface-frame-width',frameWidth);root.style.setProperty('--yaface-frame-style',frameStyle);root.style.setProperty('--yaface-frame-radius',shape);root.style.setProperty('--yaface-button-radius',buttonShape);
 let st=document.getElementById('yafaceAppearanceStyle');if(!st){st=document.createElement('style');st.id='yafaceAppearanceStyle';document.head.appendChild(st)}
 st.textContent=`
 body{${bg&&bgOn?`background-image:linear-gradient(rgba(255,255,255,.78),rgba(255,255,255,.78)),url("${bg}")!important;background-size:cover!important;background-attachment:fixed!important;`:''}}
 body.yaface-dark-mode{${bg&&bgOn?`background-image:linear-gradient(rgba(16,24,39,.84),rgba(16,24,39,.84)),url("${bg}")!important;`:''}}
 /* One global palette for navigation, page headers, primary actions and table headings */
 body>header.top,body header.top,aside#nav,aside#nav.open,.top,.settings-drawer-head,.settings-page-head,.account-pagebar,.cashbox-detail-head,.cashbox-list-head,.exp-acct-top,.ledger-top,.ledger-bottom{background:var(--yaface-primary)!important;color:#fff!important}
 body button:not(.red):not(.green):not(.gold):not(.danger):not(.settings-switch):not(.menu-toggle){background:var(--yaface-primary)!important}
 body aside#nav button.active,body aside#nav button:hover{background:color-mix(in srgb,var(--yaface-primary) 82%,#fff)!important}
 body .card,body .panel,body .folder-card,body .account-row,body .settings-page-card,body .cashbox-item,body .cashbox-detail-panel,body .exp-acct-total,body .exp-acct-row{border-color:var(--yaface-frame-color)!important;border-width:var(--yaface-frame-width)!important;border-style:var(--yaface-frame-style)!important;border-radius:var(--yaface-frame-radius)!important}
 body button{border-radius:var(--yaface-button-radius)!important}
 body.yaface-no-shadows *,body.yaface-no-shadows *:before,body.yaface-no-shadows *:after{box-shadow:none!important;text-shadow:none!important}
 body.yaface-dark-mode{background-color:#101827!important;color:#e7edf7!important}
 body.yaface-dark-mode .card,body.yaface-dark-mode .panel,body.yaface-dark-mode .settings-page-card,body.yaface-dark-mode .folder-card,body.yaface-dark-mode .account-row,body.yaface-dark-mode .cashbox-item,body.yaface-dark-mode .cashbox-detail-panel,body.yaface-dark-mode .dialog,body.yaface-dark-mode .exp-acct-dialog{background:#1b2738!important;color:#e7edf7!important;border-color:#344257!important}
 body.yaface-dark-mode input,body.yaface-dark-mode select,body.yaface-dark-mode textarea{background:#172235!important;color:#f3f6fb!important;border-color:#43516a!important}
 body.yaface-dark-mode td,body.yaface-dark-mode .muted{color:#d5deea}
 body.yaface-dark-mode th{background:#26364d!important;color:#f3f6fb!important}
 body.yaface-compact-mode .card,body.yaface-compact-mode .panel,body.yaface-compact-mode .settings-page-card,body.yaface-compact-mode .cashbox-item{padding-top:8px!important;padding-bottom:8px!important}
 body.yaface-compact-mode th,body.yaface-compact-mode td{padding:5px 6px!important}
 `;
}
function applyYafacePrintSettings(){
 let st=document.getElementById('yafacePrintSettingsStyle');
 if(!st){st=document.createElement('style');st.id='yafacePrintSettingsStyle';document.head.appendChild(st)}
 const paper=db?.settings?.printPaper||'A4',orientation=db?.settings?.printOrientation||'portrait';
 const size=paper==='80mm'?'80mm auto':paper==='58mm'?'58mm auto':paper;
 const fs={small:'10px',normal:'12px',large:'15px'}[localStorage.getItem('yaface_print_font')]||'12px',fc=localStorage.getItem('yaface_print_color')||'#111';
 st.textContent=`@media print{@page{size:${size} ${orientation==='landscape'?'landscape':'portrait'};margin:${paper==='80mm'||paper==='58mm'?'3mm':'10mm'} }body{font-size:${fs}!important;color:${fc}!important}th,td{font-size:${fs}!important;color:${fc}!important}}`;
}
window.addEventListener('beforeprint',applyYafacePrintSettings);
document.addEventListener('DOMContentLoaded',()=>{applyYafaceGlobalSettings();applyYafacePrintSettings()});
function yafacePrintShell(title,body){const paper=db?.settings?.printPaper||'A4',land=paper==='A4'&&db?.settings?.printOrientation==='landscape',fs={small:'10px',normal:'12px',large:'15px'}[localStorage.getItem('yaface_print_font')]||'12px',fc=localStorage.getItem('yaface_print_color')||'#111';const store=escapeHtml(db?.settings?.store||'');const owner=escapeHtml(db?.settings?.owner||'');const phone=escapeHtml(db?.settings?.phone||'');const date=new Date().toLocaleString('ar-YE');return `<!doctype html><html dir="rtl"><head><meta charset="utf-8"><title>${escapeHtml(title)}</title><style>@page{size:${paper==='80mm'?'80mm auto':paper==='58mm'?'58mm auto':paper+(land?' landscape':' portrait')};margin:${paper==='A4'?'10mm':'4mm'}}*{box-sizing:border-box}body{font-family:Tahoma,Arial,sans-serif;background:#fff;color:${fc};font-size:${fs};line-height:1.55;margin:0;padding:${paper==='A4'?'8px':'4px'};direction:rtl;-webkit-print-color-adjust:exact;print-color-adjust:exact}.company-header{display:grid;grid-template-columns:1fr 1fr;gap:8px;border-bottom:2px solid #222;padding:0 4px 8px;margin-bottom:9px}.company-header .name{font-size:17px;font-weight:900}.company-header .meta{font-size:11px;color:#444}.doc-title{width:max-content;max-width:100%;margin:7px auto 10px;padding:6px 26px;border:1.5px solid #333;border-radius:2px;font-size:18px;font-weight:900;text-align:center;background:#fff}.meta-line{text-align:center;font-size:11px;color:#444;margin:4px 0 8px}.print-table{width:100%;border-collapse:collapse;table-layout:fixed;margin:8px 0}.print-table th,.print-table td{border:1px solid #536174;padding:6px 5px;text-align:center;vertical-align:middle;overflow-wrap:anywhere}.print-table th{background:#aebeff;color:#111;font-weight:900}.print-table tr{page-break-inside:avoid}.summary{display:flex;justify-content:space-between;gap:10px;border:1px solid #536174;padding:8px;margin-top:9px;font-weight:900}.print-footer{display:flex;justify-content:space-between;border-top:1px solid #777;margin-top:18px;padding-top:7px;font-size:10px;color:#555}@media print{button,.actions{display:none!important}}</style></head><body><div class="company-header"><div><div class="name">${store}</div><div class="meta">${owner}</div></div><div class="meta" style="text-align:left">${phone}</div></div><div class="doc-title">${escapeHtml(title)}</div><div class="meta-line">${date}</div>${body}<div class="print-footer"><span>الإداري الشامل برو</span><span>${date}</span></div><script>window.onload=function(){setTimeout(function(){window.print()},250)}<\/script></body></html>`}
function printAccountLedger(kind,id){
 const a=accData(kind).accounts.find(x=>String(x.id)===String(id));if(!a)return;
 const tx=(a.transactions||[]).slice();
 const debit=tx.reduce((n,t)=>n+Number(t.debit||0),0),credit=tx.reduce((n,t)=>n+Number(t.credit||0),0),bal=Number(a.balance||0),cur=db.settings?.currency||'العملة المحلية';
 const rows=tx.map(t=>`<tr><td>${escapeHtml(t.date||'')}</td><td class="statement">${escapeHtml(t.note||t.ref||t.type||'—')}${t.type&&t.note?`<small>${escapeHtml(t.type)}</small>`:''}</td><td class="out">${Number(t.debit||0)?money(t.debit):''}</td><td class="in">${Number(t.credit||0)?money(t.credit):''}</td><td class="balance ${Number(t.balance||0)>=0?'in':'out'}">${money(t.balance||0)}</td></tr>`).join('')||'<tr><td colspan="5" class="empty">لا توجد حركات</td></tr>';
 const remainingOut=bal<0?Math.abs(bal):0,remainingIn=bal>0?bal:0;
 const body=`<div class="account-print-name">${escapeHtml(a.name)}${a.phone?' — '+escapeHtml(a.phone):''}</div><table class="print-table account-print-table"><thead><tr><th>التاريخ</th><th>البيان</th><th class="out">عليه</th><th class="in">له</th><th>الرصيد</th></tr></thead><tbody>${rows}</tbody><tfoot><tr class="account-total"><th colspan="2">الإجمالي</th><th>${money(debit)}</th><th>${money(credit)}</th><th>${money(bal)}</th></tr><tr class="account-remaining"><th colspan="2">الباقي</th><th>${remainingOut?money(remainingOut):money(0)}</th><th>${remainingIn?money(remainingIn):money(0)}</th><th>${money(bal)}</th></tr></tfoot></table><div class="account-balance-box">الرصيد ${bal>=0?'لكم':'عليكم'}: ${money(Math.abs(bal))} (${escapeHtml(cur)})</div>`;
 const css='.account-print-name{text-align:center;font-size:18px;font-weight:900;margin:12px auto 7px;padding-bottom:8px;border-bottom:2px dotted #9aa6b8;width:min(100%,650px)}.account-print-table th,.account-print-table td{padding:7px 6px}.account-print-table th:nth-child(1){width:16%}.account-print-table th:nth-child(2){width:38%}.account-print-table th:nth-child(3),.account-print-table th:nth-child(4){width:15%}.account-print-table th:nth-child(5){width:16%}.account-print-table .statement{text-align:right;white-space:pre-line}.account-print-table .statement small{display:block;color:#6b7280;font-size:9px;margin-top:2px}.account-print-table .in{color:#16804a;font-weight:800}.account-print-table .out{color:#cf3434;font-weight:800}.account-print-table .balance{font-weight:800}.account-print-table tfoot th{background:#f1f3f6;color:#111}.account-balance-box{margin-top:4px;padding:10px;border:1px solid #8996a8;border-radius:10px;text-align:center;font-size:16px;font-weight:900;box-shadow:0 2px 5px #0001}.account-print-table tr{page-break-inside:avoid}';
 const w=window.open('','_blank');if(!w)return toast('اسمح بالنوافذ المنبثقة للطباعة');w.document.write(yafacePrintShell('كشف حساب',body).replace('</style>',css+'</style>'));w.document.close()
}
function printCashboxDetail(){
 const b=(db.cashboxes||[]).find(x=>String(x.id)===String(activeCashboxId));if(!b)return;
 document.getElementById('cashboxPrintOptions')?.remove();
 const entries=(db.cash||[]).filter(t=>Number(t.boxId)===Number(b.id));
 const currencies=[...new Set(entries.map(t=>String(t.currency||boxBase(b.id)||'')).filter(Boolean))];
 (db.currencies||[]).forEach(c=>{if(c?.name&&!currencies.includes(c.name))currencies.push(c.name)});
 const keys=entries.map(t=>cbvDateKey(t.date)).filter(Boolean).sort(),today=typeof todayKey==='function'?todayKey():new Date().toISOString().slice(0,10);
 const first=keys.length?`${keys[0].slice(0,4)}-${keys[0].slice(4,6)}-${keys[0].slice(6,8)}`:today;
 const last=keys.length?`${keys[keys.length-1].slice(0,4)}-${keys[keys.length-1].slice(4,6)}-${keys[keys.length-1].slice(6,8)}`:today;
 const overlay=document.createElement('div');overlay.id='cashboxPrintOptions';overlay.dir='rtl';
 overlay.innerHTML=`<div class="cb-print-backdrop" onclick="if(event.target===this)this.remove()"><section class="cb-print-dialog" role="dialog" aria-modal="true" aria-labelledby="cbPrintTitle"><header><strong id="cbPrintTitle">إعداد طباعة كشف الصندوق</strong><button type="button" aria-label="إغلاق" onclick="document.getElementById('cashboxPrintOptions').remove()">×</button></header><div class="cb-print-content"><label class="cb-print-label">تحديد العملات التي تريد طباعتها</label><div class="cb-print-currency-tools"><button type="button" class="secondary" onclick="document.querySelectorAll('#cbPrintCurrencies input').forEach(x=>x.checked=true)">تحديد الكل</button><button type="button" class="secondary" onclick="document.querySelectorAll('#cbPrintCurrencies input').forEach(x=>x.checked=false)">إلغاء التحديد</button></div><div id="cbPrintCurrencies" class="cb-print-currencies">${currencies.map((c,i)=>`<label><input type="checkbox" value="${escapeHtml(c)}" checked><span>${escapeHtml(c)}</span></label>`).join('')||'<span class="muted">لا توجد عملات مسجلة</span>'}</div><label class="cb-print-label">تحديد الفترة</label><div class="cb-print-dates"><label>من تاريخ<input id="cbPrintFrom" type="date" value="${first}"></label><label>إلى تاريخ<input id="cbPrintTo" type="date" value="${last}"></label></div></div><footer><button type="button" class="secondary" onclick="document.getElementById('cashboxPrintOptions').remove()">إلغاء</button><button type="button" class="green" onclick="submitCashboxPrint()">🖨️ طباعة</button></footer></section></div>`;
 const style=document.createElement('style');style.textContent='#cashboxPrintOptions{position:fixed;inset:0;z-index:10000;font-family:Tahoma,Arial,sans-serif}.cb-print-backdrop{position:absolute;inset:0;background:#07182aaa;display:flex;align-items:center;justify-content:center;padding:14px}.cb-print-dialog{width:min(520px,100%);max-height:92vh;overflow:auto;background:#fff;border-radius:18px;box-shadow:0 18px 55px #0005;color:#172536}.cb-print-dialog header{display:flex;justify-content:space-between;align-items:center;padding:15px 17px;background:linear-gradient(120deg,#1d3f91,#10255e);color:#fff}.cb-print-dialog header strong{font-size:16px}.cb-print-dialog header button{padding:0;width:36px;height:36px;background:#ffffff20;color:#fff;font-size:24px}.cb-print-content{padding:16px}.cb-print-label{display:block;font-weight:800;margin:2px 0 9px}.cb-print-currency-tools{display:flex;gap:8px;margin-bottom:9px}.cb-print-currency-tools button{font-size:12px;padding:7px 10px}.cb-print-currencies{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:7px;margin-bottom:18px}.cb-print-currencies label{display:flex;align-items:center;gap:8px;padding:9px;border:1px solid #dfe5ec;border-radius:10px;background:#f8fafc}.cb-print-currencies input{width:18px;height:18px;flex:none}.cb-print-dates{display:grid;grid-template-columns:1fr 1fr;gap:10px}.cb-print-dates label{font-size:12px;color:#53647c}.cb-print-dates input{display:block;margin-top:5px;min-height:42px}.cb-print-dialog footer{display:flex;gap:9px;padding:12px 16px;border-top:1px solid #edf0f4}.cb-print-dialog footer button{flex:1;min-height:44px}@media(max-width:420px){.cb-print-dates{grid-template-columns:1fr}}';overlay.appendChild(style);document.body.appendChild(overlay);
}
function submitCashboxPrint(){
 const selected=[...document.querySelectorAll('#cbPrintCurrencies input:checked')].map(x=>x.value),from=document.getElementById('cbPrintFrom')?.value||'',to=document.getElementById('cbPrintTo')?.value||'';
 if(!selected.length)return toast('حدد عملة واحدة على الأقل');if(from&&to&&from>to)return toast('تاريخ البداية يجب أن يسبق تاريخ النهاية');
 document.getElementById('cashboxPrintOptions')?.remove();printCashboxDetailNow(from,to,selected);
}
function printCashboxDetailNow(fromDate,toDate,selectedCurrencies){
 const b=(db.cashboxes||[]).find(x=>String(x.id)===String(activeCashboxId));if(!b)return;
 const base=boxBase(b.id),all=(db.cash||[]).map((t,i)=>({t,i})).filter(x=>Number(x.t.boxId)===Number(b.id));
 all.sort((a,c)=>{const ka=cbvDateKey(a.t.date),kb=cbvDateKey(c.t.date);return ka<kb?-1:ka>kb?1:a.i-c.i});
 const groups=[],idx={};
 all.forEach(({t})=>{const kd=cbvKind(t.type).k,key=t.vid?('v:'+t.vid):kd==='ex'?('x|'+t.date+'|'+t.ref):('k|'+(t.invoiceId||'')+'|'+t.date+'|'+t.type+'|'+t.ref);if(idx[key]!=null){groups[idx[key]].rows.push(t);return}idx[key]=groups.length;groups.push({rows:[t]})});
 const fm=n=>Number(n||0).toLocaleString('ar-YE',{maximumFractionDigits:4});
 const dateVal=x=>x?`${x.slice(8,10)}/${x.slice(5,7)}/${x.slice(0,4)}`:'—';
 const fromKey=(fromDate||'').replace(/-/g,''),toKey=(toDate||'').replace(/-/g,'');
 const currencyTotals=[];
 const sections=selectedCurrencies.map(cur=>{
  let running=0,totalIn=0,totalOut=0,totalValueIn=0,totalValueOut=0;
  const timeline=groups.map(g=>{const matching=g.rows.filter(t=>String(t.currency||base)===cur),units=matching.reduce((a,t)=>a+Number(t.units!==undefined?t.units:t.amount||0),0),value=matching.reduce((a,t)=>a+Number(t.amount||0),0);return {g,matching,units,value,date:cbvDateKey(g.rows[0]?.date)}}).filter(x=>x.matching.length);
  timeline.forEach(x=>{running+=x.units;x.balance=running});
  const chosen=timeline.filter(x=>(!fromKey||x.date>=fromKey)&&(!toKey||x.date<=toKey));
  chosen.forEach(x=>{if(x.units>=0){totalIn+=x.units;totalValueIn+=Math.abs(x.value)}else{totalOut+=Math.abs(x.units);totalValueOut+=Math.abs(x.value)}});
  const rows=chosen.slice().reverse().map(x=>{const t=x.matching[0],dir=x.units>0?'لكم':x.units<0?'عليكم':'—',rate=Number(t.rate||1),currencyIn=x.units>0?fm(x.units):'',currencyOut=x.units<0?fm(Math.abs(x.units)):'',valueIn=x.units>0?fm(Math.abs(x.value)):'',valueOut=x.units<0?fm(Math.abs(x.value)):'',ref=String(t.ref||'').trim(),invoice=t.invoiceId||((ref.match(/INV-\d+/)||[])[0]),detail=[t.type||'',invoice||'',ref].filter(Boolean).join(' — ')||'—';return `<tr><td>${escapeHtml(t.date||'—')}</td><td>${escapeHtml(t.type||dir)}</td><td class="in">${currencyIn}</td><td class="out">${currencyOut}</td><td>${fm(rate)}</td><td class="in">${valueIn}</td><td class="out">${valueOut}</td><td class="balance">${fm(x.balance)} ${escapeHtml(cur)}</td><td class="statement">${escapeHtml(detail)}</td></tr>`}).join('')||'<tr><td colspan="9">لا توجد حركات لهذه العملة خلال الفترة المحددة</td></tr>';
  const balance=unitsOf(b.id,cur);currencyTotals.push({cur,totalIn,totalOut,totalValueIn,totalValueOut,balance});
  const summary=`<div class="cr-summary"><span>الإجمالي لكم: ${fm(totalIn)} ${escapeHtml(cur)}　 |　 بعد الصرف: ${fm(totalValueIn)} ${escapeHtml(base)}</span><span>الإجمالي عليكم: ${fm(totalOut)} ${escapeHtml(cur)}　 |　 بعد الصرف: ${fm(totalValueOut)} ${escapeHtml(base)}</span><b>صافي/رصيد العملة: ${fm(balance)} ${escapeHtml(cur)}</b></div>`;
  return `<section class="currency-report"><h2>كشف العملة: ${escapeHtml(cur)}</h2><div class="cr-meta">الصندوق: ${escapeHtml(b.name)}　|　 الفترة: من ${dateVal(fromDate)} إلى ${dateVal(toDate)}</div><table class="print-table currency-table"><thead><tr><th rowspan="2">التاريخ</th><th rowspan="2">نوع السند</th><th colspan="2">مبلغ العملة</th><th rowspan="2">سعر الصرف</th><th colspan="2">القيمة بعد الصرف (${escapeHtml(base)})</th><th rowspan="2">الرصيد (${escapeHtml(cur)})</th><th rowspan="2">البيان</th></tr><tr><th class="in">لكم</th><th class="out">عليكم</th><th class="in">لكم</th><th class="out">عليكم</th></tr></thead><tbody>${rows}</tbody></table>${summary}</section>`;
 }).join('');
 const summaryRows=currencyTotals.map(x=>`<tr><td>${escapeHtml(x.cur)}</td><td class="in">${fm(x.totalIn)}</td><td class="out">${fm(x.totalOut)}</td><td>${fm(x.totalValueIn)} ${escapeHtml(base)}</td><td>${fm(x.totalValueOut)} ${escapeHtml(base)}</td><td class="balance">${fm(x.balance)} ${escapeHtml(x.cur)}</td></tr>`).join('');
 const summaryPage=`<section class="currency-summary-report"><h2>الملخص التجميعي للعملات</h2><div class="cr-meta">الصندوق: ${escapeHtml(b.name)}　|　 الفترة: من ${dateVal(fromDate)} إلى ${dateVal(toDate)}</div><table class="print-table currency-summary-table"><thead><tr><th>العملة</th><th>إجمالي لكم</th><th>إجمالي عليكم</th><th>القيمة بعد الصرف — لكم (${escapeHtml(base)})</th><th>القيمة بعد الصرف — عليكم (${escapeHtml(base)})</th><th>الرصيد النهائي</th></tr></thead><tbody>${summaryRows||'<tr><td colspan="6">لا توجد بيانات</td></tr>'}</tbody></table></section>`;
 const body=(sections||'<div class="meta-line">لم يتم تحديد عملة للطباعة</div>')+summaryPage;
 const css='.currency-report{page-break-after:always;break-after:page}.currency-report:last-child{page-break-after:auto;break-after:auto}.currency-report h2{text-align:center;font-size:18px;margin:12px 0 5px}.cr-meta{text-align:center;margin:0 0 12px;font-weight:700}.currency-table{table-layout:fixed;font-size:9px}.currency-table th,.currency-table td{padding:4px 2px;font-size:9px;overflow-wrap:anywhere}.currency-table th{background:#e8edf5}.currency-table .in{color:#178148;font-weight:800}.currency-table .out{color:#c73535;font-weight:800}.currency-table .balance{color:#178148;font-weight:800}.currency-table .statement{text-align:right}.currency-table th:nth-child(1){width:9%}.currency-table th:nth-child(2){width:12%}.currency-table th:nth-child(3),.currency-table th:nth-child(4){width:8%}.currency-table th:nth-child(5){width:7%}.currency-table th:nth-child(6),.currency-table th:nth-child(7){width:9%}.currency-table th:nth-child(8){width:13%}.currency-table th:nth-child(9){width:25%}.cr-summary{display:flex;flex-wrap:wrap;justify-content:space-between;gap:8px;border:1px solid #536174;padding:8px;margin-top:10px;font-size:10px;font-weight:800}.currency-summary-report{page-break-before:always;break-before:page}.currency-summary-report h2{text-align:center}.currency-summary-table th,.currency-summary-table td{font-size:10px;padding:7px 4px}.currency-summary-table .in,.currency-summary-table .balance{color:#178148;font-weight:800}.currency-summary-table .out{color:#c73535;font-weight:800}@media print{.currency-report{page-break-after:always;break-after:page}.currency-report:last-child{page-break-after:auto;break-after:auto}}';
 const w=window.open('','_blank');if(!w)return toast('اسمح بالنوافذ المنبثقة للطباعة');w.document.write(yafacePrintShell('كشف العملات للصندوق',body).replace('</style>',css+'</style>'));w.document.close()
}
