// UI enhancements and ordered patches from the original inline scripts.

(function(){
const close=()=>document.getElementById('lpBox')?.remove();
function box(title,fields,buttons){close();
 const o=document.createElement('div');o.id='lpBox';o.onclick=e=>{if(e.target===o)close()};
 o.innerHTML=`<div><b>${escapeHtml(title)}</b>${fields.map(f=>`<label>${f[1]}<input id="${f[0]}" type="number" inputmode="decimal" min="0" step="any" value="${f[2]}"></label>`).join('')}</div>`;
 buttons.concat([['رجوع','secondary',close]]).forEach(([t,c,fn])=>{const b=document.createElement('button');b.textContent=t;b.className=c;b.onclick=fn;o.firstChild.appendChild(b)});
 document.body.appendChild(o);}
function done(msg){const day=document.getElementById('dayDetailModal').dataset.day;persist();renderAll();openDayDetail(day);close();toast(msg)}

/* المشتريات */
function changePurchase(id,qtyNew,costNew){
 const p=db.purchases.find(x=>String(x.id)===String(id));if(!p)return;
 const item=db.items.find(i=>i.id===p.itemId),del=qtyNew===null,q=del?0:qtyNew,c=del?p.cost:costNew;
 const dq=q-Number(p.qty),total=Math.round(q*c*100)/100,delta=Math.round((total-Number(p.total))*100)/100;
 const left=Number(p.remainingQty??p.qty)+dq;
 if((db.purchaseReturns||[]).some(r=>r.ref===p.ref))return toast('لا يمكن: على هذه الفاتورة مرتجع مشتريات');
 if(left<0||(item&&dq<0&&qty(item,p.wh)+dq<0))return toast('لا يمكن: جزء من هذه الكمية تم بيعه أو صرفه');
 const sp=(db.suppliers||[]).find(x=>x.id===p.supplierId);
 if(item){item.stock=item.stock||{};item.stock[p.wh]=qty(item,p.wh)+dq;
  if(!del){item.cost=c;item.price=calcSalePrice(c,item.margin)}
  if(dq)addMove(del?'مسح شراء':'تعديل شراء',item.id,p.wh,dq>0?dq:0,dq<0?-dq:0,p.ref)}
 const group=db.purchases.filter(x=>x.ref===p.ref&&x.supplierId===p.supplierId);
 const invTotal=Math.round((Number(p.invoiceTotal??group.reduce((a,x)=>a+Number(x.total),0))+delta)*100)/100;
 let paid=Number(p.paidAmount||0);
 if(sp&&delta){sp.balance=Number(sp.balance||0)+delta;sp.transactions=sp.transactions||[];
  sp.transactions.push({date:p.date,type:del?'مسح شراء':'تعديل شراء',ref:p.ref,debit:delta>0?delta:0,credit:delta<0?-delta:0,balance:sp.balance,note:item?.name||''})}
 else if(!sp&&delta){db.cash.push({date:p.date,type:'تسوية تعديل مشتريات',ref:p.ref,amount:-delta,boxId:p.boxId||db.cashboxes[0]?.id});paid+=delta}
 group.forEach(x=>{x.invoiceTotal=invTotal;x.paidAmount=paid;x.dueAmount=Math.max(0,invTotal-paid)});
 if(del)db.purchases=db.purchases.filter(x=>x!==p);
 else{p.qty=q;p.cost=c;p.total=total;p.remainingQty=left}
 done(del?'تم مسح الشراء':'تم تعديل الشراء');
}
function purchaseMenu(id){
 const p=db.purchases.find(x=>String(x.id)===String(id));if(!p)return;
 const name=(db.items.find(i=>i.id===p.itemId)?.name||'')+' ('+p.qty+')';
 box(name,[],[
  ['تعديل الشراء','',()=>box('تعديل: '+name,[['lpQ','الكمية',p.qty],['lpC','التكلفة',p.cost]],[['حفظ التعديل','green',()=>{
    const q=Number(document.getElementById('lpQ').value),c=Number(document.getElementById('lpC').value);
    if(!(q>0&&c>0))return toast('أدخل كمية وتكلفة أكبر من صفر');changePurchase(id,q,c)}]])],
  ['تعديل الحساب','',()=>changeSupplier(p)],
  ['مسح الشراء','secondary',()=>box('تأكيد مسح: '+name,[],[['نعم، امسح','',()=>changePurchase(id,null)]])]]);
}

/* المصروفات */
function changeExpense(invId,n,amount){
 const inv=db.expenseInvoices.find(x=>String(x.id)===String(invId)),l=inv?.lines[n];if(!l)return;
 const del=amount===null,delta=(del?0:amount)-Number(l.amount);
 const o=(db.expenseOwners||[]).find(z=>String(z.id)===String(l.ownerId));
 if(o&&delta){o.balance=Number(o.balance||0)+delta;o.transactions=o.transactions||[];
  o.transactions.push({date:inv.date,type:del?'مسح مصروف':'تعديل مصروف',ref:inv.ref,debit:delta>0?delta:0,credit:delta<0?-delta:0,balance:o.balance,note:l.note||l.category})}
 if(del)inv.lines.splice(n,1);else l.amount=amount;
 inv.total=inv.lines.reduce((a,x)=>a+Number(x.amount||0),0);
 if(!inv.lines.length)db.expenseInvoices=db.expenseInvoices.filter(x=>x!==inv);
 done(del?'تم مسح المصروف':'تم تعديل المصروف');
}
function expenseMenu(invId,n){
 const l=db.expenseInvoices.find(x=>String(x.id)===String(invId))?.lines[n];if(!l)return;
 const name=(l.ownerName||'')+' - '+l.category;
 box(name,[],[
  ['تعديل المصروف','',()=>box('تعديل: '+name,[['lpA','المبلغ',l.amount]],[['حفظ التعديل','green',()=>{
    const a=Number(document.getElementById('lpA').value);if(!(a>0))return toast('أدخل مبلغاً أكبر من صفر');changeExpense(invId,n,a)}]])],
  ['تعديل الحساب','',()=>changeOwner(invId,n)],
  ['مسح المصروف','secondary',()=>box('تأكيد مسح: '+name,[],[['نعم، امسح','',()=>changeExpense(invId,n,null)]])]]);
}

/* تعديل الحساب */
function pick(title,selects,save){
 box(title,[],[['حفظ الحساب','green',save]]);
 const d=document.querySelector('#lpBox>div'),first=d.querySelector('button');
 selects.forEach(([id,label,list,cur])=>{const l=document.createElement('label');
  l.innerHTML=`${label}<select id="${id}" style="width:100%">${list.map(x=>`<option value="${x.id}" ${String(x.id)===String(cur)?'selected':''}>${escapeHtml(x.name)}</option>`).join('')}</select>`;
  d.insertBefore(l,first)});
}
function changeSupplier(p){
 if(!(db.suppliers||[]).length)return toast('لا يوجد موردون');
 pick('حساب المورد',[['lpS','المورد',db.suppliers,p.supplierId]],()=>{
  const to=db.suppliers.find(x=>String(x.id)===document.getElementById('lpS').value);
  if(!to||to.id===p.supplierId)return close();
  if((db.purchaseReturns||[]).some(r=>r.ref===p.ref))return toast('لا يمكن: على هذه الفاتورة مرتجع مشتريات');
  const from=db.suppliers.find(x=>x.id===p.supplierId),of=id=>db.purchases.filter(x=>x.ref===p.ref&&x.supplierId===id);
  const group=of(p.supplierId),paid=Number(p.paidAmount||0),moved=paid>0?group:[p];
  const rest=group.filter(x=>!moved.includes(x)),target=of(to.id);
  const total=a=>a.reduce((n,x)=>n+Number(x.total),0),debt=total(moved)-paid;
  const targetPaid=Number(target[0]?.paidAmount||0)+paid;
  const post=(sp,v,type)=>{if(!sp||!v)return;sp.balance=Number(sp.balance||0)+v;sp.transactions=sp.transactions||[];
   sp.transactions.push({date:p.date,type,ref:p.ref,debit:v>0?v:0,credit:v<0?-v:0,balance:sp.balance,note:'تغيير حساب المورد'})};
  post(from,-debt,'نقل شراء');post(to,debt,'فاتورة شراء');
  moved.forEach(x=>x.supplierId=to.id);
  const set=(a,pd)=>a.forEach(x=>{x.invoiceTotal=total(a);x.paidAmount=pd;x.dueAmount=Math.max(0,total(a)-pd)});
  set(rest,0);set(target.concat(moved),targetPaid);
  done('تم تعديل حساب المورد');
 });
}
function changeOwner(invId,n){
 const inv=db.expenseInvoices.find(x=>String(x.id)===String(invId)),l=inv?.lines[n];if(!l)return;
 const types=(db.expenseAccounts||[]).filter(a=>!a.fixed);
 pick('حساب المصروف',[['lpO','حساب المخروجات',db.expenseOwners||[],l.ownerId],['lpT','نوع المصروف',types,l.accountId]],()=>{
  const o=(db.expenseOwners||[]).find(x=>String(x.id)===document.getElementById('lpO').value);
  const t=types.find(x=>String(x.id)===document.getElementById('lpT').value);
  if(o&&String(o.id)!==String(l.ownerId)){const amt=Number(l.amount),old=db.expenseOwners.find(x=>String(x.id)===String(l.ownerId));
   [[old,-amt,'نقل مصروف'],[o,amt,'فاتورة مصروفات']].forEach(([w,v,type])=>{if(!w)return;w.balance=Number(w.balance||0)+v;w.transactions=w.transactions||[];
    w.transactions.push({date:inv.date,type,ref:inv.ref,debit:v>0?v:0,credit:v<0?-v:0,balance:w.balance,note:l.note||l.category})});
   l.ownerId=o.id;l.ownerName=o.name}
  if(t){l.accountId=t.id;l.category=t.name}
  done('تم تعديل الحساب');
 });
}

/* توزيع اليوم */
const r2=v=>Math.round(v*100)/100;
const returned=sale=>(db.salesReturns||[]).some(r=>r.invoiceId===sale.id);
function custPost(c,v,sale,type){if(!c||!v)return;c.balance=Number(c.balance||0)+v;c.transactions=c.transactions||[];
 c.transactions.push({date:sale.key,type,ref:sale.id,debit:v>0?v:0,credit:v<0?-v:0,balance:c.balance,note:'تعديل التوزيع'})}
function changeSale(saleId,k,q,price){
 const sale=db.sales.find(x=>x.id===saleId),x=sale?.items[k];if(!x)return;
 if(returned(sale))return toast('لا يمكن: على هذه الفاتورة مرتجع مبيعات');
 const del=q===null,w=sale.warehouse,item=db.items.find(i=>i.id===x.itemId),oldQty=Number(x.qty);
 if(!del&&item&&!db.settings.negative&&q-oldQty>qty(item,w))return toast('المخزون لا يكفي');
 const line=del?0:r2(q*price),subtotal=r2(sale.items.reduce((a,l)=>a+Number(l.total),0)-Number(x.total)+line);
 const total=Math.max(0,r2(subtotal-Number(sale.discount||0))),paid=Number(sale.paid||0),refund=Math.max(0,r2(paid-total));
 if(refund&&sale.paidCurrency&&sale.paidCurrency!==db.settings.currency)return toast('لا يمكن: الفاتورة مدفوعة بعملة أجنبية، استخدم فاتورة مرتجعة');
 restorePurchaseLots(x.lotAllocations);
 if(item){item.stock=item.stock||{};item.stock[w]=qty(item,w)+oldQty-(del?0:q);
  addMove('تعديل توزيع',item.id,w,oldQty,del?0:q,sale.id)}
 if(del)sale.items.splice(k,1);
 else{x.qty=q;x.price=price;x.total=line;x.lotAllocations=consumePurchaseLots(x.itemId,w,q)}
 const due=r2(total-(paid-refund));
 custPost(db.customers.find(c=>c.id===sale.customerId),r2(due-Number(sale.due||0)),sale,del?'مسح توزيع':'تعديل توزيع');
 if(refund){const entry=db.cash.find(c=>c.invoiceId===sale.id||c.ref===sale.id);
  db.cash.push({date:sale.date,type:'رد مبلغ تعديل توزيع',ref:sale.id,invoiceId:sale.id,amount:-refund,boxId:entry?.boxId||db.cashboxes[0].id})}
 Object.assign(sale,{subtotal,total,due,paid:r2(paid-refund),cost:sale.items.reduce((a,l)=>a+l.cost*l.qty,0)});
 sale.profit=sale.total-sale.cost;
 if(!sale.items.length)db.sales=db.sales.filter(z=>z!==sale);
 done(del?'تمت إزالة التوزيع':'تم تعديل التوزيع');
}
function saleMenu(saleId,k){
 const sale=db.sales.find(x=>x.id===saleId),x=sale?.items[k];if(!x)return;
 const name=x.name+' - '+(sale.customer||'');
 box(name,[],[
  ['تنقيص أو زيادة الكمية','',()=>box('الكمية: '+name,[['lpQ','الكمية',x.qty]],[['حفظ الكمية','green',()=>{
    const q=Number(document.getElementById('lpQ').value);
    if(!(q>0))return toast('أدخل كمية أكبر من صفر، أو اختر إزالة التوزيع');changeSale(saleId,k,q,Number(x.price))}]])],
  ['إزالة التوزيع','secondary',()=>box('تأكيد إزالة: '+name,[],[['نعم، أزل','',()=>changeSale(saleId,k,null)]])]]);
}

/* الضغط المطول */
let timer,row,x0,y0;
const stop=()=>{clearTimeout(timer);row?.classList.remove('press');row=null};
const modal=document.getElementById('dayDetailModal');
modal.addEventListener('pointerdown',e=>{stop();row=e.target.closest('tr.lp');if(!row)return;x0=e.clientX;y0=e.clientY;row.classList.add('press');
 const d=row.dataset;timer=setTimeout(()=>{stop();navigator.vibrate?.(30);d.sale?saleMenu(d.sale,Number(d.k)):d.pid?purchaseMenu(d.pid):expenseMenu(d.inv,Number(d.line))},600)});
modal.addEventListener('pointermove',e=>{if(row&&Math.hypot(e.clientX-x0,e.clientY-y0)>10)stop()});
['pointerup','pointercancel'].forEach(t=>modal.addEventListener(t,stop));
modal.addEventListener('contextmenu',e=>{if(e.target.closest('tr.lp'))e.preventDefault()});
})();

