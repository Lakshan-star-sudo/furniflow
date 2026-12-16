// Display-only helpers. The server remains authoritative for all stock mutations.
export function requiredByProduct(lines){
 const out=new Map();for(const l of lines){const id=String(l.product?.productId??l.productId??'');const qty=Number(l.quantity);if(!id||!Number.isSafeInteger(qty)||qty<=0)return null;out.set(id,(out.get(id)||0)+qty)}return out;
}
export function fullyReserved(order,lines,snapshot){
 if(!snapshot||!order?.showroom?.showroomId||!lines.length)return false;
 const required=requiredByProduct(lines);if(!required)return false;
 const location='SHOWROOM:'+order.showroom.showroomId;
 return [...required].every(([id,qty])=>snapshot.reservations.filter(r=>String(r.orderId)===String(order.orderId)&&String(r.productId)===id&&r.locationKey===location&&r.status==='ACTIVE').reduce((sum,r)=>sum+Number(r.quantity),0)===qty);
}
export function resaleAvailability(form,products,snapshot){
 if(!snapshot||!form.showroomId)return [];
 const rows=form.items.filter(l=>l.productId&&products.find(p=>String(p.productId)===String(l.productId))?.productType==='RESALE');
 const required=requiredByProduct(rows);if(!required)return [];
 return [...required].map(([id,needed])=>({id,needed,available:snapshot.balances.find(b=>String(b.productId)===id&&b.locationKey==='SHOWROOM:'+form.showroomId)?.available??0,alternatives:snapshot.balances.filter(b=>String(b.productId)===id&&b.locationKey.startsWith('SHOWROOM:')&&b.locationKey!=='SHOWROOM:'+form.showroomId&&b.available>=needed).map(b=>snapshot.locations.find(l=>l.key===b.locationKey)?.label||b.locationKey)}));
}
