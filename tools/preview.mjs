/** Local-only production-build preview. Not a hardened public web server. */
import http from 'node:http'
import https from 'node:https'
import {createReadStream,existsSync,statSync} from 'node:fs'
import {fileURLToPath} from 'node:url'
import {dirname,resolve,relative,extname,sep} from 'node:path'
const project=resolve(dirname(fileURLToPath(import.meta.url)),'..')
const mode=process.argv[2]||'web'
if(!['web','mobile'].includes(mode))throw new Error('Usage: node tools/preview.mjs [web|mobile]')
const root=resolve(project,mode==='web'?'poster-design-vue/dist':'poster-design-uniapp/dist/build/h5')
if(!existsSync(resolve(root,'index.html')))throw new Error('Build this client first')
const target=new URL(process.env.API_TARGET||'http://127.0.0.1:8080')
if(!['http:','https:'].includes(target.protocol))throw new Error('API_TARGET must be HTTP(S)')
const port=Number(process.env.PREVIEW_PORT||(mode==='web'?5180:5181))
if(!Number.isInteger(port)||port<1||port>65535)throw new Error('Invalid PREVIEW_PORT')
const types={'.html':'text/html; charset=utf-8','.js':'text/javascript; charset=utf-8','.css':'text/css; charset=utf-8','.json':'application/json; charset=utf-8','.svg':'image/svg+xml','.png':'image/png','.webp':'image/webp','.jpg':'image/jpeg','.woff2':'font/woff2'}
const server=http.createServer((req,res)=>{
 if(req.url==='/api'||req.url.startsWith('/api/')){
  const url=new URL(req.url,target)
  const upstream=(target.protocol==='https:'?https:http).request(url,{method:req.method,headers:{...req.headers,host:target.host}},r=>{res.writeHead(r.statusCode,r.headers);r.pipe(res)})
  upstream.setTimeout(15000,()=>upstream.destroy())
  upstream.on('error',()=>{if(!res.headersSent)res.writeHead(502,{'Content-Type':'text/plain; charset=utf-8'});res.end('Backend unavailable')})
  req.on('aborted',()=>upstream.destroy());req.pipe(upstream);return
 }
 if(!['GET','HEAD'].includes(req.method)){res.writeHead(405);res.end();return}
 let path
 try{path=decodeURIComponent(new URL(req.url,'http://localhost').pathname)}catch{res.writeHead(400);res.end();return}
 if(path.includes(String.fromCharCode(0))||path.includes(String.fromCharCode(92))){res.writeHead(400);res.end();return}
 let file=resolve(root,'.'+path);const rel=relative(root,file)
 if(rel==='..'||rel.startsWith('..'+sep)){res.writeHead(403);res.end();return}
 if(!existsSync(file)||!statSync(file).isFile()){
  if(!req.headers.accept?.includes('text/html')){res.writeHead(404);res.end();return}
  file=resolve(root,'index.html')
 }
 res.writeHead(200,{'Content-Type':types[extname(file)]||'application/octet-stream','Cache-Control':'no-store'})
 if(req.method==='HEAD'){res.end();return}
 const stream=createReadStream(file);stream.on('error',()=>res.destroy());stream.pipe(res)
})
server.listen(port,'127.0.0.1',()=>console.log(`${mode} production preview: http://127.0.0.1:${port}`))
server.on('error',e=>{console.error(e.code||'Preview failed');process.exitCode=1})