(function(){
const base=openDayDetail;
openDayDetail=function(id){
 base(id);
 const day=String(id);
 const bought=db.purchases.filter(p=>String(p.wh)===day).reduce((a,p)=>a+Number(p.qty||0),0);
 const spent=(db.expenseInvoices||[]).filter(i=>String(i.dayId)===day).reduce((a,i)=>a+Number(i.total||0),0);
 const share=bought>0?spent/bought:0;
 let qtySum=0,sum=0;
 const rows=(db.sales||[]).filter(s=>String(s.warehouse)===day).flatMap(s=>s.items.map((x,k)=>{
  let q=0,v=0;(x.lotAllocations||[]).forEach(a=>{const p=db.purchases.find(p=>p.id===a.purchaseId);if(p){q+=Number(a.qty);v+=a.qty*p.cost}});
  const n=Number(x.qty),buy=n>0?(v+Math.max(0,n-q)*Number(x.cost||0))/n:0,total=(buy+share)*n;
  qtySum+=n;sum+=total;
  return `<tr class="lp" data-sale="${s.id}" data-k="${k}"><td>${escapeHtml(x.name)}</td><td>${escapeHtml(s.customer||'—')}</td><td>${n}</td><td>${money(buy)}</td><td>${money(share)}</td><td>${money(total)}</td></tr>`}));
 document.getElementById('dayDetailDist').innerHTML=rows.join('')||'<tr><td colspan="6">لا يوجد توزيع في هذا اليوم</td></tr>';
 document.getElementById('dayDetailDistQty').textContent=qtySum;
 document.getElementById('dayDetailDistTotal').textContent=money(sum);
};
})();

