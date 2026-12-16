import React,{useEffect,useState} from 'react';
import {api} from './api';
import {matchRows,reportCsv,reportPath} from './reportUtils';
import './workflow-v5.css';
import './business-reports.css';
const tabs=[['sales','Sales'],['finance','Finance'],['inventory','Inventory'],['production','Production & QA'],['purchasing','Purchasing'],['delivery','Deliveries']];
const number=new Intl.NumberFormat('en-LK',{maximumFractionDigits:3});
const money=new Intl.NumberFormat('en-LK',{minimumFractionDigits:2,maximumFractionDigits:2});
const show=(value,col)=>typeof value==='number'?(col.includes('(LKR)')?money.format(value):number.format(value)):String(value??'—');
export default function BusinessReports({auth,role}){
 const [type,setType]=useState('sales'),[from,setFrom]=useState(''),[to,setTo]=useState(''),[applied,setApplied]=useState({from:'',to:''}),[refresh,setRefresh]=useState(0),[search,setSearch]=useState(''),[result,setResult]=useState(null),[error,setError]=useState('');
 const path=reportPath(type,applied.from,applied.to),key=path+'#'+refresh;
 const data=result?.key===key?result.data:null;
 useEffect(()=>{let alive=true;setError('');setResult(null);api(path,auth).then(d=>{if(alive)setResult({key,data:d})}).catch(e=>{if(alive)setError(e.message)});return()=>{alive=false}},[auth,key,path]);
 function apply(e){e.preventDefault();if(from&&to&&from>to)return;setApplied({from,to});setRefresh(x=>x+1)}
 function reset(){setFrom('');setTo('');setApplied({from:'',to:''});setRefresh(x=>x+1)}
 function select(t){setType(t);setSearch('');setError('')}
 function download(table,rows,index){const blob=new Blob(['\uFEFF',reportCsv(table.columns,rows)],{type:'text/csv;charset=utf-8'});const url=URL.createObjectURL(blob);const a=document.createElement('a');a.href=url;a.download=`furniflow-${type}-${index+1}-${type==='inventory'?'current':(applied.from||'all')+'-to-'+(applied.to||'all')}.csv`;document.body.appendChild(a);a.click();a.remove();setTimeout(()=>URL.revokeObjectURL(url),1000)}
 const bad=!!(from&&to&&from>to);const period=type==='inventory'?'Current inventory snapshot':`${applied.from||'All earlier dates'} to ${applied.to||'All later dates'}`;
 const groups=Object.entries(data?.breakdown||{}),max=Math.max(1,...groups.map(([,v])=>v));
 return <div className="v5-space br-root">
  <div className="v5-hero br-screen-only"><div><small>MANAGEMENT · DATABASE REPORTS</small><h2>Business performance</h2><p>Select a report to review and export records.</p></div><button className="v5-outline" onClick={()=>setRefresh(x=>x+1)}>Refresh report</button></div>
  <section className="v5-card br-screen-only"><div className="br-tabs" role="group" aria-label="Report type">{tabs.filter(([k])=>role==='ADMIN'||['sales','delivery'].includes(k)).map(([k,label])=><button key={k} type="button" aria-pressed={type===k} onClick={()=>select(k)}>{label}</button>)}</div>
   <form className="br-filters" onSubmit={apply}>{type==='inventory'?<p>Inventory is a current snapshot. Date filters are not applied.</p>:<><label>From date<input type="date" value={from} onChange={e=>setFrom(e.target.value)}/></label><label>To date<input type="date" value={to} onChange={e=>setTo(e.target.value)}/></label><button className="v5-primary" disabled={bad}>Apply dates</button><button type="button" className="v5-outline" onClick={reset}>All time</button></>}
    <label className="br-search">Search detail rows<input type="search" value={search} onChange={e=>setSearch(e.target.value)} placeholder="Order, product, status…"/></label>
   </form>{bad&&type!=='inventory'&&<p className="br-validation" role="alert">From date must not be after To date.</p>}
  </section>
  {error&&<div role="alert" className="v5-error">{error}</div>}{!data&&!error&&<div className="v5-card v5-pad" role="status">Loading database records…</div>}
  {data&&<section className="v5-card br-paper"><div className="br-title"><div><small>FURNIFLOW / BUSINESS REPORTS</small><h2>{data.title}</h2><p>{period} · Generated {String(data.generatedAt).replace('T',' ').slice(0,19)}</p></div><button className="v5-outline br-screen-only" onClick={()=>window.print()}>Print / save PDF</button></div>
   <p className="br-basis">{data.basis}</p>
   <div className="br-kpis">{data.metrics.map(m=><div key={m.label}><span>{m.label}</span><strong>{m.unit==='LKR'?'LKR '+money.format(m.value):number.format(m.value)}</strong></div>)}</div>
   <div className="br-breakdown"><h3>{data.breakdownLabel}</h3>{groups.length?groups.map(([label,value])=><div key={label} className="br-bar-row"><span>{label.replaceAll('_',' ')}</span><div className="br-track"><div style={{width:`${100*value/max}%`}}/></div><strong>{number.format(value)}</strong></div>):<p>No records for this breakdown.</p>}</div>
   {search.trim()&&<p className="br-basis">Detail rows filtered by “{search}”. Summary metrics and status chart still reflect the full selected period.</p>}
   {data.tables.map((table,i)=>{const rows=matchRows(table.rows,search);return <section className="br-table-section" key={table.title}><div className="br-table-head"><div><h3>{table.title}</h3><p>{rows.length} of {table.rows.length} records</p></div><button className="v5-outline br-screen-only" disabled={!rows.length} onClick={()=>download(table,rows,i)}>Export CSV</button></div><div className="v5-scroll"><table className="v5-table br-table"><thead><tr>{table.columns.map(c=><th key={c} scope="col">{c}</th>)}</tr></thead><tbody>{rows.map((row,j)=><tr key={j}>{row.map((cell,k)=><td key={k} className={typeof cell==='number'?'br-num':''}>{show(cell,table.columns[k])}</td>)}</tr>)}</tbody></table></div>{!rows.length&&<p className="br-empty">No matching records.</p>}</section>})}
  </section>}
 </div>
}
