import React,{useEffect,useState} from 'react';
import {api} from './api';
import {fixState,mapLinks} from './trackingUtils';
import './workflow-v5.css';
import './delivery-tracking.css';
const ref=(p,id)=>`${p}-${String(id).padStart(4,'0')}`;
export default function DeliveryTracking({auth}){
 const [rows,setRows]=useState([]),[selected,setSelected]=useState(null),[error,setError]=useState(''),[loaded,setLoaded]=useState(false),[last,setLast]=useState(null),[refresh,setRefresh]=useState(0),[mapId,setMapId]=useState(null),[now,setNow]=useState(Date.now());
 useEffect(()=>{let alive=true,timer;async function load(){try{const data=await api('/tracking/active',auth,{cache:'no-store'});if(alive){setRows(data);setLast(Date.now());setError('');setLoaded(true)}}catch(e){if(alive){setError(e.message);setRows([]);setMapId(null);setLoaded(true)}}finally{if(alive)timer=setTimeout(load,5000)}}load();return()=>{alive=false;clearTimeout(timer)}},[auth,refresh]);
 useEffect(()=>{const t=setInterval(()=>setNow(Date.now()),1000);return()=>clearInterval(t)},[]);
 const current=rows.find(r=>r.deliveryId===selected)||rows[0];
 const map=!!current&&mapId===current.deliveryId;
 const links=mapLinks(current),state=fixState(current,now),recent=rows.filter(r=>fixState(r,now)==='Recent position').length;
 return <div className="v5-space dt-root">
  <div className="v5-hero"><div><small>LOGISTICS</small><h2>Delivery tracking</h2><p>Driver device locations during active deliveries.</p></div><button className="v5-outline" onClick={()=>setRefresh(x=>x+1)}>Refresh</button></div>
  {error&&<div role="alert" className="v5-error">Tracking unavailable: {error}</div>}
  <div className="dt-summary"><div><span>In transit</span><strong>{loaded&&!error?rows.length:'—'}</strong></div><div><span>Recent positions</span><strong>{loaded&&!error?recent:'—'}</strong></div><div><span>Waiting / stale</span><strong>{loaded&&!error?rows.length-recent:'—'}</strong></div></div>
  <div className="dt-grid"><section className="v5-card dt-panel"><h3>Active deliveries</h3>{!loaded&&<p>Loading…</p>}{loaded&&!error&&!rows.length&&<p>No deliveries in transit.</p>}{rows.map(r=><button className={'dt-delivery '+(current?.deliveryId===r.deliveryId?'dt-selected':'')} key={r.deliveryId} onClick={()=>{setSelected(r.deliveryId);setMapId(null)}}><strong>{ref('DLV',r.deliveryId)} · {r.driverName||'Unassigned'}</strong><span>{ref('SO',r.orderId)} · {r.destination}</span><small>{fixState(r,now)}</small></button>)}</section>
  <section className="v5-card dt-panel"><h3>{current?ref('DLV',current.deliveryId):'Location'}</h3>{current?<><p className="dt-state">{state}</p>{links?<><div className="dt-coords"><span>Latitude<strong>{current.latitude.toFixed(6)}</strong></span><span>Longitude<strong>{current.longitude.toFixed(6)}</strong></span><span>Accuracy<strong>±{Math.round(current.accuracy)} m</strong></span></div><p>Fix: {new Date(current.observedMillis).toLocaleString('en-LK')} · Received: {new Date(current.receivedMillis).toLocaleTimeString('en-LK')}</p>{map?<iframe title="Last received driver location on OpenStreetMap" className="dt-map" src={links.embed} referrerPolicy="no-referrer" loading="lazy"/>:<div className="dt-placeholder"><p>Open the map to view the last received position. Coordinates will be sent to OpenStreetMap.</p><button className="v5-primary" onClick={()=>setMapId(current.deliveryId)}>Show map</button></div>}<div className="dt-actions"><a href={links.external} target="_blank" rel="noreferrer">Open in OpenStreetMap</a>{map&&<button className="v5-outline" onClick={()=>setMapId(null)}>Hide map</button>}</div></>:<div className="dt-placeholder">Waiting for the driver to share a GPS position.</div>}</>:<div className="dt-placeholder">Select an active delivery.</div>}</section></div>
  <p className="dt-foot">{last&&!error?`Last refreshed ${new Date(last).toLocaleTimeString('en-LK')}. `:''}Refreshes every 5 seconds. A position older than 60 seconds is stale; it does not confirm the driver's current location.</p>
 </div>
}