(function(){
const modal=document.getElementById('dayDetailModal');
const btn=document.createElement('button');btn.textContent='🖨️ طباعة الكشف';
btn.onclick=function(){
 document.getElementById('dayPrint')?.remove();
 const sheet=modal.querySelector('.dialog').cloneNode(true);
 sheet.querySelectorAll('button').forEach(b=>b.remove());
 sheet.removeAttribute('style');sheet.className='';
 const out=document.createElement('div');out.id='dayPrint';out.appendChild(sheet);
 document.body.appendChild(out);document.body.classList.add('printing-day');
 window.print();
};
window.addEventListener('afterprint',()=>{document.body.classList.remove('printing-day');document.getElementById('dayPrint')?.remove()});
modal.querySelector('.heading').appendChild(btn);
})();

(function(){
/* صف الإجمالي */
const render=renderExpenseAccountsPage;
renderExpenseAccountsPage=function(){
 render();
 const body=document.getElementById('expAccRows');if(!body||!body.querySelector('tr.lp'))return;
 body.insertAdjacentHTML('beforeend',`<tr><td><b>الإجمالي</b></td><td><b>${db.expenseInvoices.length}</b></td><td><b>${document.getElementById('expAccTotal').textContent}</b></td></tr>`);
};
/* إظهار الحساب الجديد مباشرة بعد الحفظ */
const save=saveExpenseAccount;
saveExpenseAccount=function(){save();renderExpenseAccountsPage()};

const close=()=>document.getElementById('lpBox')?.remove();
function box(title,input,buttons){close();
 const o=document.createElement('div');o.id='lpBox';o.onclick=e=>{if(e.target===o)close()};
 o.innerHTML=`<div><b>${escapeHtml(title)}</b>${input===null?'':`<label>اسم الحساب<input id="lpName" value="${escapeHtml(input)}"></label>`}</div>`;
 buttons.concat([['رجوع','secondary',close]]).forEach(([t,c,fn])=>{const b=document.createElement('button');b.textContent=t;b.className=c;b.onclick=fn;o.firstChild.appendChild(b)});
 document.body.appendChild(o);}
function done(msg){persist();renderExpenseAccountsPage();close();toast(msg)}
function menu(id){
 const a=db.expenseAccounts.find(x=>String(x.id)===String(id));if(!a||a.fixed)return;
 const same=x=>String(x.accountId)===String(a.id);
 const used=()=>db.expenseInvoices.some(i=>i.lines.some(same))||(db.operatingExpenses||[]).some(same);
 box(a.name,null,[
  ['تعديل اسم الحساب','',()=>box('تعديل اسم الحساب',a.name,[['حفظ','green',()=>{
    const n=document.getElementById('lpName').value.trim();if(!n)return toast('أدخل اسم الحساب');
    if(db.expenseAccounts.some(x=>x!==a&&x.name===n))return toast('يوجد حساب بهذا الاسم');
    a.name=n;
    db.expenseInvoices.forEach(i=>i.lines.filter(same).forEach(l=>l.category=n));
    (db.operatingExpenses||[]).filter(same).forEach(e=>e.category=n);
    done('تم تعديل اسم الحساب')}]])],
  ['مسح الحساب','secondary',()=>{
    if(used())return toast('لا يمكن مسح الحساب لأنه يحمل سندات');
    box('تأكيد مسح: '+a.name,null,[['نعم، امسح','',()=>{db.expenseAccounts=db.expenseAccounts.filter(x=>x!==a);done('تم مسح الحساب')}]])}]]);
}
let timer,row,x0,y0;
const stop=()=>{clearTimeout(timer);row?.classList.remove('press');row=null};
const body=document.getElementById('expAccRows');
body.addEventListener('pointerdown',e=>{stop();row=e.target.closest('tr.lp');if(!row)return;x0=e.clientX;y0=e.clientY;row.classList.add('press');
 const id=row.dataset.acc;timer=setTimeout(()=>{stop();navigator.vibrate?.(30);menu(id)},600)});
body.addEventListener('pointermove',e=>{if(row&&Math.hypot(e.clientX-x0,e.clientY-y0)>10)stop()});
['pointerup','pointercancel','pointerleave'].forEach(t=>body.addEventListener(t,stop));
body.addEventListener('contextmenu',e=>{if(e.target.closest('tr.lp'))e.preventDefault()});
})();

