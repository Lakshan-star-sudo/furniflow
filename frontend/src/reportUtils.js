// CSV spreadsheet formula injection defense for text cells; numeric values remain numeric.
export function csvCell(value){
 let text=String(value??'');
 if(typeof value==='string'&&/^[\s\uFEFF]*[=+\-@\t\r\n]/u.test(text))text="'"+text;
 return '"'+text.replaceAll('"','""')+'"';
}
export const reportCsv=(columns,rows)=>[columns,...rows].map(row=>row.map(csvCell).join(',')).join('\r\n');
export function matchRows(rows,search){const term=search.trim().toLowerCase();return term?rows.filter(row=>row.some(cell=>String(cell??'').toLowerCase().includes(term))):rows;}
export function reportPath(type,from,to){const params=new URLSearchParams();if(type!=='inventory'){if(from)params.set('from',from);if(to)params.set('to',to);}const query=params.toString();return '/reports/'+type+(query?'?'+query:'');}
