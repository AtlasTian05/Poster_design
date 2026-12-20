/** Device-local endpoint configuration; never include passwords or tokens in URLs. */
export function normalizeServerAddress(input) {
 const value=String(input||'').trim().replace(/\/+$/,'')
 if(value.length>200)throw new Error('服务器地址不能超过200个字符')
 const match=/^(https?):\/\/(\[[0-9a-fA-F:]+\]|[a-zA-Z0-9](?:[a-zA-Z0-9.-]*[a-zA-Z0-9])?)(?::([0-9]{1,5}))?(\/api)?$/.exec(value)
 if(!match)throw new Error('请输入 http(s)://主机:端口/api，不含账号、密码、查询参数或其他路径')
 const host=match[2].toLowerCase(),port=match[3]?Number(match[3]):null
 if(port!==null&&(port<1||port>65535))throw new Error('端口范围为1—65535')
 if(host.startsWith('[')) {
  const parts=host.slice(1,-1).split('::'),groups=parts.flatMap(part=>part?part.split(':'):[])
  if(parts.length>2||!groups.every(part=>/^[0-9a-f]{1,4}$/.test(part))||(parts.length===1?groups.length!==8:groups.length>=8))throw new Error('IPv6地址格式不正确')
 } else {
  if(host.split('.').some(part=>!part||part.startsWith('-')||part.endsWith('-')))throw new Error('主机名格式不正确')
  if(/^[0-9.]+$/.test(host)&&(host.split('.').length!==4||host.split('.').some(part=>Number(part)>255)))throw new Error('IPv4地址格式不正确')
 }
 return `${match[1]}://${host}${port===null?'':':'+port}/api`
}
