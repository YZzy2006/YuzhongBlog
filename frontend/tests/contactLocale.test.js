import {test} from 'node:test'
import assert from 'node:assert/strict'
import {createI18n} from 'vue-i18n'
import zh from '../src/i18n/locales/zh-CN.js'
import en from '../src/i18n/locales/en-US.js'
for(const [locale,messages]of [['zh-CN',zh],['en-US',en]]){
 test(`${locale} email example placeholders compile with literal at-signs`,()=>{
  const i18n=createI18n({legacy:false,locale,messages:{[locale]:messages}})
  assert.ok(i18n.global.t('adminSettings.contactQqEmailPlaceholder').includes('123456@qq.com'))
  assert.ok(i18n.global.t('adminSettings.contactGmailPlaceholder').includes('name@gmail.com'))
 })
}
