// Final application integrations, loaded after data.js and ui.js.

/* ===== تعديلات الصناديق: عملة لكل جهة + أسعار يدوية + وحدات العملات في التوريد والسداد ===== */
function fmCur(n,cur){return Number(n||0).toLocaleString('ar-YE',{maximumFractionDigits:2})+' '+(cur||'')}
function ctxReset(){setCtx(typeof cashScope==='string'?cashScope:'main')}


/* ===== عرض سندات الصندوق كبطاقات ===== */
function cbvDateKey(d){
 let x=String(d||'').replace(/[\u200e\u200f]/g,'').replace(/[٠-٩]/g,c=>'٠١٢٣٤٥٦٧٨٩'.indexOf(c));
 let m=x.match(/(\d{4})-(\d{2})-(\d{2})/);if(m)return m[1]+m[2]+m[3];
 m=x.match(/(\d{1,2})\/(\d{1,2})\/(\d{4})/);if(m)return m[3]+m[2].padStart(2,'0')+m[1].padStart(2,'0');
 return '';
}
function cbvKind(type){
 const y=String(type||'');
 if(/فارق صرف/.test(y))return {badge:'فارق صرف',k:'fx'};
 if(/صرف عملة|شراء عملة|بيع عملة|استلام بيع عملة/.test(y))return {badge:'صرافة',k:'ex'};
 if(/تحويل بين الصرافين/.test(y))return {badge:'تحويل',k:'xf'};
 if(/ترحيل/.test(y))return {badge:'ترحيل',k:'tr'};
 if(/عمولة/.test(y))return {badge:'عمولة',k:'hw'};
 if(/^حوالة/.test(y))return {badge:'حوالة',k:'hw'};
 if(y==='صرف')return {badge:'سداد',k:'pay'};
 return {badge:y||'عملية',k:'other'};
}
function renderLedgerCards(b,id){
 const host=cbEl('cashboxDetailRows'),cnt=cbEl('cashboxMovementCount');if(!host)return;
 const base=boxBase(id),fm=n=>Number(n||0).toLocaleString('ar-YE',{maximumFractionDigits:2});
 const rows=(db.cash||[]).map((t,i)=>({t,i})).filter(x=>Number(x.t.boxId)===Number(id));
 rows.sort((a,c)=>{const ka=cbvDateKey(a.t.date),kb=cbvDateKey(c.t.date);return ka<kb?-1:ka>kb?1:a.i-c.i});
 const groups=[],idx={};
 rows.forEach(({t})=>{const kd=cbvKind(t.type).k;const key=t.vid?('v:'+t.vid):kd==='ex'?('x|'+t.date+'|'+t.ref):('k|'+(t.invoiceId||'')+'|'+t.date+'|'+t.type+'|'+t.ref);if(idx[key]!=null){groups[idx[key]].rows.push(t);return}idx[key]=groups.length;groups.push({rows:[t]})});
 let running=Number(b.opening||0);groups.forEach(g=>{g.net=Math.round(g.rows.reduce((a,t)=>a+Number(t.amount||0),0)*100)/100;running+=g.net;g.after=running});
 const body=groups.slice().reverse().map(g=>{
  const first=g.rows[0],kd=cbvKind(first.type),net=g.net;
  const dir=kd.k==='ex'?'صرافة':(String(first.type||'')==='حوالات المبيعات'||net>0)?'لكم':net<0?'عليكم':'—';
  const parts=String(first.date||'—').split(/[،,]\s*/),dTxt=parts[0]||'—',tTxt=parts[1]||'';
  const inv=first.invoiceId||((String(first.ref||'').match(/INV-\d+/)||[])[0]),sale=inv?db.sales.find(x=>x.id===inv):null;let ref=String(first.ref||'').trim();if(String(first.type||'')==='حوالات المبيعات'&&ref.includes(' - '))ref=ref.split(' - ').slice(1).join(' - ');
  const detail=sale?`<button class="cbl-inv" onclick="openLedgerInvoice('${sale.id}')">${sale.id}</button>${ref?' — '+escapeHtml(ref):''}`:(ref?escapeHtml(ref):'—');
  const typeCell=`<span class="cashbox-ledger-type ${dir==='لكم'?'cash-in':dir==='عليكم'?'cash-out':''}">${dir}</span><small class="cashbox-ledger-date">${escapeHtml(dTxt)}${tTxt?' — '+escapeHtml(tTxt):''}</small>`;
  return `<tr><td>${typeCell}</td><td class="${net>=0?'cash-in':'cash-out'}">${fm(Math.abs(net))} ${escapeHtml(base)}</td><td class="cashbox-ledger-detail">${detail}</td><td>${fm(Math.abs(g.after))} ${escapeHtml(base)}</td></tr>`;
 }).join('');
 host.innerHTML=body?`<div class="tablewrap cashbox-account-ledger"><table><thead><tr><th>النوع</th><th>المبلغ</th><th>البيان</th><th>الرصيد التراكمي</th></tr></thead><tbody>${body}</tbody></table></div>`:'<div class="muted" style="padding:10px">لا توجد عمليات مسجلة في هذا الصندوق</div>';
 if(cnt)cnt.textContent=groups.length+' سند';
}
(function(){const st=document.createElement('style');st.textContent='.cbv-list{display:grid;gap:10px}.cbv{background:var(--card);border:1px solid var(--line);border-right:5px solid var(--muted);border-radius:14px;padding:10px 12px;box-shadow:0 2px 6px #17253b12}.cbv-in{border-right-color:var(--green)}.cbv-out{border-right-color:var(--red)}.cbv-ex{border-right-color:var(--gold)}.cbv-head{display:flex;justify-content:space-between;align-items:center;gap:8px;font-weight:800;margin-bottom:6px}.cbv-in .cbv-badge{color:var(--green)}.cbv-out .cbv-badge{color:var(--red)}.cbv-date{font-size:12px;color:var(--muted);font-weight:600}.cbv-table{width:100%;border-collapse:collapse;font-size:13px}.cbv-table th,.cbv-table td{padding:5px 6px;text-align:right;border-bottom:1px solid var(--line)}.cbv-table th{color:var(--muted);font-weight:600}.cbv-det{margin-top:6px;font-size:12px;color:var(--muted);word-break:break-word}.cbv-foot{display:flex;justify-content:space-between;align-items:center;gap:8px;margin-top:8px;flex-wrap:wrap}.cbv-foot small{color:var(--muted)}';document.head.appendChild(st)})();

