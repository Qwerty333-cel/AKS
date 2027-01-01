'use strict';
const $ = s => document.querySelector(s);
const shapes = {
 cap:'M2 9 12 4l10 5-10 5Zm4 2v6q6 5 12 0v-6m4-2v7',
 users:'M15 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2M12 7.5a3.5 3.5 0 1 1-7 0 3.5 3.5 0 1 1 7 0M16 4a3.5 3.5 0 0 1 0 7m2 4a4 4 0 0 1 4 4v2',
 book:'M12 6Q8 3 2 5v14q6-2 10 1 4-3 10-1V5q-6-2-10 1v14',
 history:'M3 5v5h5M3 10a9 9 0 1 1 1 7m8-10v5l4 2',
 bell:'M4 17q2-3 2-8a6 6 0 1 1 12 0q0 5 2 8H4m6 3q2 3 4 0',
 database:'M4 6a8 3 0 1 0 16 0 8 3 0 1 0-16 0v12a8 3 0 0 0 16 0V6M4 12a8 3 0 0 0 16 0',
 close:'M6 6l12 12M6 18 18 6',plus:'M12 4v16M4 12h16',
 search:'M17 10a7 7 0 1 1-14 0 7 7 0 1 1 14 0m-2 5 6 6',
 refresh:'M20 5v5h-5m-11 9v-5h5m11-4A8 8 0 0 0 5 7m-1 7a8 8 0 0 0 15 3',
 edit:'M4 16 16 4q1-1 2 0l2 2q1 1 0 2L8 20l-5 1Zm10-10 4 4',
 trash:'M3 6h18M9 6V3h6v3M5 6l1 15h12l1-15M10 10v7m4-7v7',
 prev:'m14 6-6 6 6 6',next:'m10 6 6 6-6 6'
};
const icon = name => '<svg aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="'+shapes[name]+'"/></svg>';
document.querySelectorAll('[data-icon]').forEach(el=>el.innerHTML=icon(el.dataset.icon));
const esc = v => String(v??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const titles={students:'Студенты',groups:'Группы',audit:'Журнал изменений',notices:'Уведомления'};
const actions={CREATE:'Создание',UPDATE:'Изменение',DELETE:'Удаление'};
const funds={BUDGET:'Бюджет',CONTRACT:'Контракт'};
const statuses={PENDING:'В очереди',DEMO:'Без отправки',SENT:'Отправлено',ERROR:'Ошибка SMTP'};
const tabData={
 students:['Фамилия, имя или почта','Студент','Группа','Курс','Основа обучения','Действия'],
 groups:['Шифр, направление или куратор','Группа','Направление','Курс','Куратор','Студентов','Действия'],
 audit:['Поиск по событию или данным','Дата и время','Действие','Объект','Данные записи'],
 notices:['Поиск по теме или тексту','Дата и время','Тема','Статус','Письмо']
};
let data={students:[],groups:[],audit:[],notices:[]}, info, tab='students', page=1, reverse=false, seq=0, timer;
const size=8;
const groupById=id=>data.groups.find(g=>g.id===id);
const date=s=>new Date(s).toLocaleString('ru-RU',{dateStyle:'short',timeStyle:'medium'});
const options=(items,selected)=>items.map(([v,t])=>'<option value="'+esc(v)+'" '+(String(v)===String(selected)?'selected':'')+'>'+esc(t)+'</option>').join('');
const groupOptions=()=>data.groups.map(g=>[g.id,g.code]);
const editable=()=>tab==='students'||tab==='groups';
function toast(message){
 clearTimeout(timer);$('#toast').textContent=message;$('#toast').hidden=false;
 timer=setTimeout(()=>$('#toast').hidden=true,3000);
}
async function api(path,method='GET',body){
 const r=await fetch('api/'+path,{method,headers:{Accept:'application/json',...(body?{'Content-Type':'application/json'}:{})},body:body?JSON.stringify(body):undefined});
 if(r.status===204)return;
 const obj=await r.json().catch(()=>null);
 if(!r.ok||!obj)throw Error(obj?.message||'Не удалось выполнить запрос ('+r.status+')');
 return obj;
}
function filter(id,title,items,selected){
 return '<select id="'+id+'" aria-label="'+title+'">'+options([['',title],...items],selected)+'</select>';
}
function filters(keep,group){
 const old=keep?$('#one')?.value:'',second=keep?$('#two')?.value:'';
 let html='';
 if(tab==='students')html=filter('one','Все группы',groupOptions(),group||old)+filter('two','Все основы',Object.entries(funds),second);
 if(tab==='groups')html=filter('one','Все курсы',[1,2,3,4,5,6].map(i=>[i,i+' курс']),old);
 if(tab==='audit')html=filter('one','Все действия',Object.entries(actions),old);
 if(tab==='notices')html=filter('one','Все статусы',Object.entries(statuses),old);
 $('#filters').innerHTML=html;
}
function show(t,group){
 tab=t;page=1;reverse=false;
 $('h1').textContent=titles[t];document.title=titles[t]+' · Кампус';
 document.querySelectorAll('[data-tab]').forEach(b=>b.classList.toggle('active',b.dataset.tab===t));
 $('#search').value='';$('#search').placeholder=tabData[t][0];
 $('#add').hidden=!editable();
 $('#add').innerHTML=icon('plus')+(t==='students'?'Добавить студента':'Добавить группу');
 $('#formats').hidden=!info?.events||!editable();
 $('#json').href='api/'+t+'?format=json';$('#xml').href='api/'+t+'?format=xml';
 $('#stats').hidden=!editable();
 filters(false,group);render();
 if(!editable())load();
}
async function load(){
 const version=++seq;
 try{
  const first=!info;
  const meta=info||await api('info');
  const keys=['groups','students',...(meta.events?['audit','notices']:[])];
  const lists=await Promise.all(keys.map(k=>api(k)));
  if(version!==seq)return;
  const changed=JSON.stringify(data[tab])!==JSON.stringify(lists[keys.indexOf(tab)]);
  info=meta;keys.forEach((k,i)=>data[k]=lists[i]);
  $('#platform').textContent=info.platform;$('#state').textContent='База подключена';$('#state').className='ok';
  document.querySelectorAll('.events').forEach(e=>e.hidden=!info.events);
  $('#alert').hidden=true;
  $('#stats').innerHTML=[[data.students.length,'Студентов'],[data.groups.length,'Групп'],[data.students.filter(s=>s.funding==='BUDGET').length,'На бюджете']].map(([n,t])=>'<div class="metric"><strong>'+n+'</strong>'+t+'</div>').join('');
  if(first)show('students');
  else if(editable()){filters(true);render()}else if(changed)render();
 }catch(err){
  $('#alert').hidden=false;$('#alert').textContent='Ошибка соединения. Проверьте, запущен ли сервер, и обновите данные. '+err.message;
  $('#state').textContent='Нет связи';$('#state').className='';
 }
}
function buttons(id){
 return '<div class="rowActions"><button data-edit="'+id+'" title="Изменить" aria-label="Изменить">'+icon('edit')+'</button><button class="delete" data-delete="'+id+'" title="Удалить" aria-label="Удалить">'+icon('trash')+'</button></div>';
}
function row(r){
 let cells;
 if(tab==='students'){
  const g=groupById(r.groupId);
  const initials=r.name.split(/\s+/).slice(0,2).map(x=>x[0]).join('').toUpperCase();
  cells=['<div class="person"><span class="avatar c'+r.id%5+'">'+esc(initials)+'</span><div><b>'+esc(r.name)+'</b><div class="sub">'+esc(r.email)+'</div></div></div>',
  '<button class="tag" data-group="'+r.groupId+'" title="Показать группу">'+esc(g?.code||'—')+'</button>',(g?.course||'—')+' курс',
  '<span class="fund '+(r.funding==='CONTRACT'?'pay':'')+'">'+funds[r.funding]+'</span>',buttons(r.id)];
 }else if(tab==='groups'){
  cells=['<button class="tag" data-group="'+r.id+'" title="Посмотреть состав">'+esc(r.code)+'</button>',esc(r.program),r.course+' курс',esc(r.curator),data.students.filter(x=>x.groupId===r.id).length,buttons(r.id)];
 }else if(tab==='audit'){
  const d=JSON.parse(r.details);
  cells=[date(r.occurred),actions[r.action],(r.kind==='group'?'Группа':'Студент')+' № '+r.entityId,
  '<details><summary>'+esc(d.name||d.code)+'</summary><pre>'+esc(JSON.stringify(d,null,2))+'</pre></details>'];
 }else{
  cells=[date(r.occurred),esc(r.subject),statuses[r.status],'<details><summary>Открыть</summary><pre>'+esc(r.body)+'</pre></details>'];
 }
 return '<tr class="'+(editable()?'editable':'')+'">'+cells.map(x=>'<td>'+x+'</td>').join('')+'</tr>';
}
function render(){
 const query=$('#search').value.trim().toLowerCase(),a=$('#one')?.value,b=$('#two')?.value;
 const items=data[tab].filter(r=>{
  if(tab==='students'&&((a&&r.groupId!=a)||(b&&r.funding!==b)))return false;
  if(tab==='groups'&&a&&r.course!=a)return false;
  if(tab==='audit'&&a&&r.action!==a)return false;
  if(tab==='notices'&&a&&r.status!==a)return false;
  return [...Object.values(r),actions[r.action],groupById(r.groupId)?.code,funds[r.funding],statuses[r.status]].join(' ').toLowerCase().includes(query);
 });
 if(editable())items.sort((x,y)=>(x.name||x.code).localeCompare(y.name||y.code,'ru'));
 if(reverse)items.reverse();
 const count=Math.max(1,Math.ceil(items.length/size));
 page=Math.min(count,Math.max(1,page));
 const start=(page-1)*size;
 const head=tabData[tab].slice(1).map((s,i)=>'<th>'+(i?s:'<button id="sort">'+s+' '+(reverse===editable()?'↓':'↑')+'</button>')+'</th>').join('');
 const empty=data[tab].length?'Измените запрос или фильтры.':tab==='audit'?'Измените группу или данные студента. Событие появится здесь.':tab==='notices'?'Здесь появятся письма об удалении студентов и групп.':'Добавьте первую запись с помощью кнопки вверху.';
 $('#table').innerHTML=items.length?'<table><thead><tr>'+head+'</tr></thead><tbody>'+items.slice(start,start+size).map(row).join('')+'</tbody></table>':'<div class="empty"><b>'+(data[tab].length?'Ничего не найдено':'Пока нет записей')+'</b>'+empty+'</div>';
 $('#total').textContent=items.length?(start+1)+'–'+Math.min(start+size,items.length)+' из '+items.length:'0 записей';
 let p='<button data-page="'+(page-1)+'" aria-label="Назад" '+(page===1?'disabled':'')+'>'+icon('prev')+'</button>';
 for(let i=Math.max(1,Math.min(page-1,count-2));i<=Math.min(count,Math.max(3,page+1));i++)p+='<button data-page="'+i+'" class="'+(i===page?'active':'')+'">'+i+'</button>';
 $('#pages').innerHTML=p+'<button data-page="'+(page+1)+'" aria-label="Далее" '+(page===count?'disabled':'')+'>'+icon('next')+'</button>';
}
function openForm(id,remove=false){
 const kind=tab,isStudent=kind==='students',record=data[kind].find(r=>r.id==id)||{};
 if(isStudent&&!data.groups.length){show('groups');toast('Сначала создайте группу');return}
 const form=$('#form'),modal=$('#modal');
 $('#error').hidden=true;
 $('#heading').textContent=(remove?'Удалить ':id?'Изменить ':'Добавить ')+(isStudent?'студента':'группу')+(remove?'?':'');
 $('#submit').textContent=remove?'Удалить':'Сохранить';$('#submit').className=remove?'danger':'primary';
 const input=(label,key,attrs)=>'<label>'+label+'<input required name="'+key+'" value="'+esc(record[key])+'" '+attrs+'></label>';
 const select=(label,key,values,def)=>'<label>'+label+'<select required name="'+key+'">'+options(values,record[key]??def)+'</select></label>';
 $('#fields').innerHTML=remove?'<div>Запись «'+esc(record.name||record.code)+'» будет удалена. Отменить это действие нельзя.</div>':isStudent?
 input('Фамилия и имя','name','maxlength="100" placeholder="Иванов Никита"')+input('Электронная почта','email','type="email" maxlength="160" placeholder="ivanov@example.org"')+
 input('Возраст','age','type="number" min="14" max="100" placeholder="18"')+
 select('Группа','groupId',[['','Выберите группу'],...groupOptions()],$('#one')?.value)+select('Основа обучения','funding',Object.entries(funds),'BUDGET'):
 input('Шифр группы','code','maxlength="24" placeholder="ИВТ-21"')+input('Направление','program','maxlength="120"')+input('Курс','course','type="number" min="1" max="6"')+input('Куратор','curator','maxlength="100"');
 form.onsubmit=async e=>{
  e.preventDefault();
  const payload=Object.fromEntries(new FormData(form));
  for(const k of ['age','course','groupId'])if(k in payload)payload[k]=Number(payload[k]);
  $('#submit').disabled=true;$('#close').disabled=true;$('#cancel').disabled=true;
  try{
   const saved=await api(kind+(id?'/'+id:''),remove?'DELETE':id?'PUT':'POST',remove?undefined:payload);
   await load();
   if(!remove&&tab===kind){
    $('#search').value='';filters(false);
    const key=isStudent?'name':'code';
    const sorted=[...data[tab]].sort((x,y)=>x[key].localeCompare(y[key],'ru'));
    if(reverse)sorted.reverse();
    page=1+Math.floor(sorted.findIndex(x=>x.id===saved.id)/size);render();
   }
   modal.close();
   toast(remove?'Запись удалена':'Данные сохранены');
  }catch(err){$('#error').hidden=false;$('#error').textContent=err.message}
  finally{$('#submit').disabled=false;$('#close').disabled=false;$('#cancel').disabled=false}
 };
 modal.oncancel=e=>{if($('#submit').disabled)e.preventDefault()};
 modal.showModal();
}
$('nav').onclick=e=>{const b=e.target.closest('[data-tab]');if(b)show(b.dataset.tab)};
$('#add').onclick=()=>openForm();
$('#cancel').onclick=$('#close').onclick=()=>$('#modal').close();
$('#refresh').onclick=()=>load();
$('#filters').onchange=$('#search').oninput=()=>{page=1;render()};
$('.panel').onclick=e=>{
 const b=e.target.closest('button');if(!b)return;
 const d=b.dataset;
 if(d.edit)openForm(d.edit);
 if(d.delete)openForm(d.delete,true);
 if(d.group)show('students',d.group);
 if(d.page){page=Number(d.page);render()}
 if(b.id==='sort'){reverse=!reverse;page=1;render()}
};
load();
setInterval(()=>{if(!document.hidden&&!editable()&&info?.events)load()},3000);