(function(){
const groups=()=>{const m=new Map();expInvLedger().forEach(r=>{const k=String(r.inv.dayId||r.inv.date);(m.get(k)||m.set(k,[]).get(k)).push(r)});return m};
const sum=rows=>rows.reduce((a,r)=>a+Number(r.l.amount||0),0);
const title=rows=>rows[0].inv.dayId?whName(rows[0].inv.dayId):expenseDateLabel(rows[0].inv.date);
function openDay(k){
 const rows=groups().get(k);if(!rows)return;
 const o=document.createElement('div');o.className='modal show';o.id='expDayModal';
 o.innerHTML=`<div class="dialog" style="width:min(900px,100%)"><div class="heading"><div><h2>كشف مصروفات: ${escapeHtml(title(rows))}</h2></div><button class="secondary">إغلاق</button></div>
 <div class="tablewrap"><table><thead><tr><th>التاريخ</th><th>نوع المصروف</th><th>اسم الحساب</th><th>البيان</th><th>المبلغ</th></tr></thead><tbody>${rows.map(({inv,l})=>`<tr><td>${expenseDateLabel(inv.date)}</td><td>${escapeHtml(l.category)}</td><td>${escapeHtml(l.ownerName||'—')}</td><td>${escapeHtml(l.note||'—')}</td><td>${money(l.amount)}</td></tr>`).join('')}</tbody></table></div>
 <div class="totalbox"><div class="totalrow big"><span>الإجمالي لفواتير اليوم</span><b>${money(sum(rows))}</b></div></div></div>`;
 o.onclick=e=>{if(e.target===o||e.target.closest('button'))o.remove()};
 document.body.appendChild(o);
}
const wrap=document.getElementById('expAccLedger').closest('.tablewrap');
const cards=document.createElement('div');cards.id='expDayCards';wrap.after(cards);wrap.style.display='none';
const render=renderExpenseAccountsPage;
renderExpenseAccountsPage=function(){
 render();cards.innerHTML='';
 const list=[...groups()].sort((a,b)=>String(b[1][0].inv.date).localeCompare(String(a[1][0].inv.date)));
 list.forEach(([k,rows])=>{const b=document.createElement('button');
  b.innerHTML=`<span>${escapeHtml(title(rows))}<small>${expenseDateLabel(rows[0].inv.date)}، عدد المعاملات: ${rows.length}</small></span><span class="amt">${money(sum(rows))}</span>`;
  b.onclick=()=>openDay(k);cards.appendChild(b)});
 if(!list.length)cards.textContent='لا توجد فواتير مصروفات';
};
})();

