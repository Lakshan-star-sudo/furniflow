import React,{useEffect,useState} from 'react';
import {api} from './api';
import './bom-workspace.css';

const fmt = v => Number(v ?? 0).toLocaleString('en-LK',{maximumFractionDigits:3});
export default function BomWorkspace({auth,role}) {
  const [products,setProducts]=useState([]), [materials,setMaterials]=useState([]);
  const [productId,setProductId]=useState(''), [quantity,setQuantity]=useState(1);
  const [lines,setLines]=useState([]), [requirements,setRequirements]=useState(null);
  const [orderId,setOrderId]=useState(''),[orderRequirements,setOrderRequirements]=useState(null);
  const [error,setError]=useState(''),[success,setSuccess]=useState(''),[loading,setLoading]=useState(false);
  const canEdit=['ADMIN','PRODUCTION_MANAGER'].includes(role);
  useEffect(()=>{
    Promise.all([api('/products',auth),api('/materials',auth)]).then(([p,m])=>{
      setProducts(p.filter(x=>(x.productType||'MANUFACTURED')==='MANUFACTURED'));
      setMaterials(m);
    }).catch(e=>setError(e.message));
  },[auth]);
  useEffect(()=>{
    if(!productId){setLines([]);setRequirements(null);return;}
    setError('');setSuccess('');setRequirements(null);
    api(`/bom/products/${productId}`,auth).then(v=>setLines(v.map(l=>({materialId:String(l.materialId),quantityPerUnit:String(l.quantityPerUnit)})))).catch(e=>setError(e.message));
  },[productId,auth]);
  function update(i,k,v){setLines(a=>a.map((line,j)=>i===j?{...line,[k]:v}:line));}
  async function save(){
    setError('');setSuccess('');setLoading(true);
    try{
      const items=lines.map(l=>({materialId:Number(l.materialId),quantityPerUnit:Number(l.quantityPerUnit)}));
      await api(`/bom/products/${productId}`,auth,{method:'PUT',body:JSON.stringify(items)});
      setSuccess('Bill of Materials saved.');setRequirements(null);
    }catch(e){setError(e.message)}finally{setLoading(false)}
  }
  async function check(){
    setError('');setRequirements(null);setLoading(true);
    try{setRequirements(await api(`/bom/products/${productId}/requirements?quantity=${quantity}`,auth))}
    catch(e){setError(e.message)}finally{setLoading(false)}
  }
  async function checkOrder(e){e.preventDefault();setError('');setOrderRequirements(null);setLoading(true);
    try{setOrderRequirements(await api(`/bom/orders/${orderId}/requirements`,auth))}
    catch(e){setError(e.message)}finally{setLoading(false)}
  }
  const resultTable=r=><div className="bom-scroll"><table className="bom-table"><thead><tr><th>Material</th><th>Required</th><th>In stock</th><th>Shortage</th></tr></thead><tbody>{r.materials.map(m=><tr key={m.materialId}><td>{m.materialName}</td><td>{fmt(m.required)} {m.unit}</td><td>{fmt(m.available)} {m.unit}</td><td className={Number(m.shortage)>0?'bom-short':''}>{fmt(m.shortage)} {m.unit}</td></tr>)}</tbody></table></div>;
  return <div className="bom-page">
    <section className="surface bom-panel">
      <div className="bom-heading"><div><h2>Bill of Materials</h2><p>Define raw material quantities required to manufacture one unit of furniture.</p></div></div>
      {error&&<div className="alert error">{error}</div>}{success&&<div className="alert success">{success}</div>}
      <label className="bom-field">Manufactured product<select value={productId} onChange={e=>setProductId(e.target.value)}><option value="">Select product</option>{products.map(p=><option key={p.productId} value={p.productId}>{p.productName} · PRD-{String(p.productId).padStart(4,'0')}</option>)}</select></label>
      {productId&&<><div className="bom-heading"><h3>Materials per product</h3>{canEdit&&<button className="outline-btn" onClick={()=>setLines(a=>[...a,{materialId:'',quantityPerUnit:'1'}])}>+ Add material</button>}</div>
      <div className="bom-scroll"><table className="bom-table"><thead><tr><th>Raw material</th><th>Quantity per item</th>{canEdit&&<th/>}</tr></thead><tbody>{lines.map((l,i)=><tr key={i}><td><select disabled={!canEdit} value={l.materialId} onChange={e=>update(i,'materialId',e.target.value)}><option value="">Select material</option>{materials.map(m=><option key={m.materialId} value={m.materialId}>{m.materialName} ({m.unit})</option>)}</select></td><td><input disabled={!canEdit} type="number" min="0.001" step="0.001" value={l.quantityPerUnit} onChange={e=>update(i,'quantityPerUnit',e.target.value)}/></td>{canEdit&&<td><button type="button" className="outline-btn" onClick={()=>setLines(a=>a.filter((_,j)=>j!==i))}>Remove</button></td>}</tr>)}</tbody></table></div>
      {!lines.length&&<p className="bom-note">No recipe saved yet. Add the materials needed for one unit.</p>}
      {canEdit&&<div className="bom-actions"><button className="primary" disabled={loading||!lines.length} onClick={save}>Save BOM</button></div>}
      <div className="bom-check"><h3>Check material availability</h3><label className="bom-field">Units to manufacture<input type="number" value={quantity} min="1" step="1" onChange={e=>setQuantity(e.target.value)}/></label><button className="outline-btn" disabled={loading} onClick={check}>Calculate requirements</button></div>
      {requirements&&<div className="bom-result"><strong className={requirements.sufficient?'bom-ok':'bom-short'}>{!requirements.bomDefined?'BOM missing — define the materials first.':requirements.sufficient?'Sufficient raw materials':'Insufficient raw materials'}</strong>{resultTable(requirements)}</div>}</>}
    </section>
    <section className="surface bom-panel"><h2>Sales order material check</h2><p>Combine materials required across every manufactured item in a sales order. Resale products are excluded.</p>
      <form className="bom-order" onSubmit={checkOrder}><label className="bom-field">Sales order ID<input type="number" min="1" step="1" required value={orderId} onChange={e=>setOrderId(e.target.value)} placeholder="e.g. 7"/></label><button className="primary" disabled={loading}>Check order requirements</button></form>
      {orderRequirements&&<div className="bom-result"><strong className={orderRequirements.sufficient?'bom-ok':'bom-short'}>{orderRequirements.sufficient?'All listed materials available':'Order is not ready for material issue'}</strong>
       {!!orderRequirements.missingBomProductIds.length&&<p className="bom-short">Missing BOM: {orderRequirements.missingBomProductIds.map(id=>products.find(p=>String(p.productId)===String(id))?.productName||`Product #${id}`).join(', ')}</p>}{resultTable(orderRequirements)}
       <p className="bom-note">Planning only: this check does not reserve or deduct raw materials.</p></div>}
    </section>
  </div>
}
