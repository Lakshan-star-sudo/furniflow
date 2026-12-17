export async function api(path, auth, options={}) {
 const headers = { ...(options.body ? {'Content-Type':'application/json'} : {}), ...(auth ? {'Authorization': `Basic ${btoa(unescape(encodeURIComponent(auth.email+':'+auth.password)))}`} : {}), ...options.headers };
 let response;
 try { response = await fetch(`/api${path}`, { ...options, headers }); }
 catch { throw new Error('Cannot connect to FurniFlow. Check your connection and try again.'); }
 if (response.status === 204) return null;
 const raw = await response.text(); let data;
 try { data = raw ? JSON.parse(raw) : null; } catch {data=raw;}
 if (!response.ok) {
   if(response.status===401) throw new Error('Invalid email or password, or account is inactive.');
   if(response.status===403) throw new Error('Your role does not have permission for this operation.');
   throw new Error((data && data.message) || (data && data.error) || `Request failed (HTTP ${response.status})`);
 }
 return cleanDisplay(data);
}

// Remove internal seed labels from business-facing views without modifying the database.
function cleanDisplay(value){
 if(typeof value==='string')return value.replace(/\bDEMO\s*\|\s*/gi,'');
 if(Array.isArray(value))return value.map(cleanDisplay);
 if(value&&typeof value==='object')return Object.fromEntries(Object.entries(value).map(([key,v])=>[key,cleanDisplay(v)]));
 return value;
}
