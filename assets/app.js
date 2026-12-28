const $=id=>document.getElementById(id);
const esc=v=>String(v??'').replace(/[&<>"']/g,c=>'&#'+c.charCodeAt(0)+';');
const app=window.Android;
const disk={
 get(k,v){try{return JSON.parse(localStorage.getItem('g3.'+k))??v}catch(e){return v}},
 // A full or blocked storage must not break the app.
 set(k,v){try{localStorage.setItem('g3.'+k,JSON.stringify(v))}catch(e){}}
};
const REPO='https://github.com/enggarhakim/gratisin';
// GitHub reports the current address with each update check.
const repo=()=>update&&update.repo||REPO;
const NAMES={Steam:'Steam','Epic Games Store':'Epic Games',GOG:'GOG','Itch.io':'itch.io',Bonus:'Giveaways PC',Android:'Android',iOS:'iOS',Xbox:'Xbox',PlayStation:'PlayStation',Nintendo:'Nintendo','DRM-Free':'DRM-Free'};
const CATEGORIES=Object.keys(NAMES);
// name: [on dark, on light]
const ACCENTS={mint:['#91d8b6','#116b4e'],lime:['#b9dd62','#4c6600'],cyan:['#68d0e2','#006475'],blue:['#93bdfc','#1d58ad'],violet:['#c4acfb','#6440b0'],pink:['#f29ac3','#a3306a'],orange:['#fbab74','#944400'],amber:['#efc452','#735400']};
const FONTS={ubuntu:['Ubuntu','Ubuntu'],inter:['Inter','Inter'],atkinson:['Atkinson Hyperlegible','Atkinson'],jakarta:['Plus Jakarta Sans','Jakarta'],cousine:['Cousine','Cousine']};
const SIZES=[15,30,50];

// Values saved by 2.x were plain strings.
const old=k=>{try{return localStorage.getItem(k)}catch(e){return null}};
const upgraded=!!old('groups21');
let lang=disk.get('lang',old('lang')||'id');
let mode=disk.get('mode',({light:'light',dark:'dim',amoled:'oled'})[old('theme')]||'system');
let accent=disk.get('accent','mint'),font=disk.get('font','ubuntu'),size=disk.get('size',15);
let order=disk.get('order',[]).filter(c=>NAMES[c]);
const custom=()=>order.length>0;
const sequence=()=>[...order,...CATEGORIES.filter(c=>!order.includes(c))];
let games=disk.get('games',[]),fx=disk.get('fx',{}),stamps=disk.get('times',{}),health=disk.get('health',{}),soon=disk.get('soon',[]);
let page='feed',from='feed',store='',sort='',current=0,pos=0,busy=false,failed=[],visible=[],loadedAt=0,shown=null;
const t=(id,en)=>lang==='id'?id:en;
const pick=v=>Array.isArray(v)?v[lang==='id'?0:1]:v;
const locale=()=>lang==='id'?'id-ID':'en-GB';
const icon=(d,box=24)=>'<svg viewBox="0 0 '+box+' '+box+'" aria-hidden="true"><path d="'+d+'"/></svg>';
const I={back:'M15 5l-7 7 7 7',next:'M9 5l7 7-7 7',out:'M8 16 17 7M9 7h8v8',game:'M7 8h10a4 4 0 0 1 4 4l.5 4a2.4 2.4 0 0 1-4.5 1l-1-2H8l-1 2a2.4 2.4 0 0 1-4.5-1L3 12a4 4 0 0 1 4-4zM8 10.5v3M6.5 12h3M16 12h.01',phone:'M7 3h10v18H7zM11 18h2',play:'M6 4l13 8-13 8z',tag:'M4 4h8l8 8-8 8-8-8zM8 8h.01',cloud:'M7 18h10a4 4 0 0 0 .5-8A6 6 0 0 0 6 9.5a4.3 4.3 0 0 0 1 8.5z',money:'M3 7h18v11H3zM12 10v5M7 12.5h.01M17 12.5h.01',
 all:'M4 4h6v6H4zM14 4h6v6h-6zM4 14h6v6H4zM14 14h6v6h-6z',gift:'M4 12h16v8H4zM3 8h18v4H3zM12 8v12M12 8C4 8 6 1 12 8c6-7 8 0 0 0',unlock:'M5 11h14v10H5zM8 11V7a4 4 0 0 1 7.7-1.5M12 15v2',console:'M7 6h10v12H7zM7 6H5a3 3 0 0 0-3 3v6a3 3 0 0 0 3 3h2M17 6h2a3 3 0 0 1 3 3v6a3 3 0 0 1-3 3h-2M4.5 10h.01M19.5 14h.01',
 look:'M12 3a9 9 0 1 0 0 18zM12 3a9 9 0 0 1 0 18',list:'M9 6h11M9 12h11M9 18h11M4 6h.01M4 12h.01M4 18h.01',bell:'M6 16V11a6 6 0 0 1 12 0v5l2 2H4zM10 21h4',down:'M12 4v11M7 10.5l5 5 5-5M5 20h14',more:'M5 12h.01M12 12h.01M19 12h.01'};
const MARKS={'':I.all,Bonus:I.gift,'DRM-Free':I.unlock,Nintendo:I.console};
const logo=c=>LOGOS[c]?icon(LOGOS[c][1],LOGOS[c][0]).replace('<svg','<svg class="logo"'):icon(MARKS[c]);

/* ---------- look ---------- */
const systemDark=matchMedia('(prefers-color-scheme: dark)');
function applyTheme(){
 const night=app?app.night():systemDark.matches;
 const look=mode==='system'?(night?'dim':'light'):mode;
 const color=ACCENTS[accent][look==='light'?1:0];
 document.body.className=look;document.body.dataset.font=font;
 document.body.style.setProperty('--accent',color);
 document.body.style.setProperty('--on',look==='light'?'#ffffff':'#17191c');
 if(app)app.colors(getComputedStyle(document.body).getPropertyValue('--bg').trim(),color)
}
systemDark.addListener(applyTheme);
function apply(){
 document.documentElement.lang=lang;applyTheme();
 if(app)app.language(lang==='en');
 $('query').placeholder=t('Cari game atau aplikasi','Search games or apps');
 $('refresh').ariaLabel=t('Muat ulang','Refresh');$('stores').ariaLabel=t('Kategori','Categories');$('sort').ariaLabel=t('Urutkan','Sort');
 $('home').lastElementChild.textContent=t('Gratis','Free');$('prefs').lastElementChild.textContent=t('Pengaturan','Settings');
 $('sort').innerHTML=[['',custom()?t('Sesuai urutan kategori','By category order'):t('Langsung ke toko dulu','Direct offers first')],['value',t('Harga tertinggi','Highest price')],['end',t('Segera berakhir','Ending soon')],['az','A–Z'],['za','Z–A']].map(([v,n])=>'<option value="'+v+'">'+n+'</option>').join('');
 $('sort').value=sort;render();
 if(page==='settings')settings()
}

/* ---------- offers ---------- */
const day=(v,o)=>new Date(v).toLocaleDateString(locale(),o||{day:'numeric',month:'short',year:'numeric'});
function clock(ms){return new Date(ms).toLocaleString(locale(),{day:'numeric',month:'short',hour:'2-digit',minute:'2-digit',hour12:false})}
const rupiah=v=>'Rp'+Math.round(v).toLocaleString('id-ID');
const name=g=>g.title.replace(/\s*(\((Epic Games( Store)?|Steam|GOG|Itch\.?io|IndieGala|Mobile)\) )?((Steam|Key|DLC) )*Giveaway$/i,'');
const mobile=g=>['Google Play','App Store'].includes(g.platforms);
const ends=g=>/^20\d\d-\d\d-\d\d/.test(g.end_date)?g.end_date.slice(0,10):'';
function active(g){
 // Epic Games gives the exact time, other sources only a date.
 if(g.ends)return Date.parse(g.ends)>Date.now();
 const d=new Date(),today=d.getFullYear()+'-'+String(d.getMonth()+1).padStart(2,'0')+'-'+String(d.getDate()).padStart(2,'0');
 return !ends(g)||ends(g)>=today
}
function dollars(g){const m=String(g.worth||'').trim().match(/^\$([0-9]+(?:\.[0-9]+)?)$/);return m?Number(m[1]):0}
function price(g){const normal=dollars(g)*fx.idr;return (normal>0?'<s>≈'+rupiah(normal)+'</s>':'')+'<b>Rp0</b>'}
const site=g=>{try{return new URL(g.link).hostname.replace(/^www\./,'')}catch(e){return ''}};
function place(g){
 if(mobile(g))return g.platforms;
 if(g.store)return {Android:'Google Play',iOS:'App Store'}[g.store]||NAMES[g.store];
 return site(g)||t('situs lain','another site')
}
/** What the claim link opens, in words. */
function route(g){
 if(mobile(g)||g.store)return t('Langsung ke ','Opens ')+place(g);
 const key=g.platforms.split(',').map(p=>p.trim()).find(p=>/^(steam|epic games store|gog|itch\.?io)$/i.test(p));
 return key?t('Untuk ','For ')+key.replace(' Store','')+' · '+t('lewat ','via ')+place(g):t('Lewat ','Via ')+place(g)
}
function art(g){
 const url=String(g.image||g.thumbnail||'');
 return '<div class="art'+(mobile(g)?' square':'')+'">'+icon(mobile(g)?I.phone:I.game)+(url.startsWith('https://')?'<img loading="lazy" alt="" src="'+esc(url)+'">':'')+'</div>'
}
document.addEventListener('error',e=>{if(e.target.tagName==='IMG')e.target.remove()},true);

function live(){return games.map(g=>g.offers.filter(active)).filter(o=>o.length)}
function chips(groups){
 const count={};
 for(const offers of groups)for(const c of new Set(offers.flatMap(o=>o.tags||[])))count[c]=(count[c]||0)+1;
 $('stores').innerHTML=[['',t('Semua','All'),groups.length],...sequence().map(c=>[c,NAMES[c],count[c]||0])].map(([c,n,k])=>
  '<button data-store="'+c+'" class="'+(c===store?'active':k?'':'empty')+'" aria-pressed="'+(c===store)+'">'+logo(c)+'<span>'+n+' <i>('+k+')</i></span></button>').join('')
}
function render(){
 const q=$('query').value.trim().toLowerCase(),groups=live(),items=[];
 if(!drag)chips(groups);
 for(const offers of groups){
  const hit=offers.filter(o=>!store||(o.tags||[]).includes(store)).sort((a,b)=>(b.store===store)-(a.store===store));
  if(!hit.length||!offers.some(o=>o.title.toLowerCase().includes(q)))continue;
  items.push({...hit[0],offers:[hit[0],...offers.filter(o=>o!==hit[0])]})
 }
 const rank=sequence(),first=g=>Math.min(99,...(g.tags||[]).map(c=>rank.indexOf(c)));
 // Offers that open the store itself come first: PC and console stores, then app stores, then other websites.
 // A personal category order decides between stores.
 const phone=g=>mobile(g)||g.store==='Android'||g.store==='iOS';
 const direct=g=>store&&g.store===store?0:phone(g)?(!store&&custom()?1:2):g.store?1:3;
 if(!sort)items.sort((a,b)=>direct(a)-direct(b)||(!store&&custom()?first(a)-first(b):0));
 if(sort==='value')items.sort((a,b)=>dollars(b)-dollars(a));
 if(sort==='az'||sort==='za')items.sort((a,b)=>name(a).localeCompare(name(b),lang)*(sort==='az'?1:-1));
 if(sort==='end')items.sort((a,b)=>(ends(a)||'9').localeCompare(ends(b)||'9'));
 const pages=Math.ceil(items.length/size);current=Math.max(0,Math.min(current,pages-1));
 for(const id of ['topPager','bottomPager']){
  $(id).hidden=pages<2;
  $(id).innerHTML='<button class="icon" data-move="-1" aria-label="'+t('Sebelumnya','Previous')+'"'+(current?'':' disabled')+'>'+icon(I.back)+'</button><span>'+(current+1)+' / '+pages+'</span><button class="icon" data-move="1" aria-label="'+t('Berikutnya','Next')+'"'+(current+1<pages?'':' disabled')+'>'+icon(I.next)+'</button>'
 }
 const last=Math.max(0,...Object.values(stamps));
 $('updated').textContent=busy?t('Memperbarui…','Refreshing…'):last?t('Diperbarui ','Updated ')+clock(last):t('Belum diperbarui','Not updated yet');
 $('refresh').disabled=busy;
 $('status').textContent=busy?(games.length?'':t('Memuat promo. Pertama kali bisa agak lama…','Loading offers. The first time can take a while…')):
  failed.length?t('Tidak bisa memperbarui ','Could not refresh ')+failed.join(', ')+t('. Data terakhir yang ditampilkan.','. Showing the last saved data.'):
  items.length?'':t('Tidak ada promo di sini.','No offers here.');
 visible=items.slice(current*size,(current+1)*size);
 $('list').innerHTML=visible.map((g,i)=>'<button class="item" data-id="'+i+'">'+art(g)+'<div class="info"><h3>'+esc(name(g))+'</h3><div class="where">'+esc((['DLC','Early Access'].includes(g.type)?g.type+' · ':'')+route(g))+'</div><div class="price">'+price(g)+(ends(g)?'<span>'+t('s.d. ','until ')+day(ends(g)+'T12:00',{day:'numeric',month:'short'})+'</span>':'')+'</div></div></button>').join('');
 const next=store==='Epic Games Store'&&!q?soon.filter(s=>new Date(s.end)>new Date()):[];
 $('soon').innerHTML=next.length?'<h2>'+t('Segera gratis di Epic Games','Free soon on Epic Games')+'</h2>'+next.map(s=>'<div class="item">'+art({platforms:'',image:s.image})+'<div class="info"><h3>'+esc(s.title)+'</h3><div class="where">'+t('Mulai ','From ')+clock(s.start)+t(' sampai ',' to ')+clock(s.end)+'</div></div></div>').join(''):''
}
async function load(){
 if(busy)return;
 busy=true;render();if(page==='settings')settings();
 try{
  const res=await fetch('/feed',{cache:'no-store'});
  const data=JSON.parse(await res.text());
  if(!Array.isArray(data.items))throw Error();
  games=data.items;failed=data.failed||[];stamps=data.times||stamps;health=data.status||health;soon=data.upcoming||[];if(data.fx&&data.fx.idr)fx=data.fx;
  loadedAt=Date.now();
  disk.set('games',games);disk.set('times',stamps);disk.set('health',health);disk.set('soon',soon);disk.set('fx',fx)
 }catch(e){failed=['GamerPower']}
 busy=false;render();if(page==='settings')settings()
}

/* ---------- category order: hold, then drag ---------- */
let drag=null,hold=0,press=null,suppress=false;
$('stores').addEventListener('contextmenu',e=>e.preventDefault());
$('stores').addEventListener('pointerdown',e=>{
 const b=e.target.closest('button');suppress=false;
 if(!b||!b.dataset.store||e.button)return;
 press={x:e.clientX,y:e.clientY};
 hold=setTimeout(()=>{
  const r=b.getBoundingClientRect(),ghost=document.createElement('div');
  ghost.className='ghost';ghost.innerHTML=b.innerHTML;document.body.append(ghost);
  drag={b,ghost,dx:press.x-r.left,dy:press.y-r.top};b.classList.add('gap');move(press.x,press.y);
  if(app)app.buzz()
 },380)
});
function move(x,y){
 drag.ghost.style.left=x-drag.dx+'px';drag.ghost.style.top=y-drag.dy-6+'px';
 const over=document.elementFromPoint(x,y)?.closest('#stores button');
 if(!over||over===drag.b||!over.dataset.store)return;
 const all=[...$('stores').children];
 if(all.indexOf(over)>all.indexOf(drag.b))over.after(drag.b);else over.before(drag.b)
}
addEventListener('pointermove',e=>{
 if(drag)move(e.clientX,e.clientY);
 else if(press&&Math.hypot(e.clientX-press.x,e.clientY-press.y)>9){clearTimeout(hold);press=null}
});
$('stores').addEventListener('touchmove',e=>{if(drag)e.preventDefault()},{passive:false});
function drop(){
 clearTimeout(hold);press=null;
 if(!drag)return;
 drag.ghost.remove();drag=null;suppress=true;
 order=[...$('stores').children].map(b=>b.dataset.store).filter(Boolean);
 if(order.every((c,i)=>c===CATEGORIES[i]))order=[];
 disk.set('order',order);current=0;apply()
}
addEventListener('pointerup',drop);addEventListener('pointercancel',drop);
$('stores').onclick=e=>{
 if(suppress){suppress=false;return}
 const b=e.target.closest('button');if(!b)return;
 store=b.dataset.store;current=0;render()
};

/* ---------- pages ---------- */
function show(next){
 if(page==='feed'&&next!=='feed')pos=scrollY;
 page=next;
 if(page!=='settings'&&$('sheet').open)$('sheet').close();
 for(const s of ['feed','details','settings','sub'])$(s).hidden=s!==page;
 const inSettings=page==='settings'||page==='sub';
 $('home').className=inSettings?'':'active';$('prefs').className=inSettings?'active':'';
 if(page==='feed')render();if(page==='settings')settings();
 scrollTo(0,page==='feed'?pos:0)
}
function goBack(){
 if(!$('tour').hidden){endTour();return true}
 if($('sheet').open){closeSheet();return true}
 if(page==='feed')return false;
 show(page==='sub'&&from==='settings'?'settings':'feed');return true
}
const top_=title=>'<div class="top"><button class="icon" data-back aria-label="'+t('Kembali','Back')+'">'+icon(I.back)+'</button><h1>'+title+'</h1></div>';
document.addEventListener('click',e=>{if(e.target.closest('[data-back]'))goBack()});

function detail(g){
 shown=g;
 const plain=v=>esc(String(v||'').trim());
 $('details').innerHTML=top_('')+art(g)+'<h1>'+esc(name(g))+'</h1>'+g.offers.map((o,i)=>{
  const meta=[o.type==='Mobile'?'':o.type,o.publisher,ends(o)?t('sampai ','until ')+day(ends(o)+'T12:00'):t('tanpa tanggal akhir','no end date')].filter(Boolean).map(esc).join(' · ');
  return '<section class="offer"><div class="price">'+price(o)+'</div><div class="small">'+meta+'</div>'+
  '<a class="main" href="'+esc(o.link||o.open_giveaway_url)+'">'+(mobile(o)||o.store?t('Buka di ','Open in ')+esc(place(o)):t('Buka halaman klaim','Open claim page'))+icon(I.out)+'</a>'+
  '<div class="small">'+esc(route(o))+(mobile(o)?t('. Pastikan harganya masih gratis sebelum memasang.','. Check that it is still free before installing.'):'')+'</div>'+
  (o.description?'<h3>'+t('Deskripsi','Description')+'</h3><p class="text" data-text="'+i+'.description">'+plain(o.description)+'</p>':'')+
  (o.instructions?'<h3>'+t('Cara klaim','How to claim')+'</h3><p class="text" data-text="'+i+'.instructions">'+plain(o.instructions)+'</p>':'')+
  '<button class="link small" data-original="'+i+'" hidden></button></section>'
 }).join('');
 show('details');if(lang==='id')translateAll(g)
}
async function translateAll(g){
 g.offers.forEach(async(o,i)=>{
  const parts=[...$('details').querySelectorAll('[data-text^="'+i+'."]')];
  const done=(await Promise.all(parts.map(async el=>{
   const source=el.textContent;
   try{
    const res=await fetch('/translate?from='+(mobile(o)?'auto':'en')+'&q='+encodeURIComponent(source));
    const text=res.ok?(await res.text()).trim():'';
    if(!text||text===source||shown!==g)return null;
    el.textContent=text;return {el,source,text}
   }catch(e){return null}
  }))).filter(Boolean);
  const b=$('details').querySelector('[data-original="'+i+'"]');
  if(!done.length||shown!==g||!b)return;
  let original=false;
  const label=()=>b.textContent=original?'Lihat terjemahan':'Diterjemahkan otomatis. Lihat teks asli';
  b.onclick=()=>{original=!original;done.forEach(d=>d.el.textContent=original?d.source:d.text);label()};
  label();b.hidden=false
 })
}

const seg=(key,value,options)=>'<div class="seg" data-key="'+key+'">'+options.map(([v,n])=>'<button data-value="'+v+'" aria-pressed="'+(v===value)+'" class="'+(v===value?'active':'')+'">'+n+'</button>').join('')+'</div>';
const go=(id,label,note='')=>'<button class="row" data-go="'+id+'"><span>'+label+(note?'<small>'+note+'</small>':'')+'</span>'+icon(I.next)+'</button>';
const TOPICS=[['look',I.look,'Tampilan','Appearance'],['list',I.list,'Daftar promo','Offer list'],['notice',I.bell,'Notifikasi','Notifications'],['update',I.down,'Pembaruan aplikasi','App updates'],['sources',I.cloud,'Sumber data','Data sources'],['more',I.more,'Lainnya','More']];
let topic='';
/** The page lists titles only; each one opens its options in a popup. */
function settings(){
 $('settings').innerHTML='<h1>'+t('Pengaturan','Settings')+'</h1><div class="group">'+TOPICS.map(([k,d,id,en])=>'<button class="row topic" data-topic="'+k+'" aria-haspopup="dialog">'+icon(d)+'<span>'+t(id,en)+'</span>'+icon(I.next)+'</button>').join('')+'</div>';
 if(!topic)return;
 const [,,id,en]=TOPICS.find(x=>x[0]===topic);
 $('sheetTitle').textContent=t(id,en);$('sheetClose').ariaLabel=t('Tutup','Close');
 $('sheetBody').innerHTML=options();
 for(const el of $('sheetBody').querySelectorAll('select'))el.value=lang;
 if(!$('sheet').open){$('sheet').showModal();$('sheetBody').scrollTop=0}
 syncNotice(false);showUpdate()
}
function closeSheet(){$('sheet').close()}
$('sheet').addEventListener('close',()=>{
 // Pages opened from a popup keep the topic, so going back reopens it.
 if(page!=='settings'||$('sheet').open)return;
 const b=$('settings').querySelector('[data-topic="'+topic+'"]');topic='';if(b)b.focus({preventScroll:true})
});
$('settings').onclick=e=>{const b=e.target.closest('[data-topic]');if(b){topic=b.dataset.topic;settings()}};
function options(){
 const source=(d,n,url,key,note,stale)=>{
  const h=health[key]||{},old=h.ok&&Date.now()-h.changed>stale*864e5;
  const state=busy?['',t('Mengecek…','Checking…')]:!h.tried?['',t('Belum dicek','Not checked')]:!h.ok?['bad',t('Tidak tersambung','Not connected')]:old?['bad',t('Lama tidak berubah','No recent changes')]:['ok',t('Tersambung','Connected')];
  return '<a href="'+url+'">'+icon(d)+'<span><b>'+n+'</b><small>'+(h.synced?t('Sinkron ','Synced ')+clock(h.synced)+(note?' · '+note:''):t('Belum pernah sinkron','Never synced'))+'</small></span><em class="'+state[0]+'">'+state[1]+'</em></a>'
 };
 const many=id=>{const n=games.reduce((sum,g)=>sum+g.offers.filter(o=>o.id.startsWith(id)&&active(o)).length,0);return n?n+t(' promo',' offers'):''};
 // Only sources that the gathered data really uses are listed, so switching one on needs no app update.
 const sources=[
  [I.cloud,t('Server data Gratisin','Gratisin data server'),repo()+'/tree/data','Server',''],
  [I.game,'GamerPower','https://www.gamerpower.com/','GamerPower',many('gp-')],
  [I.tag,'Epic Games','https://store.epicgames.com/free-games','Epic',many('epic-')||(soon.length?soon.length+t(' segera hadir',' coming soon'):'')],
  [I.play,'AppSales','https://www.app-sales.net/nowfree/','AppSales',many('play-')],
  [I.phone,'CheapCharts','https://www.cheapcharts.com/us/itunes/apps/currently-free','CheapCharts',many('ios-')],
  [I.game,'LootScraper','https://github.com/eikowagenknecht/lootscraper','LootScraper',many('loot-')],
  [I.money,t('Kurs dolar','Dollar rate'),'https://www.exchangerate-api.com','ExchangeRate',fx.idr?rupiah(fx.idr):'']
 ].filter(x=>health[x[3]]||x[3]==='Server').map(x=>source(...x,7)).join('');
 return {
  look:()=>'<div>'+
 '<div class="row stack"><span>'+t('Tema','Theme')+'</span>'+seg('mode',mode,[['system',t('Sistem','System')],['light',t('Terang','Light')],['dim',t('Redup','Dim')],['oled','OLED']])+'</div>'+
 '<div class="row stack"><span>'+t('Warna aksen','Accent color')+'</span><div class="colors" data-key="accent">'+Object.keys(ACCENTS).map(k=>'<button data-value="'+k+'" aria-label="'+k+'" aria-pressed="'+(k===accent)+'" class="'+(k===accent?'active':'')+'" style="--c:'+ACCENTS[k][document.body.className==='light'?1:0]+'"></button>').join('')+'</div></div>'+
 '<div class="row stack"><span>'+t('Jenis huruf','Font')+'</span><div class="fonts" data-key="font">'+Object.keys(FONTS).map(k=>'<button data-value="'+k+'" aria-pressed="'+(k===font)+'" class="'+(k===font?'active':'')+'" style="font-family:'+FONTS[k][1]+'">'+FONTS[k][0]+'</button>').join('')+'</div></div>'+
 '<label class="row"><span>'+t('Bahasa','Language')+'</span><select data-key="lang"><option value="id">Indonesia</option><option value="en">English</option></select></label></div>',
  list:()=>'<div>'+
 '<div class="row"><span>'+t('Promo per halaman','Offers per page')+'</span>'+seg('size',size,SIZES.map(n=>[n,n]))+'</div>'+
 '<div class="row"><span>'+t('Urutan kategori','Category order')+'<small>'+t('Tahan lalu geser kategorinya di halaman Gratis','Hold and drag categories on the Free page')+'</small></span>'+(custom()?'<button class="link" data-go="reset">'+t('Kembalikan','Reset')+'</button>':'')+'</div></div>',
  notice:()=>'<div>'+
 '<label class="row"><span>'+t('Promo baru','New offers')+'<small id="noticeHelp"></small></span><input id="notify" type="checkbox" role="switch"></label>'+
 '<button class="row" data-go="test"><span>'+t('Coba notifikasi','Try a notification')+'<small id="testHelp">'+t('Pastikan notifikasinya muncul di ponselmu','Make sure notifications show up on your phone')+'</small></span>'+icon(I.next)+'</button>'+
 '<button class="row" data-go="battery"><span>'+t('Penghemat baterai','Battery optimization')+'<small id="batteryHelp"></small></span>'+icon(I.next)+'</button></div>',
  update:()=>'<div>'+
 '<label class="row"><span>'+t('Cek otomatis','Check automatically')+'<small>'+t('Kamu dikabari begitu ada versi baru','You are told when a new version is out')+'</small></span><input id="auto" type="checkbox" role="switch"'+(auto?' checked':'')+'></label>'+
 '<button class="row" data-go="update"><span><span id="updLabel"></span><small id="updHelp"></small></span>'+icon(I.next)+'</button>'+
 '<button class="row" data-go="apk"><span>'+t('Unduh APK dari GitHub','Download the APK from GitHub')+'<small>'+t('Dibuka di browser ponsel. Setelah selesai, buka berkasnya untuk memasang','Opens in your phone’s browser. When it is done, open the file to install')+'</small></span>'+icon(I.out)+'</button></div>',
  sources:()=>'<div class="sources">'+
 sources+
 '<button class="row" data-go="sync"><span>'+t('Cek semua sumber sekarang','Check all sources now')+'<small>'+t('Daftar promo ikut diperbarui','This also refreshes the offers')+'</small></span>'+icon(I.next)+'</button>'+
 '</div>',
  more:()=>'<div>'+
 go('report',t('Lapor masalah atau beri saran','Report a problem or suggestion'))+go('share',t('Bagikan Gratisin','Share Gratisin'))+go('news',t('Yang baru','What’s new'),app?t('Versi ','Version ')+esc(app.version()):'')+go('tour',t('Panduan singkat','Quick guide'))+go('privacy',t('Kebijakan privasi','Privacy policy'))+go('about',t('Tentang Gratisin','About Gratisin'))+'</div>'
 }[topic]()
}
$('sheet').onchange=e=>{
 const k=e.target.dataset.key;
 if(k==='lang'){lang=e.target.value;disk.set('lang',lang);apply()}
 if(e.target.id==='auto'){auto=e.target.checked;disk.set('auto',auto);if(app)app.autoUpdate(auto);showUpdate()}
 if(e.target.id==='notify'){if(app)app.toggle(e.target.checked);else syncNotice(true)}
};
$('sheet').onclick=e=>{
 if(e.target===$('sheet')||e.target.closest('#sheetClose')){closeSheet();return}
 const v=e.target.closest('[data-value]'),g=e.target.closest('[data-go]');
 if(v){
  const k=v.parentElement.dataset.key,value=v.dataset.value;
  if(k==='mode')disk.set('mode',mode=value);
  if(k==='accent')disk.set('accent',accent=value);
  if(k==='font')disk.set('font',font=value);
  if(k==='size'){disk.set('size',size=Number(value));current=0}
  apply()
 }
 if(!g)return;
 const id=g.dataset.go;
 if(id==='reset'){order=[];disk.set('order',order);apply()}
 else if(id==='test'){if(app)app.test()}
 else if(id==='battery'){if(app)app.battery()}
 else if(id==='share'){if(app)app.share(t('Gratisin mengumpulkan game dan aplikasi yang sedang gratis. Unduh di ','Gratisin collects games and apps that are free right now. Get it at ')+repo()+'/releases/latest')}
 else if(id==='update')goUpdate();
 else if(id==='apk'){if(app)app.download(update&&update.url&&update.from===app.version()?update.url:REPO+'/releases/latest')}
 else if(id==='sync')load();
 else if(id==='tour')startTour();
 else sub(id)
};
/* ---------- app updates ---------- */
let auto=disk.get('auto',true),update=disk.get('update',null),state='',percent=0,reason='';
const ready=()=>update&&update.newer&&update.from===(app?app.version():'')?update:null;
async function checkUpdate(){
 if(state==='check')return;
 state='check';showUpdate();
 try{
  const u=JSON.parse(await(await fetch('/update',{cache:'no-store'})).text());
  if(!u.version)throw Error();
  update={...u,from:app?app.version():'',at:Date.now()};disk.set('update',update);state=''
 }catch(e){state='offline'}
 showUpdate()
}
function showUpdate(){
 const u=ready(),working=['download','confirm'].includes(state);
 $('update').hidden=!u||working||!auto;
 if(u)$('update').textContent=t('Versi ','Version ')+u.version+t(' sudah tersedia. Ketuk untuk memperbarui.',' is available. Tap to update.');
 if(!$('updLabel'))return;
 $('updLabel').textContent=u?t('Pasang versi ','Install version ')+u.version:t('Cek pembaruan','Check for updates');
 const wait=!u&&update&&update.pending&&update.from===(app?app.version():'');
 $('updHelp').textContent=({
  check:t('Mengecek…','Checking…'),
  offline:t('Belum bisa mengecek. Coba lagi nanti','Could not check. Try again later'),
  allow:t('Izinkan Gratisin memasang aplikasi, lalu kembali ke sini. Pembaruannya lanjut sendiri','Allow Gratisin to install apps, then come back here. The update continues by itself'),
  download:t('Mengunduh ','Downloading ')+percent+'%',
  confirm:t('Selesai diunduh. Setujui pemasangannya','Downloaded. Confirm the installation'),
  canceled:t('Pemasangan dibatalkan','Installation canceled'),
  failed:({
   network:t('Unduhan terputus. Cek internetmu, lalu coba lagi','The download was interrupted. Check your connection and try again'),
   checksum:t('Berkas unduhan tidak cocok dengan rilisnya, jadi tidak dipasang. Coba lagi nanti','The download does not match the release, so it was not installed. Try again later'),
   storage:t('Penyimpanan ponsel penuh. Kosongkan sedikit, lalu coba lagi','Your phone is out of storage. Free some space and try again'),
   signature:t('Gratisin yang terpasang bukan dari halaman rilis GitHub. Copot dulu, lalu pasang APK dari GitHub','The installed Gratisin did not come from the GitHub releases. Uninstall it, then install the APK from GitHub'),
   blocked:t('Pemasangan diblokir ponsel. Unduh APK dari GitHub lewat tombol di bawah','Your phone blocked the installation. Download the APK from GitHub with the button below')
  })[reason]||t('Gagal memasang. Coba lagi, atau unduh APK dari GitHub lewat tombol di bawah','Could not install. Try again, or download the APK from GitHub with the button below')
 })[state]||(wait?t('Versi ','Version ')+update.version+t(' sedang disiapkan. Coba lagi beberapa menit lagi',' is being prepared. Try again in a few minutes'):u?t('Unduh dan pasang langsung dari sini','Download and install from here'):update&&update.at?t('Sudah versi terbaru · dicek ','Up to date · checked ')+clock(update.at):t('Belum pernah dicek','Not checked yet'))
}
function goUpdate(){
 const u=ready();
 if(['check','download'].includes(state)||!app&&u)return;
 if(!u){checkUpdate();return}
 if(app.install(u.url,u.digest)){state='download';percent=0;disk.set('allow',0)}else{state='allow';disk.set('allow',Date.now())}
 showUpdate()
}
/** Goes on after the person allowed installs. Android may restart the app when that permission changes. */
function afterAllow(){
 const asked=disk.get('allow',0);
 if(!asked||!app||!app.canInstall())return;
 disk.set('allow',0);
 if(Date.now()-asked<6e5&&ready()){topic='update';show('settings');goUpdate()}
}
/** Called by the built-in browser when a Gratisin APK on GitHub is tapped. */
async function fromGithub(url){
 topic='update';show('settings');
 if(!ready())await checkUpdate();
 const u=ready();
 if(u&&u.url===url)goUpdate();else app.download(url)
}
/** Called by Android while an update downloads and installs. */
function updateState(next,n,why){state=next;percent=n;reason=why||'';showUpdate()}
$('update').onclick=()=>{topic='update';show('settings');goUpdate()};
function autoCheck(){if(auto&&(!update||update.from!==(app?app.version():'')||Date.now()-update.at>(update.pending?6e5:108e5)))checkUpdate()}

function syncNotice(asked){
 if(!$('notify'))return;
 const on=!!app&&app.enabled();
 $('notify').checked=on;
 $('noticeHelp').textContent=asked&&!on?t('Izinkan dulu notifikasi Gratisin di pengaturan Android','Allow Gratisin notifications in Android settings first'):t('Dicek sekitar 6 jam sekali','Checked about every 6 hours');
 $('batteryHelp').textContent=app&&app.unrestricted()?t('Sudah dimatikan untuk Gratisin','Already off for Gratisin'):t('Matikan untuk Gratisin supaya notifikasi tidak telat','Turn it off for Gratisin so notifications arrive on time')
}
function testResult(ok){if($('testHelp'))$('testHelp').textContent=ok?t('Sudah dikirim. Coba lihat panel notifikasi','Sent. Check the notification panel'):t('Masih diblokir. Izinkan dulu di pengaturan Android','Still blocked. Allow it in Android settings first')}

function sub(id){
 from=page==='feed'?'feed':'settings';
 const link=(n,u,note)=>u[0]==='/'?'<button class="row" data-file="'+u+'"><span>'+n+'<small>'+esc(pick(note))+'</small></span>'+icon(I.next)+'</button><pre hidden></pre>':'<a class="row" href="'+u+'"><span>'+n+'<small>'+esc(pick(note))+'</small></span>'+icon(I.out)+'</a>';
 $('sub').innerHTML=({
  news:()=>top_(t('Yang baru','What’s new'))+RELEASES.map(([v,l])=>'<h3>'+t('Versi ','Version ')+v+'</h3><ul>'+l.map(x=>'<li>'+pick(x)+'</li>').join('')+'</ul>').join(''),
  privacy:()=>top_(t('Kebijakan privasi','Privacy policy'))+'<div class="small">'+t('Berlaku sejak 27 Desember 2026','Effective 27 December 2026')+'</div>'+PRIVACY.map(([h,p])=>'<h3>'+pick(h)+'</h3><p class="text">'+pick(p)+'</p>').join(''),
  about:()=>top_(t('Tentang Gratisin','About Gratisin'))+'<p>'+t('Gratisin mengumpulkan promo game dan aplikasi gratis untuk Android. Aplikasi ini dibuat oleh Enggar Hakim dan kodenya terbuka untuk siapa saja.','Gratisin collects free game and app offers for Android. It is open source and made by Enggar Hakim.')+'</p><h2>'+t('Proyek','Project')+'</h2><div class="group">'+link('GitHub',repo(),app?t('Versi ','Version ')+app.version():'enggarhakim/gratisin')+'</div>'+ABOUT.map(([h,l])=>'<h2>'+pick(h)+'</h2><div class="group">'+l.map(x=>link(...x)).join('')+'</div>').join(''),
  report:reportForm
 })[id]();
 show('sub')
}
$('sub').addEventListener('click',async e=>{
 const b=e.target.closest('[data-file]');if(!b)return;
 const el=b.nextElementSibling;el.hidden=!el.hidden;
 if(!el.textContent)el.textContent=await(await fetch(b.dataset.file)).text()
});

/* ---------- reports ---------- */
const MAIL='enggar.hakim@gmail.com';
const KINDS={bug:['Masalah','Problem'],idea:['Saran','Suggestion'],request:['Permintaan','Request']};
const blank=()=>({title:'',text:'',email:''});
let kind='bug',draft={...blank(),...disk.get('draft',{})};
const say=v=>{if($('sent'))$('sent').textContent=v};
function reportForm(){
 return top_(t('Lapor masalah atau beri saran','Report a problem or suggestion'))+seg('kind',kind,Object.keys(KINDS).map(k=>[k,pick(KINDS[k])]))+
 '<label class="field">'+t('Judul','Title')+'<input id="rTitle" maxlength="100" value="'+esc(draft.title)+'"></label>'+
 '<label class="field">'+t('Ceritakan detailnya','Tell us the details')+'<textarea id="rText" maxlength="4000">'+esc(draft.text)+'</textarea></label>'+
 '<label class="field">'+t('Email kamu (boleh dikosongkan)','Your email (optional)')+'<input id="rEmail" type="email" inputmode="email" autocomplete="email" maxlength="120" value="'+esc(draft.email)+'"></label>'+
 '<button class="main" id="send">'+t('Kirim','Send')+'</button><p id="sent" class="small" role="status">'+t('Laporan dikirim ke email pengembang bersama versi aplikasi dan model ponsel. Isi emailmu kalau ingin dibalas.','Reports go to the developer’s email with the app version and phone model. Add your email if you want a reply.')+'</p>'
}
$('sub').addEventListener('input',()=>{draft={title:$('rTitle').value,text:$('rText').value,email:$('rEmail').value};disk.set('draft',draft)});
$('sub').addEventListener('click',e=>{
 const k=e.target.closest('[data-key=kind] button');
 if(k){kind=k.dataset.value;for(const b of k.parentElement.children){b.classList.toggle('active',b===k);b.setAttribute('aria-pressed',b===k)}}
 if(e.target.closest('#send'))send()
});
async function send(){
 const title=draft.title.trim(),text=draft.text.trim(),email=draft.email.trim();
 if(title.length<5||text.length<10){say(t('Judulnya minimal 5 huruf dan detailnya minimal 10 huruf, ya.','The title needs at least 5 characters and the details at least 10.'));return}
 if(email&&!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)){say(t('Alamat emailnya sepertinya belum benar.','That email address does not look right.'));return}
 $('send').disabled=true;say(t('Mengirim…','Sending…'));
 const version=app?app.version():'',device=app?app.device():'';
 let ok=false;
 try{
  const res=await fetch('/report?q='+encodeURIComponent(JSON.stringify({type:kind,title,text,email,version,device})),{cache:'no-store'});
  ok=res.ok&&(await res.text()).trim()==='ok'
 }catch(e){}
 if(ok){
  draft=blank();disk.set('draft',draft);
  if($('rTitle'))$('rTitle').value=$('rText').value=$('rEmail').value='';
  say(t('Sudah terkirim. Terima kasih, ya!','Sent. Thank you!'))
 }else{
  say(t('Belum bisa terkirim otomatis. Lanjutkan lewat aplikasi email, isinya sudah disiapkan.','Could not send it automatically. Continue in your email app, the message is ready.'));
  if(app)app.mail(MAIL,'[Gratisin] '+pick(KINDS[kind])+': '+title,text.slice(0,3000)+'\n\n---\nGratisin '+version+' · '+device)
 }
 if($('send'))$('send').disabled=false
}
/** Called by Android when no email app is installed. */
function noMail(){say(t('Belum bisa terkirim. Cek internetmu, lalu coba lagi. Tulisanmu tetap tersimpan.','Could not send it. Check your connection and try again. Your text is saved.'))}

/* ---------- guide ---------- */
let step=0;
function startTour(){step=0;show('feed');scrollTo(0,0);$('tour').hidden=false;tourStep()}
function endTour(){$('tour').hidden=true;disk.set('toured',true)}
function tourStep(){
 const [target,title,text]=TOUR[step],el=target&&document.querySelector(target),r=el?el.getBoundingClientRect():{left:innerWidth/2,top:innerHeight*.4,width:0,height:0,bottom:innerHeight*.4};
 const pad=el?5:0;
 Object.assign($('hole').style,{left:r.left-pad+'px',top:r.top-pad+'px',width:r.width+pad*2+'px',height:r.height+pad*2+'px',outlineWidth:el?'2px':'0'});
 $('card').innerHTML='<b>'+pick(title)+'</b><p>'+pick(text)+'</p><div><button class="skip">'+(step+1<TOUR.length?t('Lewati','Skip'):'')+'</button><button class="next">'+(step+1<TOUR.length?t('Lanjut','Next'):t('Selesai','Done'))+'</button></div>';
 const below=r.bottom+$('card').offsetHeight+24<innerHeight;
 $('card').style.top=below?r.bottom+14+'px':r.top-$('card').offsetHeight-14+'px';
 $('card').querySelector('.next').focus({preventScroll:true})
}
$('card').onclick=e=>{
 if(e.target.closest('.skip'))endTour();
 else if(e.target.closest('.next')){if(++step<TOUR.length)tourStep();else endTour()}
};
addEventListener('resize',()=>{if(!$('tour').hidden)tourStep()});

/* ---------- start ---------- */
for(const id of ['topPager','bottomPager'])$(id).onclick=e=>{const b=e.target.closest('button');if(b&&!b.disabled){current+=Number(b.dataset.move);render();scrollTo(0,0)}};
$('list').onclick=e=>{const b=e.target.closest('button');if(b)detail(visible[+b.dataset.id])};
$('sort').onchange=e=>{sort=e.target.value;current=0;render()};
$('query').oninput=()=>{current=0;render()};
$('home').onclick=()=>{if(page==='feed')pos=0;show('feed')};
$('prefs').onclick=()=>{topic='';show('settings')};
$('refresh').onclick=load;
/** Called by Android each time the app comes back to the front. */
function resumed(){applyTheme();syncNotice(false);afterAllow();refreshOld();autoCheck()}
function refreshOld(){if(loadedAt&&Date.now()-loadedAt>6e5)load()}
// The list also stays current while the app is left open.
setInterval(()=>{if(!document.hidden)refreshOld()},6e4);
for(const k of ['groups21','fx21','times23','playCategories'])try{localStorage.removeItem(k)}catch(e){}
apply();show('feed');load();
if(app)app.autoUpdate(auto);
showUpdate();autoCheck();
const seen=disk.get('seen','');disk.set('seen',RELEASES[0][0]);
if(!disk.get('toured',false)){
 if(upgraded){disk.set('toured',true);sub('news')}else startTour()
}else if(seen!==RELEASES[0][0])sub('news');
else afterAllow();
