const $=id=>document.getElementById(id);
const esc=v=>String(v??'').replace(/[&<>"']/g,c=>'&#'+c.charCodeAt(0)+';');
const app=window.Android;
const disk={
 get(k,v){try{return JSON.parse(localStorage.getItem('g3.'+k))??v}catch(e){return v}},
 // A full or blocked storage must not break the app.
 set(k,v){try{localStorage.setItem('g3.'+k,JSON.stringify(v))}catch(e){}}
};
const REPO='https://github.com/enggarhakim/freegames';
const NAMES={Steam:'Steam','Epic Games Store':'Epic Games',GOG:'GOG','Itch.io':'itch.io',Giveaway:'Giveaway',Android:'Android',iOS:'iOS',Xbox:'Xbox',PlayStation:'PlayStation',Nintendo:'Nintendo','DRM-Free':'DRM-Free'};
const CATEGORIES=Object.keys(NAMES);
// name: [on dark, on light]
const ACCENTS={mint:['#91d8b6','#116b4e'],lime:['#b9dd62','#4c6600'],cyan:['#68d0e2','#006475'],blue:['#93bdfc','#1d58ad'],violet:['#c4acfb','#6440b0'],pink:['#f29ac3','#a3306a'],orange:['#fbab74','#944400'],amber:['#efc452','#735400']};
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
let games=disk.get('games',[]),fx=disk.get('fx',{}),stamps=disk.get('times',{});
let page='feed',from='feed',store='',sort='',current=0,pos=0,busy=false,failed=[],visible=[],loadedAt=0,shown=null;
const t=(id,en)=>lang==='id'?id:en;
const pick=v=>Array.isArray(v)?v[lang==='id'?0:1]:v;
const locale=()=>lang==='id'?'id-ID':'en-GB';
const icon=(d,box=24)=>'<svg viewBox="0 0 '+box+' '+box+'" aria-hidden="true"><path d="'+d+'"/></svg>';
const I={back:'M15 5l-7 7 7 7',next:'M9 5l7 7-7 7',out:'M8 16 17 7M9 7h8v8',game:'M7 8h10a4 4 0 0 1 4 4l.5 4a2.4 2.4 0 0 1-4.5 1l-1-2H8l-1 2a2.4 2.4 0 0 1-4.5-1L3 12a4 4 0 0 1 4-4zM8 10.5v3M6.5 12h3M16 12h.01',phone:'M7 3h10v18H7zM11 18h2',play:'M6 4l13 8-13 8z',tag:'M4 4h8l8 8-8 8-8-8zM8 8h.01',money:'M3 7h18v11H3zM12 10v5M7 12.5h.01M17 12.5h.01'};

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
 $('sort').innerHTML=[['',custom()?t('Sesuai urutan kategori','By category order'):t('Campuran','Mixed')],['value',t('Harga tertinggi','Highest price')],['end',t('Segera berakhir','Ending soon')],['az','A–Z'],['za','Z–A']].map(([v,n])=>'<option value="'+v+'">'+n+'</option>').join('');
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
 const d=new Date(),today=d.getFullYear()+'-'+String(d.getMonth()+1).padStart(2,'0')+'-'+String(d.getDate()).padStart(2,'0');
 return !ends(g)||ends(g)>=today
}
function dollars(g){const m=String(g.worth||'').trim().match(/^\$([0-9]+(?:\.[0-9]+)?)$/);return m?Number(m[1]):0}
function price(g){const normal=dollars(g)*fx.idr;return (normal>0?'<s>≈'+rupiah(normal)+'</s>':'')+'<b>Rp0</b>'}
const site=g=>{try{return new URL(g.link).hostname.replace(/^www\./,'')}catch(e){return ''}};
function place(g){
 if(mobile(g))return g.platforms;
 if(g.store)return NAMES[g.store];
 return site(g)||t('situs giveaway','giveaway site')
}
/** What the claim link opens, in words. */
function route(g){
 if(mobile(g)||g.store)return t('Langsung ke ','Opens ')+place(g);
 const key=g.platforms.split(',').map(p=>p.trim()).find(p=>/^(steam|epic games store|gog|itch\.?io)$/i.test(p));
 return (key?t('Untuk ','For ')+key.replace(' Store','')+' · ':'')+t('lewat ','via ')+place(g)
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
  '<button data-store="'+c+'" class="'+(c===store?'active':k?'':'empty')+'" aria-pressed="'+(c===store)+'">'+n+' <i>('+k+')</i></button>').join('')
}
function render(){
 const q=$('query').value.trim().toLowerCase(),groups=live(),items=[];
 if(!drag)chips(groups);
 for(const offers of groups){
  const hit=offers.filter(o=>!store||(o.tags||[]).includes(store));
  if(!hit.length||!offers.some(o=>o.title.toLowerCase().includes(q)))continue;
  items.push({...hit[0],offers:[hit[0],...offers.filter(o=>o!==hit[0])]})
 }
 const rank=sequence(),first=g=>Math.min(99,...(g.tags||[]).map(c=>rank.indexOf(c)));
 if(!sort&&!store&&custom())items.sort((a,b)=>first(a)-first(b));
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
 $('list').innerHTML=visible.map((g,i)=>'<button class="item" data-id="'+i+'">'+art(g)+'<div class="info"><h3>'+esc(name(g))+'</h3><div class="where">'+esc((['DLC','Early Access'].includes(g.type)?g.type+' · ':'')+route(g))+'</div><div class="price">'+price(g)+(ends(g)?'<span>'+t('s.d. ','until ')+day(ends(g)+'T12:00',{day:'numeric',month:'short'})+'</span>':'')+'</div></div></button>').join('')
}
async function load(){
 if(busy)return;
 busy=true;render();
 try{
  const res=await fetch('/feed',{cache:'no-store'});
  const data=JSON.parse(await res.text());
  if(!Array.isArray(data.items))throw Error();
  games=data.items;failed=data.failed||[];stamps=data.times||stamps;if(data.fx&&data.fx.idr)fx=data.fx;
  loadedAt=Date.now();
  disk.set('games',games);disk.set('times',stamps);disk.set('fx',fx)
 }catch(e){failed=['GamerPower','Google Play','App Store']}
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
  ghost.className='ghost';ghost.textContent=b.textContent;document.body.append(ghost);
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
 for(const s of ['feed','details','settings','sub'])$(s).hidden=s!==page;
 const inSettings=page==='settings'||page==='sub';
 $('home').className=inSettings?'':'active';$('prefs').className=inSettings?'active':'';
 if(page==='feed')render();if(page==='settings')settings();
 scrollTo(0,page==='feed'?pos:0)
}
function goBack(){
 if(!$('tour').hidden){endTour();return true}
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
  '<a class="main" href="'+esc(o.link||o.open_giveaway_url)+'">'+(mobile(o)||o.store?t('Buka di ','Open in ')+esc(place(o)):t('Buka laman giveaway','Open giveaway page'))+icon(I.out)+'</a>'+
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
function settings(){
 const source=(d,n,url,note)=>'<a href="'+url+'">'+icon(d)+'<span><b>'+n+'</b><small>'+note+'</small></span></a>';
 const at=k=>stamps[k]?clock(stamps[k]):t('Belum dimuat','Not loaded');
 $('settings').innerHTML='<h1>'+t('Pengaturan','Settings')+'</h1>'+
 '<h2>'+t('Tampilan','Appearance')+'</h2><div class="group">'+
 '<div class="row stack"><span>'+t('Mode','Mode')+'</span>'+seg('mode',mode,[['system','System'],['light','Light'],['dim','Dim'],['oled','OLED']])+'</div>'+
 '<div class="row stack"><span>'+t('Aksen','Accent')+'</span><div class="colors" data-key="accent">'+Object.keys(ACCENTS).map(k=>'<button data-value="'+k+'" aria-label="'+k+'" aria-pressed="'+(k===accent)+'" class="'+(k===accent?'active':'')+'" style="--c:'+ACCENTS[k][document.body.className==='light'?1:0]+'"></button>').join('')+'</div></div>'+
 '<label class="row"><span>Font<small>'+t('Inter mirip San Francisco, Cousine mirip Courier New','Inter resembles San Francisco, Cousine resembles Courier New')+'</small></span><select data-key="font"><option value="inter">Inter</option><option value="ubuntu">Ubuntu</option><option value="cousine">Cousine</option></select></label>'+
 '<label class="row"><span>'+t('Bahasa','Language')+'</span><select data-key="lang"><option value="id">Indonesia</option><option value="en">English</option></select></label></div>'+
 '<h2>'+t('Daftar promo','Offer list')+'</h2><div class="group">'+
 '<div class="row"><span>'+t('Promo per halaman','Offers per page')+'</span>'+seg('size',size,SIZES.map(n=>[n,n]))+'</div>'+
 '<div class="row"><span>'+t('Urutan kategori','Category order')+'<small>'+t('Tahan lalu geser kategori di tab Gratis','Hold and drag categories in the Free tab')+'</small></span>'+(custom()?'<button class="link" data-go="reset">'+t('Atur ulang','Reset')+'</button>':'')+'</div></div>'+
 '<h2>'+t('Notifikasi','Notifications')+'</h2><div class="group">'+
 '<label class="row"><span>'+t('Promo baru','New offers')+'<small id="noticeHelp"></small></span><input id="notify" type="checkbox" role="switch"></label>'+
 '<button class="row" data-go="test"><span>'+t('Kirim notifikasi tes','Send a test notification')+'<small id="testHelp">'+t('Untuk memastikan notifikasi muncul','To check that notifications appear')+'</small></span>'+icon(I.next)+'</button>'+
 '<button class="row" data-go="battery"><span>'+t('Penghemat baterai','Battery optimization')+'<small id="batteryHelp"></small></span>'+icon(I.next)+'</button></div>'+
 '<h2>'+t('Sumber data','Data sources')+'</h2><div class="sources">'+
 source(I.game,'GamerPower','https://www.gamerpower.com/',at('GamerPower'))+
 source(I.play,'AppSales','https://www.app-sales.net/nowfree/',at('Google Play'))+
 source(I.phone,'CheapCharts','https://www.cheapcharts.com/us/itunes/apps/currently-free',at('App Store'))+
 source(I.tag,'Apple Lookup','https://itunes.apple.com/',at('App Store'))+
 source(I.money,t('Kurs dolar','Dollar rate'),'https://www.exchangerate-api.com',fx.idr?rupiah(fx.idr):t('Belum dimuat','Not loaded'))+
 '</div>'+
 '<h2>'+t('Lainnya','More')+'</h2><div class="group">'+
 go('report',t('Lapor masalah atau saran','Report a problem or suggestion'))+go('share',t('Bagikan Gratisin','Share Gratisin'))+go('news',t('Yang baru','What’s new'),app?t('Versi ','Version ')+esc(app.version()):'')+go('tour',t('Petunjuk','Guide'))+go('privacy',t('Kebijakan privasi','Privacy policy'))+go('about',t('Tentang','About'))+'</div>';
 for(const el of $('settings').querySelectorAll('select'))el.value=({font,lang})[el.dataset.key];
 syncNotice(false)
}
$('settings').onchange=e=>{
 const k=e.target.dataset.key;
 if(k==='font'){font=e.target.value;disk.set('font',font);apply()}
 if(k==='lang'){lang=e.target.value;disk.set('lang',lang);apply()}
 if(e.target.id==='notify'){if(app)app.toggle(e.target.checked);else syncNotice(true)}
};
$('settings').onclick=e=>{
 const v=e.target.closest('[data-value]'),g=e.target.closest('[data-go]');
 if(v){
  const k=v.parentElement.dataset.key,value=v.dataset.value;
  if(k==='mode')disk.set('mode',mode=value);
  if(k==='accent')disk.set('accent',accent=value);
  if(k==='size'){disk.set('size',size=Number(value));current=0}
  apply()
 }
 if(!g)return;
 const id=g.dataset.go;
 if(id==='reset'){order=[];disk.set('order',order);apply()}
 else if(id==='test'){if(app)app.test()}
 else if(id==='battery'){if(app)app.battery()}
 else if(id==='share'){if(app)app.share(t('Gratisin mengumpulkan game dan aplikasi yang sedang gratis. Unduh di ','Gratisin collects games and apps that are free right now. Get it at ')+REPO+'/releases/latest')}
 else if(id==='tour')startTour();
 else sub(id)
};
function syncNotice(asked){
 if(!$('notify'))return;
 const on=!!app&&app.enabled();
 $('notify').checked=on;
 $('noticeHelp').textContent=asked&&!on?t('Izinkan notifikasi Gratisin di pengaturan Android','Allow Gratisin notifications in Android settings'):t('Diperiksa sekitar 6 jam sekali','Checked about every 6 hours');
 $('batteryHelp').textContent=app&&app.unrestricted()?t('Sudah dikecualikan','Already exempt'):t('Kecualikan supaya notifikasi tidak tertahan','Exempt the app so notifications are not held back')
}
function testResult(ok){if($('testHelp'))$('testHelp').textContent=ok?t('Terkirim. Lihat panel notifikasi','Sent. Check the notification panel'):t('Diblokir. Izinkan notifikasi Gratisin di pengaturan Android','Blocked. Allow Gratisin notifications in Android settings')}

function sub(id){
 from=page==='feed'?'feed':'settings';
 const link=(n,u,note)=>u[0]==='/'?'<button class="row" data-file="'+u+'"><span>'+n+'<small>'+esc(pick(note))+'</small></span>'+icon(I.next)+'</button><pre hidden></pre>':'<a class="row" href="'+u+'"><span>'+n+'<small>'+esc(pick(note))+'</small></span>'+icon(I.out)+'</a>';
 $('sub').innerHTML=({
  news:()=>top_(t('Yang baru','What’s new'))+RELEASES.map(([v,l])=>'<h3>'+t('Versi ','Version ')+v+'</h3><ul>'+l.map(x=>'<li>'+pick(x)+'</li>').join('')+'</ul>').join(''),
  privacy:()=>top_(t('Kebijakan privasi','Privacy policy'))+'<div class="small">'+t('Berlaku sejak 27 Desember 2026','Effective 27 December 2026')+'</div>'+PRIVACY.map(([h,p])=>'<h3>'+pick(h)+'</h3><p class="text">'+pick(p)+'</p>').join(''),
  about:()=>top_(t('Tentang','About'))+'<p>'+t('Gratisin mengumpulkan promo game dan aplikasi gratis untuk Android. Kodenya terbuka dan dibuat oleh Enggar Hakim.','Gratisin collects free game and app offers for Android. It is open source and made by Enggar Hakim.')+'</p><h2>'+t('Proyek','Project')+'</h2><div class="group">'+link('GitHub',REPO,app?t('Versi ','Version ')+app.version():'enggarhakim/freegames')+'</div>'+ABOUT.map(([h,l])=>'<h2>'+pick(h)+'</h2><div class="group">'+l.map(x=>link(...x)).join('')+'</div>').join(''),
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
let kind='bug',draft=disk.get('draft',{title:'',text:''});
function reportForm(){
 return top_(t('Lapor masalah atau saran','Report a problem or suggestion'))+seg('kind',kind,[['bug',t('Masalah','Problem')],['idea',t('Saran','Feedback')],['request',t('Permintaan','Request')]])+
 '<label class="field">'+t('Judul','Title')+'<input id="rTitle" maxlength="100" value="'+esc(draft.title)+'"></label>'+
 '<label class="field">'+t('Ceritakan detailnya','Tell us the details')+'<textarea id="rText" maxlength="4000">'+esc(draft.text)+'</textarea></label>'+
 '<button class="main" id="send">'+t('Kirim','Send')+'</button><p id="sent" class="small" role="status">'+t('Laporan tampil untuk umum di GitHub, bersama versi aplikasi dan model ponsel. Jangan tulis data pribadi.','Reports are public on GitHub, along with the app version and phone model. Leave out personal data.')+'</p>'
}
$('sub').addEventListener('input',()=>{draft={title:$('rTitle').value,text:$('rText').value};disk.set('draft',draft)});
$('sub').addEventListener('click',e=>{
 const k=e.target.closest('[data-key=kind] button');
 if(k){kind=k.dataset.value;for(const b of k.parentElement.children){b.classList.toggle('active',b===k);b.setAttribute('aria-pressed',b===k)}}
 if(e.target.closest('#send'))send()
});
async function send(){
 const title=draft.title.trim(),text=draft.text.trim(),say=v=>{if($('sent'))$('sent').textContent=v};
 if(title.length<5||text.length<10){say(t('Judul minimal 5 huruf dan detail minimal 10 huruf.','The title needs at least 5 characters and the details at least 10.'));return}
 $('send').disabled=true;say(t('Mengirim…','Sending…'));
 const version=app?app.version():'',device=app?app.device():'';
 let url='';
 try{
  const res=await fetch('/report?q='+encodeURIComponent(JSON.stringify({type:kind,title,text,version,device})),{cache:'no-store'});
  if(res.ok)url=(await res.text()).trim()
 }catch(e){}
 if(url.startsWith(REPO+'/issues/')){
  draft={title:'',text:''};disk.set('draft',draft);
  if($('rTitle')){$('rTitle').value=$('rText').value='';$('sent').innerHTML=t('Terkirim. Terima kasih. ','Sent. Thank you. ')+'<a class="link" href="'+esc(url)+'">'+t('Lihat laporan','See the report')+'</a>'}
 }else{
  say(t('Belum bisa dikirim otomatis. Lanjutkan di formulir GitHub yang sudah terisi.','Could not send it automatically. Continue in the filled-in GitHub form.'));
  const label={bug:['Masalah','Problem'],idea:['Saran','Feedback'],request:['Permintaan','Request']}[kind];
  if(app)app.open(REPO+'/issues/new?title='+encodeURIComponent('['+pick(label)+'] '+title)+'&body='+encodeURIComponent(text.slice(0,3000)+'\n\n---\nGratisin '+version+' · '+device))
 }
 if($('send'))$('send').disabled=false
}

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
$('prefs').onclick=()=>show('settings');
$('refresh').onclick=load;
/** Called by Android each time the app comes back to the front. */
function resumed(){applyTheme();syncNotice(false);if(loadedAt&&Date.now()-loadedAt>1800000)load()}
for(const k of ['groups21','fx21','times23','playCategories'])try{localStorage.removeItem(k)}catch(e){}
apply();show('feed');load();
const seen=disk.get('seen','');disk.set('seen',RELEASES[0][0]);
if(!disk.get('toured',false)){
 if(upgraded){disk.set('toured',true);sub('news')}else startTour()
}else if(seen!==RELEASES[0][0])sub('news');
