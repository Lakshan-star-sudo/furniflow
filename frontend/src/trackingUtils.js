export function fixState(row,now=Date.now()){
 if(!row||row.latitude==null||row.longitude==null||row.receivedMillis==null||row.observedMillis==null)return 'No position';
 if(!Number.isFinite(row.receivedMillis)||!Number.isFinite(row.observedMillis)||!Number.isFinite(row.latitude)||!Number.isFinite(row.longitude)||Math.abs(row.latitude)>90||Math.abs(row.longitude)>180)return 'No position';
 return now-Math.min(row.receivedMillis,row.observedMillis)>60000?'Last known · stale':'Recent position';
}
export function mapLinks(row){
 if(fixState(row)==='No position')return null;
 const lat=row.latitude,lon=row.longitude,delta=.012;
 const bbox=[Math.max(-180,lon-delta),Math.max(-85,Math.min(85,lat)-delta),Math.min(180,lon+delta),Math.min(85,Math.max(-85,lat)+delta)].join(',');
 return {embed:'https://www.openstreetmap.org/export/embed.html?'+new URLSearchParams({bbox,layer:'mapnik',marker:`${lat},${lon}`}),external:`https://www.openstreetmap.org/?mlat=${lat}&mlon=${lon}#map=15/${lat}/${lon}`};
}