(function(){
/* إظهار فاتورة اليوم في كشف البياع بمبلغها وتفاصيلها، دون تغيير الرصيد */
function fill(){
 (db.customers||[]).forEach(c=>(c.transactions||[]).forEach(t=>{
  if(t.type!=='فاتورة بيع'||t.detailed)return;
  const sale=(db.sales||[]).find(x=>x.id===t.ref);if(!sale)return;
  const paid=Number(sale.paid||0),total=Number(sale.total||0);
  if(Math.abs(Number(t.debit||0)-Number(t.credit||0)-(total-paid))>0.01)return;
  t.debit=total;t.credit=paid;t.detailed=true;
  t.note='فاتورة يوم: '+whName(sale.warehouse)+'\n'+sale.items.map(x=>x.name+' '+x.qty+' × '+money(x.price)).join('\n')+'\nالمدفوع '+money(paid)+'، المتبقي '+money(total-paid);
 }));
}
const render=renderAccountModule;
renderAccountModule=function(kind){if(kind==='customer')fill();return render(kind)};
})();

(function(){
/* فواتير البياع: سطر لكل يوم من توزيع اليوم */
function distRows(c,g){
 return (db.warehouses||[]).filter(w=>String(w.groupId)===String(g.id)).flatMap(w=>{
  const day=String(w.id);
  const bought=db.purchases.filter(p=>String(p.wh)===day).reduce((a,p)=>a+Number(p.qty||0),0);
  const spent=(db.expenseInvoices||[]).filter(i=>String(i.dayId)===day).reduce((a,i)=>a+Number(i.total||0),0);
  let qtySum=0,buy=0;
  (db.sales||[]).filter(s=>String(s.warehouse)===day&&s.customerId===c.id).forEach(s=>s.items.forEach(x=>{
   let q=0,v=0;(x.lotAllocations||[]).forEach(a=>{const p=db.purchases.find(p=>p.id===a.purchaseId);if(p){q+=Number(a.qty);v+=a.qty*p.cost}});
   qtySum+=Number(x.qty);buy+=v+Math.max(0,x.qty-q)*Number(x.cost||0)}));
  return qtySum?[{date:w.date,qty:qtySum,buy:Math.round(buy*100)/100,exp:Math.round((bought?spent/bought:0)*qtySum*100)/100}]:[];
 });
}
const base=invsIn;
invsIn=(c,g)=>base(c,g).concat(distRows(c,g)).sort((x,y)=>String(x.date).localeCompare(String(y.date)));
})();

