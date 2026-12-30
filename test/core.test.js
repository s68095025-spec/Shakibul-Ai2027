'use strict';
const test=require('node:test'),assert=require('node:assert/strict');const handler=require('../api/[...path].js'),core=require('../lib/core');
function res(){return{statusCode:0,body:'',writeHead(code){this.statusCode=code},end(body){this.body=body}}}async function invoke(url,method='GET',body){const response=res();await core.handle({url,method,headers:{},body},response);return{status:response.statusCode,data:JSON.parse(response.body)}}
test('Vercel catch-all exports a callable handler',()=>assert.equal(typeof handler,'function'));
test('health and status routes work without provider secrets',async()=>{const h=await invoke('/api/health'),s=await invoke('/api/status');assert.equal(h.status,200);assert.equal(s.status,200);assert.equal(s.data.provider,'free-router')});
test('chat fails closed without eligible free provider',async()=>{const r=await invoke('/api/chat','POST',{message:'hello'});assert.equal(r.status,412);assert.match(r.data.error,/No eligible free AI provider/)});
