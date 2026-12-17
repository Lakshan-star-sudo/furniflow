export function matchesRecord(query,...fields){
 const terms=String(query??'').trim().toLowerCase().split(/\s+/).filter(Boolean);
 const text=fields.map(v=>String(v??'')).join(' ').toLowerCase();
 return terms.every(term=>text.includes(term));
}
export function newestFirst(rows,id){return [...rows].sort((a,b)=>Number(b[id])-Number(a[id]));}
export function pageSlice(rows,index,size=15){
 const total=rows.length;
 const pages=Math.max(1,Math.ceil(total/size));
 const current=Math.min(pages-1,Math.max(0,index));
 const start=current*size;
 return {items:rows.slice(start,start+size),index:current,pages,total,from:total?start+1:0,to:Math.min(start+size,total)};
}
