export const isFinal = name => ['final inspection','final quality inspection','final quality','final qc'].includes(String(name||'').trim().toLowerCase());
export const latest = history => [...(history||[])].sort((a,b)=>Number(b.qualityCheckId)-Number(a.qualityCheckId))[0];
export const itemStages = item => item.jobs.flatMap(job=>job.stages);
export const ref = (p,n)=>`${p}-${String(n).padStart(4,'0')}`;
export const today = ()=>{const d=new Date();return new Date(d.getTime()-d.getTimezoneOffset()*60000).toISOString().slice(0,10)};
export const criteria = [['dimensions','Dimensions and tolerances'],['stability','Structural stability'],['finish','Surface finish'],['joints','Assembly and joints'],['specifications','Customer specifications']];
export function manufacturingBlock(item, reworks=[]) {
 if(item.status!=='COMPLETED')return 'Complete the work-order item';
 if(!item.jobs.length||item.jobs.some(j=>!j.stages.length))return 'Record manufacturing jobs and stages';
 if(item.jobs.some(j=>j.status!=='COMPLETED'))return 'Complete all jobs';
 const stages=itemStages(item), operations=stages.filter(s=>!isFinal(s.name));
 if(!operations.length||operations.some(s=>s.status!=='COMPLETED'))return 'Complete all manufacturing operations';
 if(operations.some(s=>latest(s.inspections)?.result==='FAILED'||reworks.some(r=>r.stageId===s.stageId&&r.status!=='COMPLETED')))return 'Resolve intermediate quality failures';
 return null;
}
export function releaseBlock(item,reworks=[]){
 const block=manufacturingBlock(item,reworks);if(block)return block;
 const steps=itemStages(item), finals=steps.filter(s=>isFinal(s.name));
 if(!finals.length||finals.some(s=>s.status!=='COMPLETED'))return 'Send the completed furniture to final inspection';
 if(steps.some(s=>latest(s.inspections)?.result==='FAILED'||reworks.some(r=>r.stageId===s.stageId&&r.status!=='COMPLETED')))return 'Resolve outstanding quality failures and re-inspect';
 if(finals.some(s=>latest(s.inspections)?.result!=='PASSED'))return 'Pass final product inspection';
 return null;
}
