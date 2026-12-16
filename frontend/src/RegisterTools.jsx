import React,{useEffect,useState} from 'react';
import {pageSlice} from './registerUtils.js';
import './register-tools.css';
// Filter changes reset the displayed page; page is clamped when a refresh removes records.
export function usePage(rows,filterKey,size=15){
 const [state,setState]=useState({key:filterKey,index:0});
 useEffect(()=>{setState({key:filterKey,index:0})},[filterKey]);
 const page=pageSlice(rows,state.key===filterKey?state.index:0,size);
 return {...page,go:index=>setState({key:filterKey,index})};
}
export function Pager({page}){
 return <div className="ff-pager" aria-label="Record pagination"><span aria-live="polite">{page.total?`${page.from}–${page.to} of ${page.total}`:'No matching records'}</span>{page.pages>1&&<div className="ff-page-buttons"><button type="button" disabled={page.index===0} onClick={()=>page.go(page.index-1)}>Previous</button><span>Page {page.index+1} / {page.pages}</span><button type="button" disabled={page.index+1===page.pages} onClick={()=>page.go(page.index+1)}>Next</button></div>}</div>;
}
export function RegisterSearch({search,setSearch,placeholder,status,setStatus,statuses=[]}){
 return <div className="ff-register-search"><label>Search<input type="search" placeholder={placeholder} value={search} onChange={e=>setSearch(e.target.value)}/></label>{setStatus&&<label>Status<select value={status} onChange={e=>setStatus(e.target.value)}><option value="ALL">All statuses</option>{statuses.map(s=><option key={s} value={s}>{String(s).replaceAll('_',' ')}</option>)}</select></label>}{(search||(setStatus&&status!=='ALL'))&&<button type="button" onClick={()=>{setSearch('');setStatus?.('ALL')}}>Clear filters</button>}</div>;
}