/* ---- توريد من بياع / سداد حساب (مورد، مصروفات، إجارات) ---- */
function openRemit(kind,boxId){
 const accounts=remitAccounts(kind);
 if(!accounts.length)return toast(kind==='expense'?'لا توجد حسابات للعمال والمواد بعد':kind==='customer'?'لا توجد حسابات بياعين بعد':kind==='rentOwner'?'لا توجد حسابات اجارات خرج بعد':'لا توجد حسابات موردين بعد');
 let scope=(kind==='customer'||kind==='rentOwner')?'south':'main';
 const pb=boxId!=null&&(db.cashboxes||[]).find(b=>String(b.id)===String(boxId));
 if(pb)scope=cbScopeOf(pb);
 const boxes=(db.cashboxes||[]).filter(b=>cbScopeOf(b)===scope),base=scopeBase(scope);
 remitState={kind,scope,accountId:'',boxId:pb?String(pb.id):(boxes[0]?String(boxes[0].id):''),cur:base,date:todayKey(),sender:'',receiver:'',ref:'',dest:'',photo:'',picked:[base],rows:{}};
 setCtx(scope);renderRemit();
 document.getElementById('remitModal').classList.add('show');
}
function closeRemit(){remitState=null;document.getElementById('remitModal').classList.remove('show');ctxReset()}
function remitScope(sc){if(!remitState)return;remitState.scope=sc;const first=(db.cashboxes||[]).find(b=>cbScopeOf(b)===sc);remitState.boxId=first?String(first.id):'';const base=scopeBase(sc);remitState.cur=base;remitState.picked=[base];remitState.rows={};setCtx(sc);renderRemit()}
function remitLines(){
 if(!remitState)return [];
 const base=scopeBase(remitState.scope);
 return (db.currencies||[]).filter(c=>remitState.picked.includes(c.name)).map(c=>{const r=remitState.rows[c.name]||{},isBase=c.name===base;return {name:c.name,base:isBase,amount:Number(r.amount||0),rate:isBase?1:Number(r.rate||0)}}).filter(l=>l.amount>0);
}
function remitTotal(){if(!remitState)return 0;return round2(remitLines().reduce((s,l)=>s+l.amount*l.rate,0))}
function remitTotalUpdate(){const el=document.getElementById('remitTotal');if(el&&remitState)el.textContent=fmCur(remitTotal(),scopeBase(remitState.scope))}
function renderRemit(){
 const st=remitState;if(!st)return;
 const base=scopeBase(st.scope),box=db.cashboxes.find(b=>String(b.id)===String(st.boxId));
 const accounts=remitAccounts(st.kind),isPay=st.kind!=='customer';
 const accOpts='<option value="">اختر الحساب</option>'+accounts.map(a=>`<option value="${a.id}" ${String(a.id)===String(st.accountId)?'selected':''}>${escapeHtml(a.name)}</option>`).join('');
 const scopeBoxes=(db.cashboxes||[]).filter(b=>cbScopeOf(b)===st.scope);
 const boxOpts=scopeBoxes.map(b=>`<option value="${b.id}" ${String(b.id)===String(st.boxId)?'selected':''}>${escapeHtml(b.name)}</option>`).join('')||'<option value="">لا توجد صناديق في هذا الموقع</option>';
 const curOpts=(db.currencies||[]).map(c=>`<option value="${escapeHtml(c.name)}" ${c.name===st.cur?'selected':''}>${escapeHtml(c.name)}</option>`).join('');
 const rows=(db.currencies||[]).filter(c=>st.picked.includes(c.name)).map(c=>{const isBase=c.name===base,r=st.rows[c.name]||{},bal=box?boxCurrencyBalance(box.id,c.name):0,nm=escapeHtml(c.name);return `<tr><td><b>${nm}</b><div class="muted">الرصيد: ${fmtN(bal)}</div></td><td><input type="number" min="0" step="0.01" value="${r.amount??''}" placeholder="0" oninput="remitRow('${nm}','amount',this.value)"></td><td>${isBase?'<span class="muted">1</span>':`<input type="number" min="0" step="0.0001" value="${r.rate??''}" placeholder="اكتب السعر" oninput="remitRow('${nm}','rate',this.value)">`}</td></tr>`}).join('');
 document.getElementById('remitModal').innerHTML=`<div class="remit-sheet">
 <div class="remit-head"><strong>${REMIT_TITLES[st.kind]}</strong><button type="button" onclick="closeRemit()" aria-label="إغلاق">✕</button></div>
 <div class="remit-body">
  <div class="remit-scope"><button type="button" class="${st.scope==='main'?'on':''}" onclick="remitScope('main')">الصرافين شمال (${escapeHtml(scopeBase('main'))})</button><button type="button" class="${st.scope==='south'?'on':''}" onclick="remitScope('south')">الصرافين جنوب (${escapeHtml(scopeBase('south'))})</button></div>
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
  <table class="remit-table"><thead><tr><th>العملة</th><th>المبلغ</th><th>${isPay?'سعر البيع':'سعر الشراء'} (${escapeHtml(base)})</th></tr></thead><tbody>${rows||'<tr><td colspan="3">اختر عملة واحدة على الأقل</td></tr>'}</tbody></table>
  <div class="remit-total">الإجمالي (${escapeHtml(base)}): <b id="remitTotal">${fmCur(remitTotal(),base)}</b></div>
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
 if(lines.some(l=>!l.base&&!(l.rate>0)))return toast('أدخل سعر العملة يدوياً');
 const total=remitTotal();if(!(total>0))return toast('تحقق من المبلغ');
 const isPay=st.kind!=='customer';
 if(isPay)for(const l of lines){if(l.amount>boxCurrencyBalance(box.id,l.name)+1e-9)return toast('رصيد '+l.name+' في الصندوق غير كافٍ')}
 const detail=st.kind==='customer'?`${st.sender||'—'} — ${st.dest||'—'}\n${st.receiver||'—'} — ${st.ref||'—'}\n${lines.map(l=>`${l.name} ${l.amount} × ${l.rate}`).join('، ')}`:`${st.ref?'حوالة '+st.ref:'حوالة'}${st.sender?' من '+st.sender:''}${st.receiver?' إلى '+st.receiver:''}${st.dest?' — '+st.dest:''} — `+lines.map(l=>`${l.name} ${l.amount}×${l.rate}`).join('، ');
 const type=isPay?'صرف':'حوالات المبيعات',ref=(isPay?'سداد لـ ':'استلام من بياع ')+a.name+' - '+detail,rc=st.photo?{receipt:st.photo}:{};
 const vstart=db.cash.length,vid='V'+Date.now()+Math.random().toString(36).slice(2,6);
 a.balance=round2(Number(a.balance||0)+(isPay?-total:total));
 a.transactions=a.transactions||[];
 a.transactions.push({date:st.date,type:isPay?'تسديد':'حوالات المبيعات',kind:isPay?undefined:'sales',ref:detail,note:detail,debit:isPay?0:total,credit:isPay?total:0,balance:a.balance,receipt:st.photo||null});
 lines.forEach(l=>{
  if(l.base){db.cash.push({date:st.date,type,ref,currency:l.name,amount:isPay?-l.amount:l.amount,boxId:box.id,...rc});return}
  const v=round2(l.amount*l.rate);
  if(!isPay){db.cash.push({date:st.date,type,ref,currency:l.name,units:l.amount,rate:l.rate,amount:v,cost:v,boxId:box.id,...rc});return}
  const lot=currencyLotsFor(box.id,l.name),cost=lot.rate*l.amount;
  db.cash.push({date:st.date,type,ref:ref+' (تكلفة '+round2(lot.rate)+')',currency:l.name,units:-l.amount,rate:l.rate,amount:-cost,cost,boxId:box.id,...rc});
 });
 for(let k=vstart;k<db.cash.length;k++)db.cash[k].vid=vid;
 persist();
 const kind=st.kind;closeRemit();
 renderAccountModule(kind==='expense'?'expenseOwner':kind);
 renderCashboxes();if(document.body.classList.contains('cashbox-detail-active')&&activeCashboxId)openCashboxDetail(activeCashboxId);
 toast('تم حفظ السند');
}

/* ---- التحويل بين صرافين الشمال والجنوب: سعر استلام يدوي بعملة المستلِم ---- */
function xferBaseFrom(){return scopeBase(xferScopeFrom())}
function xferBaseTo(){return scopeBase(xferScopeTo())}
function openXfer(boxId){
 if(!xferBoxes('main').length||!xferBoxes('south').length)return toast('أضف صندوقاً واحداً على الأقل في الصرافين شمال وجنوب');
 xferState={dir:'ns',fromId:'',toId:'',date:todayKey(),sender:'',receiver:'',ref:'',dest:'',fee:'',photo:'',picked:[],rows:{}};
 const pb=boxId!=null&&(db.cashboxes||[]).find(b=>String(b.id)===String(boxId));
 if(pb)xferState.dir=cbScopeOf(pb)==='main'?'ns':'sn';
 xferState.fromId=String((pb&&cbScopeOf(pb)===xferScopeFrom()?pb:xferBoxes(xferScopeFrom())[0]).id);
 xferState.toId=String(xferBoxes(xferScopeTo())[0].id);
 xferState.picked=[xferBaseFrom()];
 renderXfer();document.getElementById('xferModal').classList.add('show');
}
function xferDir(d){if(!xferState)return;xferState.dir=d;xferState.fromId=String(xferBoxes(xferScopeFrom())[0]?.id||'');xferState.toId=String(xferBoxes(xferScopeTo())[0]?.id||'');xferState.picked=[xferBaseFrom()];xferState.rows={};renderXfer()}
function xferLines(){
 if(!xferState)return [];
 const bf=xferBaseFrom(),bt=xferBaseTo();
 return (db.currencies||[]).filter(c=>xferState.picked.includes(c.name)).map(c=>{const r=xferState.rows[c.name]||{};return {name:c.name,fromBase:c.name===bf,toBase:c.name===bt,amount:Number(r.amount||0),rate:Number(r.rate||0)}}).filter(l=>l.amount>0);
}
function xferValues(){
 if(!xferState)return {send:0,recv:0,fee:0};
 const from=db.cashboxes.find(b=>String(b.id)===String(xferState.fromId));
 let send=0,recv=0;
 xferLines().forEach(l=>{
  send+=l.fromBase?l.amount:(from?currencyLotsFor(from.id,l.name).rate*l.amount:0);
  recv+=l.toBase?l.amount:l.amount*l.rate;
 });
 return {send:round2(send),recv:round2(recv),fee:Number(xferState.fee)||0};
}
function xferTotal(){return xferValues().recv}
function xferTotalUpdate(){
 const el=document.getElementById('xferTotal');if(!el||!xferState)return;
 const v=xferValues();
 el.innerHTML='عند المرسِل: '+fmCur(v.send,xferBaseFrom())+'<br>عند المستلِم: '+fmCur(v.recv,xferBaseTo())+(v.fee>0?'<br>العمولة: '+fmCur(v.fee,xferBaseFrom()):'');
}
function renderXfer(){
 const st=xferState;if(!st)return;
 const bf=xferBaseFrom(),bt=xferBaseTo(),from=db.cashboxes.find(b=>String(b.id)===String(st.fromId));
 const opts=(sc,sel)=>xferBoxes(sc).map(b=>`<option value="${b.id}" ${String(b.id)===String(sel)?'selected':''}>${escapeHtml(b.name)}</option>`).join('')||'<option value="">لا توجد صناديق</option>';
 const chips=(db.currencies||[]).map(c=>`<button type="button" class="remit-chip ${st.picked.includes(c.name)?'on':''}" data-cur="${escapeHtml(c.name)}" onclick="xferToggle(this.dataset.cur)">${escapeHtml(c.name)}</button>`).join('');
 const rows=(db.currencies||[]).filter(c=>st.picked.includes(c.name)).map(c=>{const toBase=c.name===bt,r=st.rows[c.name]||{},bal=from?boxCurrencyBalance(from.id,c.name):0,nm=escapeHtml(c.name);return `<tr><td><b>${nm}</b><div class="muted">الرصيد: ${fmtN(bal)}</div></td><td><input type="number" min="0" step="0.01" value="${r.amount??''}" placeholder="0" oninput="xferRow('${nm}','amount',this.value)"></td><td>${toBase?'<span class="muted">—</span>':`<input type="number" min="0" step="0.0001" value="${r.rate??''}" placeholder="اكتب السعر" oninput="xferRow('${nm}','rate',this.value)">`}</td></tr>`}).join('');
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
   <div class="remit-field"><label>من صندوق (${st.dir==='ns'?'الصرافين شمال':'الصرافين جنوب'} — ${escapeHtml(bf)})</label><select onchange="xferPickBox('fromId',this.value)">${opts(xferScopeFrom(),st.fromId)}</select></div>
   <div class="remit-field"><label>إلى صندوق (${st.dir==='ns'?'الصرافين جنوب':'الصرافين شمال'} — ${escapeHtml(bt)})</label><select onchange="xferPickBox('toId',this.value)">${opts(xferScopeTo(),st.toId)}</select></div>
   <div class="remit-field"><label>اسم المرسل</label><input value="${escapeHtml(st.sender)}" oninput="xferSet('sender',this.value)"></div>
   <div class="remit-field"><label>اسم المستلم</label><input value="${escapeHtml(st.receiver)}" oninput="xferSet('receiver',this.value)"></div>
   <div class="remit-field"><label>رقم الحوالة</label><input value="${escapeHtml(st.ref)}" oninput="xferSet('ref',this.value)"></div>
   <div class="remit-field"><label>جهة الحوالة</label><input value="${escapeHtml(st.dest)}" oninput="xferSet('dest',this.value)"></div>
  </div>
  <div class="remit-field" style="margin-top:12px"><label>اختيار العملة</label><select onchange="xferCurrency(this.value)"><option value="">— اختر العملة —</option>${(db.currencies||[]).map(c=>`<option value="${escapeHtml(c.name)}" ${st.picked.length===1&&st.picked[0]===c.name?'selected':''}>${escapeHtml(c.name)}</option>`).join('')}</select></div>
  <div class="remit-chips">${chips}</div>
  <table class="remit-table"><thead><tr><th>العملة</th><th>المبلغ</th><th>سعر الاستلام (${escapeHtml(bt)})</th></tr></thead><tbody>${rows||'<tr><td colspan="3">اختر عملة واحدة على الأقل</td></tr>'}</tbody></table>
  <div class="remit-grid" style="margin-top:12px">
   <div class="remit-field"><label>مبلغ العمولة (${escapeHtml(bf)}) — تُخصم من الصندوق المرسِل</label><input type="number" min="0" step="0.01" value="${st.fee}" oninput="xferSet('fee',this.value)"></div>
   <div class="remit-total" style="margin:0;align-self:end"><b id="xferTotal"></b></div>
  </div>
 </div>
 <div class="remit-foot"><button type="button" class="secondary" onclick="closeXfer()">إلغاء</button><button type="button" class="remit-save" onclick="saveXfer()">حفظ</button></div>
</div>`;
 xferTotalUpdate();
}
function saveXfer(){
 const st=xferState;if(!st)return;
 const from=db.cashboxes.find(b=>String(b.id)===String(st.fromId)),to=db.cashboxes.find(b=>String(b.id)===String(st.toId));
 if(!from||cbScopeOf(from)!==xferScopeFrom())return toast('اختر الصندوق المرسِل');
 if(!to||cbScopeOf(to)!==xferScopeTo())return toast('اختر الصندوق المستلِم');
 if(!st.date)return toast('اختر التاريخ');
 const lines=xferLines();if(!lines.length)return toast('أدخل مبلغاً في عملة واحدة على الأقل');
 if(lines.some(l=>!l.toBase&&!(l.rate>0)))return toast('أدخل سعر الاستلام يدوياً');
 const bf=xferBaseFrom(),fee=Number(st.fee)||0;
 for(const l of lines){let need=l.amount;if(l.fromBase)need+=fee;if(need>boxCurrencyBalance(from.id,l.name)+1e-9)return toast('رصيد '+l.name+' في الصندوق المرسِل غير كافٍ')}
 if(fee>0&&!lines.some(l=>l.fromBase)&&fee>baseCashOf(from.id)+1e-9)return toast('رصيد '+bf+' غير كافٍ للعمولة');
 const fromLbl=st.dir==='ns'?'شمال':'جنوب',toLbl=st.dir==='ns'?'جنوب':'شمال';
 const detail=[st.ref.trim()&&'حوالة '+st.ref.trim(),st.sender.trim()&&'من: '+st.sender.trim(),st.receiver.trim()&&'إلى: '+st.receiver.trim(),st.dest.trim()&&'عبر: '+st.dest.trim()].filter(Boolean).join(' - ');
 const outRef='إلى '+to.name+' ('+toLbl+')'+(detail?' - '+detail:''),inRef='من '+from.name+' ('+fromLbl+')'+(detail?' - '+detail:'');
 const rc=st.photo?{receipt:st.photo}:{},xstart=db.cash.length,xvid='X'+Date.now()+Math.random().toString(36).slice(2,6);
 lines.forEach(l=>{
  if(l.fromBase){db.cash.push({date:st.date,type:'تحويل بين الصرافين صادر',ref:outRef,currency:l.name,amount:-l.amount,boxId:from.id,...rc})}
  else{const lot=currencyLotsFor(from.id,l.name),cost=lot.rate*l.amount;db.cash.push({date:st.date,type:'تحويل بين الصرافين صادر',ref:outRef+' — '+l.name+' ×'+round2(lot.rate),currency:l.name,units:-l.amount,amount:-cost,cost,boxId:from.id,...rc})}
  if(l.toBase){db.cash.push({date:st.date,type:'تحويل بين الصرافين وارد',ref:inRef,currency:l.name,amount:l.amount,boxId:to.id,...rc})}
  else{const v=round2(l.amount*l.rate);db.cash.push({date:st.date,type:'تحويل بين الصرافين وارد',ref:inRef+' — '+l.name+' ×'+l.rate,currency:l.name,units:l.amount,rate:l.rate,amount:v,cost:v,boxId:to.id,...rc})}
 });
 if(fee>0)db.cash.push({date:st.date,type:'عمولة تحويل بين الصرافين',ref:outRef,currency:bf,amount:-fee,boxId:from.id});
 for(let k=xstart;k<db.cash.length;k++)db.cash[k].vid=xvid;
 persist();closeXfer();renderCashboxes();if(document.body.classList.contains('cashbox-detail-active')&&activeCashboxId)openCashboxDetail(activeCashboxId);toast('تم حفظ سند التحويل بين الصرافين');
}
