'use strict';
const env=k=>process.env[k]||'';
const err=(code,message)=>Object.assign(new Error(message),{code});
function providerStatus(){
 const all=[
  {id:'groq',ready:!!env('GROQ_API_KEY')&&env('GROQ_FREE_TIER_CONFIRMED')==='true',model:env('GROQ_FREE_MODEL')||'llama-3.3-70b-versatile'},
  {id:'openrouter',ready:!!env('OPENROUTER_API_KEY'),model:env('OPENROUTER_FREE_MODEL')||'openrouter/free'},
  {id:'gemini',ready:!!env('GOOGLE_GEMINI_API_KEY')&&env('GEMINI_FREE_TIER_CONFIRMED')==='true'&&!!env('GEMINI_FREE_MODEL'),model:env('GEMINI_FREE_MODEL')||null}
 ];
 return (env('AI_PROVIDER_ORDER')||'groq,openrouter,gemini').split(',').map(x=>x.trim().toLowerCase()).map(id=>all.find(p=>p.id===id)).filter(Boolean);
}
const hasFreeProvider=()=>providerStatus().some(p=>p.ready);
function openAIMessages(history,memory,system){
 const out=[{role:'system',content:system+(memory.length?'\nOwner memory:\n'+memory.map(m=>'- ('+m.category+') '+m.text).join('\n'):'')}];
 for(const m of history){
  if(typeof m.content==='string'){out.push({role:m.role,content:m.content});continue;}
  if(!Array.isArray(m.content))continue;
  if(m.role==='assistant'){
   const text=m.content.filter(x=>x.type==='text').map(x=>x.text).join('\n');
   const calls=m.content.filter(x=>x.type==='tool_use').map(x=>({id:x.id,type:'function',function:{name:x.name,arguments:JSON.stringify(x.input||{})}}));
   if(calls.length)out.push({role:'assistant',content:text||null,tool_calls:calls});else if(text)out.push({role:'assistant',content:text});
  }else for(const x of m.content)if(x.type==='tool_result')out.push({role:'tool',tool_call_id:x.tool_use_id,content:String(x.content||'')});
 }
 return out;
}
const openAITools=tools=>tools.map(t=>({type:'function',function:{name:t.name,description:t.description,parameters:t.input_schema||{type:'object',properties:{}}}}));
async function callCompatible(p,history,memory,system,tools,timeoutMs){
 if(p.id==='openrouter'&&p.model!=='openrouter/free'&&!p.model.endsWith(':free'))throw err(412,'Blocked non-free OpenRouter model: '+p.model);
 const url=p.id==='groq'?'https://api.groq.com/openai/v1/chat/completions':'https://openrouter.ai/api/v1/chat/completions';
 let r;try{r=await fetch(url,{method:'POST',signal:AbortSignal.timeout(timeoutMs),headers:{authorization:'Bearer '+(p.id==='groq'?env('GROQ_API_KEY'):env('OPENROUTER_API_KEY')),'content-type':'application/json'},body:JSON.stringify({model:p.model,messages:openAIMessages(history,memory,system),max_tokens:2048,tools:openAITools(tools),tool_choice:'auto'})});}catch(e){throw err(504,p.id+' request failed: '+e.message);}
 let d;try{d=await r.json();}catch{throw err(502,p.id+' returned invalid JSON (HTTP '+r.status+').');}
 if(!r.ok||d.error)throw err(502,p.id+' error: '+(d.error?.message||'HTTP '+r.status));
 const m=d.choices?.[0]?.message;if(!m)throw err(502,p.id+' returned no assistant message.');
 const content=[];if(m.content)content.push({type:'text',text:m.content});
 for(const c of m.tool_calls||[]){let input;try{input=JSON.parse(c.function.arguments||'{}');}catch{throw err(502,p.id+' returned invalid tool arguments.');}content.push({type:'tool_use',id:c.id,name:c.function.name,input});}
 return {content,stop_reason:m.tool_calls?.length?'tool_use':'end_turn',provider:p.id,model:p.model};
}
function geminiSchema(s){if(!s||typeof s!=='object')return s;const o={...s};if(typeof o.type==='string')o.type=o.type.toUpperCase();if(o.properties)o.properties=Object.fromEntries(Object.entries(o.properties).map(([k,v])=>[k,geminiSchema(v)]));if(o.items)o.items=geminiSchema(o.items);return o;}
async function callGemini(p,history,memory,system,tools,timeoutMs){
 const names=new Map(),contents=[];
 for(const m of history){
  if(typeof m.content==='string'){contents.push({role:m.role==='assistant'?'model':'user',parts:[{text:m.content}]});continue;}
  if(!Array.isArray(m.content))continue;
  if(m.role==='assistant'){const parts=[];for(const b of m.content){if(b.type==='text')parts.push({text:b.text});if(b.type==='tool_use'){names.set(b.id,b.name);parts.push({functionCall:{name:b.name,args:b.input||{}}});}}if(parts.length)contents.push({role:'model',parts});}
  else {const parts=m.content.filter(b=>b.type==='tool_result').map(b=>({functionResponse:{name:names.get(b.tool_use_id)||'unknown_tool',response:{result:String(b.content||'')}}}));if(parts.length)contents.push({role:'user',parts});}
 }
 const url='https://generativelanguage.googleapis.com/v1beta/models/'+encodeURIComponent(p.model)+':generateContent?key='+encodeURIComponent(env('GOOGLE_GEMINI_API_KEY'));
 let r;try{r=await fetch(url,{method:'POST',signal:AbortSignal.timeout(timeoutMs),headers:{'content-type':'application/json'},body:JSON.stringify({systemInstruction:{parts:[{text:system+(memory.length?'\nOwner memory:\n'+memory.map(m=>'- ('+m.category+') '+m.text).join('\n'):'')}]},contents,tools:[{functionDeclarations:tools.map(t=>({name:t.name,description:t.description,parameters:geminiSchema(t.input_schema||{type:'object',properties:{}})}))}],generationConfig:{maxOutputTokens:2048}})});}catch(e){throw err(504,'Gemini request failed: '+e.message);}
 let d;try{d=await r.json();}catch{throw err(502,'Gemini returned invalid JSON.');}if(!r.ok||d.error)throw err(502,'Gemini error: '+(d.error?.message||'HTTP '+r.status));
 const content=[];for(const x of d.candidates?.[0]?.content?.parts||[]){if(x.text)content.push({type:'text',text:x.text});if(x.functionCall)content.push({type:'tool_use',id:'gemini_'+Math.random().toString(36).slice(2),name:x.functionCall.name,input:x.functionCall.args||{}});}
 return {content,stop_reason:content.some(x=>x.type==='tool_use')?'tool_use':'end_turn',provider:'gemini',model:p.model};
}
async function callFreeModel(history,memory,system,tools,timeoutMs){
 const ready=providerStatus().filter(p=>p.ready);if(!ready.length)throw err(412,'No eligible free AI provider is configured. Paid providers are disabled.');
 const errors=[];for(const p of ready)try{return p.id==='gemini'?await callGemini(p,history,memory,system,tools,timeoutMs):await callCompatible(p,history,memory,system,tools,timeoutMs);}catch(e){errors.push(p.id+': '+e.message);}
 throw err(503,'All configured free AI providers failed or reached quota. No paid fallback was attempted. '+errors.join(' | '));
}
module.exports={providerStatus,hasFreeProvider,callFreeModel,openAIMessages,geminiSchema};
