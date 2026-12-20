import test from 'node:test'
import assert from 'node:assert/strict'
import vm from 'node:vm'
import {readFileSync} from 'node:fs'
import {normalizeServerAddress} from '../src/api/server-address.mjs'
test('normalizes trusted LAN, domain and IPv6 addresses',()=>{
 for(const [a,b] of [[' http://192.168.1.10:8080/ ','http://192.168.1.10:8080/api'],['https://EXAMPLE.test/api/','https://example.test/api'],['http://localhost:8080','http://localhost:8080/api'],['http://[::1]:8080','http://[::1]:8080/api']])assert.equal(normalizeServerAddress(a),b)
})
test('rejects credentials, query, fragment, wrong paths, schemes, host and port',()=>{
 for(const value of ['','/api','file:///api','javascript:alert(1)','https://user:pass@example.test','https://a.test/api?token=x','https://a.test/api#x','https://a.test/private','https://a.test:0','https://a.test:65536','http://999.1.2.3','https://a..test','https://-a.test','http://[::::]','http://[1:2:3]','http://[12345::1]'])assert.throws(()=>normalizeServerAddress(value),undefined,value)
})
function client({h5=false,entries={}}={}){
 const storage=new Map(Object.entries(entries)),calls=[],pending=[]
 const uni={getStorageSync:k=>storage.get(k),setStorageSync:(k,v)=>storage.set(k,v),request:o=>{calls.push(o);pending.push(o)},showToast(){},uploadFile:o=>{calls.push(o);pending.push(o)},downloadFile:o=>{calls.push(o);pending.push(o)}}
 let source=readFileSync(new URL('../src/api/index.js',import.meta.url),'utf8')
 source=source.replace(/import .*\n/g,'').replace(/\/\/ #ifndef H5\n([\s\S]*?)\/\/ #endif/g,(_,s)=>h5?'':s).replaceAll('import.meta.env.VITE_API_BASE','undefined').replace(/export /g,'')
 source+='\nthis.api={network,auth,session,configureServerAddress,checkServerAddress,request,upload,image}'
 const ctx={reactive:v=>v,uni,normalizeServerAddress};vm.runInNewContext(source,ctx)
 return {...ctx.api,storage,calls,pending,uni}
}
test('native configuration persists and logs out without transferring token',()=>{
 const c=client();c.session({token:'local-test-token',user:{id:1}});c.configureServerAddress('http://192.168.1.8:8080')
 assert.equal(c.network.base,'http://192.168.1.8:8080/api');assert.equal(c.auth.token,'');assert.equal(c.storage.get('jianxing.server'),c.network.base)
 const reboot=client({entries:Object.fromEntries(c.storage)});assert.equal(reboot.network.base,c.network.base);assert.equal(reboot.auth.token,'')
})
test('native load does not reuse legacy H5 token',()=>{const c=client({entries:{'jianxing.token':'must-not-transfer','jianxing.server':'http://192.168.1.8:8080/api'}});assert.equal(c.auth.token,'')})
test('H5 keeps same origin proxy and cannot override server',()=>{const c=client({h5:true,entries:{'jianxing.server':'http://other.test/api','jianxing.token':'h5-only'}});assert.equal(c.network.base,'/api');assert.equal(c.auth.token,'h5-only');assert.throws(()=>c.configureServerAddress('http://other.test/api'))})
test('unavailable storage leaves active server and session unchanged',()=>{const c=client();c.session({token:'a',user:{id:1}});c.uni.setStorageSync=()=>{throw new Error('blocked')};assert.throws(()=>c.configureServerAddress('http://other.test/api'));assert.equal(c.network.base,'http://127.0.0.1:8080/api');assert.equal(c.auth.token,'a')})
test('health check is anonymous and validates response',async()=>{const c=client();c.session({token:'a',user:{id:1}});const p=c.checkServerAddress('http://192.168.1.8:8080');assert.equal(c.calls[0].header,undefined);assert.equal(c.calls[0].url,'http://192.168.1.8:8080/api/health');c.pending.shift().success({statusCode:200,data:{status:'UP'}});assert.equal(await p,true)})
test('server switch discards old server request, upload and image responses',async()=>{
 for(const kind of ['request','upload','image']){const c=client();const p=c[kind]('/me');const rejected=assert.rejects(p);c.configureServerAddress('http://other.test');c.pending.shift().success({statusCode:kind==='upload'?201:200,data:kind==='upload'?'{}':{},tempFilePath:'old-image'});await rejected}
})
test('same endpoint is a no-op, resetting endpoint clears session',()=>{const c=client();c.session({token:'a',user:{id:1}});assert.equal(c.configureServerAddress('http://127.0.0.1:8080/api'),false);assert.equal(c.auth.token,'a');c.configureServerAddress('http://other.test');c.configureServerAddress('');assert.equal(c.network.base,'http://127.0.0.1:8080/api')})
test('health check rejects non-health responses and connection failures',async()=>{for(const result of ['wrong','network']){const c=client();const p=c.checkServerAddress('http://other.test');const rejected=assert.rejects(p);const call=c.pending.shift();if(result==='wrong')call.success({statusCode:200,data:{html:'login'}});else call.fail({});await rejected}})
