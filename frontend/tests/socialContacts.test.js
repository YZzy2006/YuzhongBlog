import {test} from 'node:test'
import assert from 'node:assert/strict'
import {normalizeContacts, safeContactLink, copyContactText, isContactEmail} from '../src/utils/socialContacts.js'

test('existing GitHub and email settings are reused and all values are trimmed',()=>{
  assert.deepEqual(normalizeContacts({contact_github:' https://github.com/demo ',contact_qq:' 12345678 ',contact_email:' hello@example.test ',contact_wechat:' demo_wx '}),{
    github:'https://github.com/demo',qq:'12345678',email:'hello@example.test',qqEmail:'',gmail:'',wechat:'demo_wx'
  })
})
test('missing or non-string settings do not create fake contacts',()=>{
  assert.deepEqual(normalizeContacts({contact_github:null,contact_qq:[],contact_email:{}}),{github:'',qq:'',email:'',qqEmail:'',gmail:'',wechat:''})
})
test('external links require absolute HTTPS without embedded credentials',()=>{
  assert.equal(safeContactLink(' https://github.com/demo '),'https://github.com/demo')
  for(const url of ['javascript:alert(1)','data:text/html,test','http://github.com/demo','/relative','https://name:pass@github.com/demo','not a link'])assert.equal(safeContactLink(url),'')
})
test('clipboard API copies the exact contact value',async()=>{
  const writes=[]
  await copyContactText('wechat_demo',{navigator:{clipboard:{writeText:async v=>writes.push(v)}}})
  assert.deepEqual(writes,['wechat_demo'])
})
function fallbackBrowser(success){
  const state={removed:false,focused:false,selected:false,value:''}
  const textarea={style:{},setAttribute(){},select(){state.selected=true},remove(){state.removed=true}}
  const doc={activeElement:{focus(){state.focused=true}},body:{appendChild(el){state.value=el.value}},createElement:()=>textarea,execCommand:()=>success}
  return {state,browser:{navigator:{clipboard:{writeText:async()=>{throw Error('Denied')}}},document:doc}}
}
test('clipboard denial falls back to selection and restores focus',async()=>{
  const {browser,state}=fallbackBrowser(true)
  await copyContactText('12345678',browser)
  assert.deepEqual(state,{removed:true,focused:true,selected:true,value:'12345678'})
})
test('failed fallback rejects instead of reporting a false success',async()=>{
  const {browser,state}=fallbackBrowser(false)
  await assert.rejects(()=>copyContactText('demo',browser))
  assert.equal(state.removed,true)
  assert.equal(state.focused,true)
})
test('empty contacts never write to the clipboard',async()=>{
  let called=false
  await assert.rejects(()=>copyContactText('',{navigator:{clipboard:{writeText:()=>{called=true}}}}))
  assert.equal(called,false)
})

test('QQ email and Gmail remain independent and are trimmed',()=>{
  const values=normalizeContacts({contact_qq_email:' 123456@qq.com ',contact_gmail:' demo@gmail.com ',contact_email:' other@example.test '})
  assert.equal(values.qqEmail,'123456@qq.com')
  assert.equal(values.gmail,'demo@gmail.com')
  assert.equal(values.email,'other@example.test')
})
test('legacy QQ email is never mislabeled as Gmail',()=>{
  const values=normalizeContacts({contact_email:'123456@QQ.COM'})
  assert.equal(values.qqEmail,'123456@QQ.COM')
  assert.equal(values.gmail,'')
})
test('legacy Gmail is classified without overwriting its stored value',()=>{
  const values=normalizeContacts({contact_email:'demo@gmail.com'})
  assert.equal(values.gmail,'demo@gmail.com')
  assert.equal(values.qqEmail,'')
  assert.equal(values.email,'demo@gmail.com')
})
test('explicitly blank new fields suppress legacy shortcut fallback',()=>{
  const values=normalizeContacts({contact_email:'123456@qq.com',contact_qq_email:'',contact_gmail:''})
  assert.equal(values.qqEmail,'')
  assert.equal(values.gmail,'')
  assert.equal(values.email,'123456@qq.com')
})
test('provider validation rejects QQ addresses in the Gmail field and vice versa',()=>{
  assert.equal(isContactEmail('123456@qq.com','qq'),true)
  assert.equal(isContactEmail('demo@gmail.com','gmail'),true)
  assert.equal(isContactEmail('demo@gmail.com','qq'),false)
  assert.equal(isContactEmail('123456@qq.com','gmail'),false)
  assert.equal(isContactEmail('other@example.test'),true)
  assert.equal(isContactEmail('not-an-email'),false)
})
