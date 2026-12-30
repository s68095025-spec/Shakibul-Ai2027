'use strict';
const http=require('http');
const core=require('./lib/core');
const port=Number(process.env.PORT||3000),host=process.env.HOST||'127.0.0.1';
http.createServer((req,res)=>core.handle(req,res)).listen(port,host,()=>console.log('SHAKIBUL AI running at http://'+host+':'+port));