(function(){
const page=document.getElementById('purchases');
const fxPanel=document.getElementById('fxCurrency').closest('.panel');
const payGrid=document.getElementById('buyPaid').closest('.formgrid');
const retPanel=document.getElementById('purchaseReturnRows').closest('.panel');
const make=(text,fn)=>{const b=document.createElement('button');b.type='button';b.className='secondary';b.textContent=text;b.style.marginTop='12px';b.onclick=fn;return b};
const box=document.createElement('div');box.className='field';box.style.marginTop='10px';
box.innerHTML='<label>طريقة الدفع</label><select id="buyType"><option value="credit">آجل</option><option value="cash">نقد</option><option value="partial">جزئي</option></select>';
const type=box.querySelector('select');
let open=false,fxOpen=false;
const payBtn=make('',()=>{open=!open;show()});
const fxBtn=make('💱 الدفع بالعملات',()=>{fxOpen=!fxOpen;show()});
fxPanel.before(payBtn,box,fxBtn);
function show(){
 const paying=open&&type.value!=='credit';
 payBtn.textContent='💳 نوع الدفع: '+type.options[type.selectedIndex].text;
 box.style.display=open?'':'none';fxBtn.style.display=paying?'':'none';
 fxPanel.style.display=paying&&fxOpen?'':'none';payGrid.style.display=paying?'':'none';
 document.getElementById('buyPaid').readOnly=type.value==='cash';
}
const pay=renderPurchasePayment;
renderPurchasePayment=function(){
 const paid=document.getElementById('buyPaid');
 if(type.value==='cash'){const total=purchaseDraft.reduce((a,x)=>a+Number(x.total||0),0);paid.value=Math.max(0,Math.round((total-fxTotal())*100)/100)}
 pay();
};
type.onchange=()=>{document.getElementById('buyPaid').value='0';if(type.value==='credit'){fxPaymentLines=[];fxOpen=false}renderPurchasePayment();show()};
function reset(){type.value='credit';open=fxOpen=false;type.onchange()}
const save=makePurchase;
makePurchase=function(){
 if(type.value==='partial'&&!(Number(val('buyPaid'))>0||fxTotal()>0))return toast('أدخل المبلغ المدفوع');
 renderPurchasePayment();save();if(!purchaseDraft.length)reset();
};
const clear=clearPurchaseDraft;
clearPurchaseDraft=function(){clear();reset()};
/* المرتجعات */
const retBtn=make('↩ مرتجع مشتريات',()=>{retPanel.style.display=retPanel.style.display?'':'none'});
retPanel.before(retBtn);retPanel.style.display='none';
retPanel.querySelector('button').textContent='＋ مرتجع جديد';
reset();
})();

