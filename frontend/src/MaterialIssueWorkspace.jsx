import React,{useEffect,useState} from 'react';
import {api} from './api';
import './bom-workspace.css';

const fmt = n => Number(n??0).toLocaleString('en-LK',{maximumFractionDigits:3});
export default function MaterialIssueWorkspace({auth,role}){
  const [workOrders,setWorkOrders]=useState([]),[workOrderId,setWorkOrderId]=useState('');
  const [preview,setPreview]=useState(null),[issued,setIssued]=useState(null);
  const [error,setError]=useState(''),[busy,setBusy]=useState(false);
  const canIssue=['ADMIN','PRODUCTION_MANAGER'].includes(role);
  useEffect(()=>{let mounted=true;api('/work-orders',auth).then(v=>{if(mounted)setWorkOrders(v)}).catch(e=>setError(e.message));return()=>{mounted=false}},[auth]);
  useEffect(()=>{setPreview(null);setIssued(null);setError('');if(!workOrderId)return;
    let mounted=true;setBusy(true);
    api(`/material-issues/work-orders/${workOrderId}/preview`,auth).then(v=>{if(mounted)setPreview(v)})
      .catch(e=>{if(mounted)setError(e.message)}).finally(()=>{if(mounted)setBusy(false)});
    return()=>{mounted=false};
  },[workOrderId,auth]);
  async function refresh(){if(!workOrderId)return;setError('');setBusy(true);try{setPreview(await api(`/material-issues/work-orders/${workOrderId}/preview`,auth))}catch(e){setError(e.message)}finally{setBusy(false)}}
  async function populateItems(){
    if(!workOrderId||busy||!canIssue)return;
    setBusy(true);setError('');
    try{
      const result=await api(`/work-orders/${workOrderId}/populate-items`,auth,{method:'POST'});
      setPreview(await api(`/material-issues/work-orders/${workOrderId}/preview`,auth));
      if(!result.added)setError('No unallocated manufactured items found in this sales order. Check its product lines.');
    }catch(e){setError(e.message)}finally{setBusy(false)}
  }
  async function issue(){if(!preview?.ready||busy||!canIssue)return;
    if(!window.confirm(`Issue all listed BOM materials for WO-${String(workOrderId).padStart(4,'0')}? This deducts real inventory and cannot be repeated.`))return;
    setBusy(true);setError('');try{let result=await api(`/material-issues/work-orders/${workOrderId}`,auth,{method:'POST'});setIssued(result);setPreview(await api(`/material-issues/work-orders/${workOrderId}/preview`,auth))}
    catch(e){setError(e.message);try{setPreview(await api(`/material-issues/work-orders/${workOrderId}/preview`,auth))}catch(_){}}
    finally{setBusy(false)}
  }
  const lines=preview?.materials||[];
  return <div className="bom-page">
    <section className="surface bom-panel">
      <div className="bom-heading"><div><h2>Work Order Material Issue</h2><p>Issue raw materials calculated from the BOM. Inventory and the raw-material ledger update together.</p></div></div>
      {error&&<div className="alert error">{error}</div>}
      {issued&&<div className="alert success">Issue #{issued.issueId} recorded. Raw materials were deducted once and ledger entries were created.</div>}
      <label className="bom-field">Manufacturing work order
        <select value={workOrderId} onChange={e=>setWorkOrderId(e.target.value)}><option value="">Select work order</option>{workOrders.map(w=><option key={w.workOrderId} value={w.workOrderId}>WO-{String(w.workOrderId).padStart(4,'0')} · SO-{String(w.orderId).padStart(4,'0')} · {w.status}</option>)}</select>
      </label>
      {workOrderId&&<div className="bom-actions"><button className="outline-btn" onClick={refresh} disabled={busy}>Refresh stock check</button></div>}
      {busy&&!preview&&<p className="bom-note">Loading work-order materials…</p>}
      {workOrderId&&error?.toLowerCase().includes('no manufacturing items')&&canIssue&&<div className="bom-actions"><p className="bom-note">This work order is empty. You can copy the remaining manufactured items from its linked sales order automatically.</p><button className="primary" disabled={busy} onClick={populateItems}>Populate missing items</button></div>}
      {preview&&<div className="bom-result">
        <strong className={preview.ready||preview.issued?'bom-ok':'bom-short'}>{preview.issued?`Already issued — issue #${preview.issueId}`:preview.ready?'Materials ready to issue':'Cannot issue materials yet'}</strong>
        <p className="bom-note">WO-{String(preview.workOrderId).padStart(4,'0')} · SO-{String(preview.orderId).padStart(4,'0')} · Work order status: {preview.workOrderStatus}</p>
        {preview.missingBomProductIds.length>0&&<p className="bom-short">Missing BOM for product ID(s): {preview.missingBomProductIds.join(', ')}. Complete these recipes before issuing.</p>}
        {!lines.length&&<p className="bom-short">No BOM material requirements found for this work order.</p>}
        {!!lines.length&&<div className="bom-scroll"><table className="bom-table"><thead><tr><th>Material</th><th>{preview.issued?'Issued':'Required'}</th><th>{preview.issued?'Stock now':'In stock'}</th><th>Shortage</th></tr></thead><tbody>{lines.map(m=><tr key={m.materialId}><td>{m.materialName}</td><td>{fmt(m.required)} {m.unit}</td><td>{fmt(m.available)} {m.unit}</td><td className={Number(m.shortage)>0?'bom-short':''}>{fmt(m.shortage)} {m.unit}</td></tr>)}</tbody></table></div>}
        {!preview.issued&&!preview.ready&&lines.some(m=>Number(m.shortage)>0)&&<p className="bom-short">Receive additional raw materials before issuing this work order.</p>}
        {preview.issued?<p className="bom-note">This work order has already consumed its BOM. Repeated issuing is blocked.</p>:<p className="bom-note">Issuing is a stock-changing action. The entire issue succeeds or fails as one transaction.</p>}
        {canIssue&&!preview.issued&&<div className="bom-actions"><button className="primary" disabled={!preview.ready||busy} onClick={issue}>{busy?'Issuing…':'Issue materials to production'}</button></div>}
      </div>}
    </section>
  </div>
}