(function(){
/* مجموعة الأيام ثم اليوم */
['buyWh','exDay','posWh'].forEach(id=>{
 const day=document.getElementById(id);if(!day)return;
 const field=document.createElement('div');field.className='field';
 field.innerHTML='<label>مجموعة الأيام</label><select></select>';
 const group=field.querySelector('select');
 (day.closest('.field')||day).before(field);
 let chosen=false;
 const watch=new MutationObserver(()=>sync());
 function sync(){
  watch.disconnect();
  const groups=db.dayGroups||[],days=db.warehouses||[],before=day.value;
  const current=days.find(w=>String(w.id)===before);
  let gid=chosen&&groups.some(g=>String(g.id)===group.value)?group.value:String(current?.groupId??groups[groups.length-1]?.id??'');
  group.innerHTML=groups.map(g=>`<option value="${g.id}">${escapeHtml(g.name)}${g.start&&g.end?` (من ${expenseDateLabel(g.start)} إلى ${expenseDateLabel(g.end)})`:''}</option>`).join('');
  group.value=gid;
  const list=days.filter(w=>String(w.groupId)===gid).sort((a,b)=>String(a.date).localeCompare(String(b.date)));
  day.innerHTML=list.map(w=>`<option value="${w.id}">${escapeHtml(w.name)}</option>`).join('')||'<option value="">لا توجد أيام في هذه المجموعة</option>';
  if(list.some(w=>String(w.id)===before))day.value=before;
  watch.observe(day,{childList:true});
  if(day.value!==before)day.dispatchEvent(new Event('change'));
 }
 group.onchange=()=>{chosen=true;sync()};
 sync();
});
})();

(function(){
/* موزع القات: الدفع آجل تلقائياً */
const type=document.getElementById('payType'),field=type.closest('.field');
const el=id=>document.getElementById(id);
const hidden=[el('saleCashbox').closest('.field'),el('paidCurrency').closest('.row'),el('paidBase').closest('.row')];
const btn=document.createElement('button');btn.type='button';btn.className='secondary';btn.style.cssText='width:100%;margin-top:7px';
field.closest('.row').before(btn);
let open=false;
function show(){
 btn.textContent='💳 نوع الدفع: '+type.options[type.selectedIndex].text;
 field.style.display=open?'':'none';
 hidden.forEach(h=>h.style.display=open&&type.value!=='credit'?'':'none');
}
function reset(){open=false;type.value='credit';el('paidCurrency').value=db.settings.currency;paymentChanged();show()}
btn.onclick=()=>{open=!open;show()};
type.addEventListener('change',()=>{if(type.value!=='cash')el('paid').value=0;if(type.value==='credit')el('paidCurrency').value=db.settings.currency;renderPosCashInfo();show()});
const sell=completeSale;
completeSale=function(){const had=cart.length;sell();if(had&&!cart.length)reset()};
reset();
/* إعادة الضبط بعد تحميل البيانات */
const open_=go;
go=function(id,b){open_(id,b);if(id==='pos'&&!cart.length)reset()};
})();
