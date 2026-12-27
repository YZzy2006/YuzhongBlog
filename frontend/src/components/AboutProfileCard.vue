<template>
  <div class="calling" @click="$emit('open')">
    <div class="identity">
      <span class="seal"><img v-if="avatar" @error="avatar=''" :src="ossImg(avatar)" alt=""><span v-else>{{ name[0] }}</span></span>
      <strong>{{ name }}</strong>
    </div>
    <p>{{ tagline || $t('about.subtitle') }}</p>
    <div v-if="socialLinks.length" class="profile-socials" role="group" :aria-label="$t('about.socialContacts')">
      <component v-for="contact in socialLinks" :key="contact.id"
        :is="contact.id === 'github' ? 'a' : 'button'"
        :href="contact.id === 'github' ? contact.value : undefined"
        :target="contact.id === 'github' ? '_blank' : undefined"
        :rel="contact.id === 'github' ? 'noopener noreferrer' : undefined"
        :type="contact.id === 'github' ? undefined : 'button'"
        class="profile-social-button" :class="{ copied: copiedContact === contact.id }"
        :data-contact="contact.id" :disabled="contact.id !== 'github' && copying"
        :title="contact.id === 'github' ? 'GitHub' : $t('about.copyContact', { label: contact.label })"
        :aria-label="contact.id === 'github' ? 'GitHub' : $t('about.copyContact', { label: contact.label })"
        @click.stop="contact.id !== 'github' && copyContact(contact)">
        <svg viewBox="0 0 24 24" width="23" height="23" aria-hidden="true" fill="currentColor">
          <path v-if="copiedContact === contact.id" d="m5 12 4 4L19 6" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" />
          <path v-else-if="contact.id === 'github'" d="M12 .7a11.3 11.3 0 0 0-3.57 22.02c.57.1.77-.24.77-.54v-2.1c-3.16.69-3.83-1.34-3.83-1.34-.52-1.32-1.27-1.67-1.27-1.67-1.03-.71.08-.7.08-.7 1.14.08 1.74 1.17 1.74 1.17 1.01 1.73 2.65 1.23 3.3.94.1-.73.39-1.23.72-1.51-2.52-.29-5.17-1.26-5.17-5.59 0-1.23.44-2.24 1.16-3.03-.12-.28-.5-1.44.11-3 0 0 .95-.31 3.11 1.16a10.85 10.85 0 0 1 5.67 0c2.16-1.47 3.1-1.16 3.1-1.16.62 1.56.24 2.72.12 3 .72.79 1.15 1.8 1.15 3.03 0 4.34-2.65 5.3-5.18 5.58.41.36.77 1.04.77 2.1v3.12c0 .3.2.65.78.54A11.3 11.3 0 0 0 12 .7Z" />
          <g v-else-if="contact.id === 'qq'">
            <path d="M12 2c-3.5 0-5.5 3.1-5.5 7.2L5 13.5c-.7 1.8-.5 2.8.1 2.9.5.1 1.2-.6 1.8-1.4.5 1.7 1.2 2.7 2.1 3.4-1.7.2-2.5.8-2.5 1.5 0 .9 1.5 1.5 3.2 1.5 1 0 1.8-.2 2.3-.6.5.4 1.3.6 2.3.6 1.7 0 3.2-.6 3.2-1.5 0-.7-.8-1.3-2.5-1.5.9-.7 1.6-1.7 2.1-3.4.6.8 1.3 1.5 1.8 1.4.6-.1.8-1.1.1-2.9l-1.5-4.3C17.5 5.1 15.5 2 12 2Z" />
            <ellipse cx="10" cy="7" rx=".8" ry="1.2" fill="var(--social-icon-eye, #f8fafc)"/><ellipse cx="14" cy="7" rx=".8" ry="1.2" fill="var(--social-icon-eye, #f8fafc)"/>
          </g>
          <g v-else-if="contact.id === 'qq-email'" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linejoin="round">
            <rect x="3" y="5" width="18" height="14" rx="2" /><path d="m3 6 9 7 9-7" />
          </g>
          <path v-else-if="contact.id === 'gmail'" d="M3 19V5l9 7 9-7v14M3 5h18M3 19h4V9m14 10h-4V9" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" />
          <g v-else>
            <path d="M10 3C5.6 3 2 5.8 2 9.3c0 2.1 1.3 4 3.3 5.2L4.5 17l3-1.5c.8.2 1.6.3 2.5.3h.7a6.5 6.5 0 0 1-.7-2.9c0-3.6 3.3-6.5 7.3-6.6C16 4.3 13.2 3 10 3Z" />
            <path d="M17.2 7.5c-3.5 0-6.3 2.4-6.3 5.4 0 3 2.8 5.4 6.3 5.4.7 0 1.3-.1 2-.3l2.3 1.2-.6-2a5.1 5.1 0 0 0 2.6-4.3c0-3-2.8-5.4-6.3-5.4Z" />
            <circle cx="7.2" cy="8" r=".8" fill="var(--social-icon-eye, #f8fafc)"/><circle cx="12.3" cy="8" r=".8" fill="var(--social-icon-eye, #f8fafc)"/><circle cx="15" cy="11.7" r=".7" fill="var(--social-icon-eye, #f8fafc)"/><circle cx="19.5" cy="11.7" r=".7" fill="var(--social-icon-eye, #f8fafc)"/>
          </g>
        </svg>
      </component>
    </div>
    <button type="button" class="profile-view-btn" @click="$emit('open')" aria-haspopup="dialog">
      <svg viewBox="0 0 30 24" aria-hidden="true" fill="none" stroke="currentColor" stroke-width="2.4">
        <path d="m3 5 7 7-7 7m11 0h12"/>
      </svg>
      {{ $t('about.viewProfile') }}
      <span aria-hidden="true">↗</span>
    </button>
  </div>
</template>
<script setup>
import { computed, ref, watch, onUnmounted } from 'vue'
import { ElMessage } from 'element-plus/es/components/message/index.mjs'
import { normalizeContacts, safeContactLink, copyContactText } from '../utils/socialContacts'

import { useI18n } from 'vue-i18n'
import { ossImg } from '../utils/oss'
const { t } = useI18n()
defineEmits(['open'])
const props = defineProps({ site:Object })
const name = computed(() => props.site?.siteName || t('nav.brand'))
const tagline = computed(() => props.site?.extraSettings?.site_tagline || props.site?.siteDescription)
const avatar = ref('')
watch(() => props.site?.extraSettings?.site_avatar, value => { avatar.value = value },{ immediate:true })
const contacts = computed(() => normalizeContacts(props.site?.extraSettings || {}))
const copiedContact = ref('')
const copying = ref(false)
let copyTimer = null
const socialLinks = computed(() => [
  { id: 'github', label: 'GitHub', value: safeContactLink(contacts.value.github) },
  { id: 'qq', label: t('about.qq'), value: contacts.value.qq },
  { id: 'qq-email', label: t('about.qqEmail'), value: contacts.value.qqEmail },
  { id: 'gmail', label: 'Gmail', value: contacts.value.gmail },
  { id: 'wechat', label: t('about.wechat'), value: contacts.value.wechat }
].filter(contact => contact.value))

async function copyContact(contact) {
  if (copying.value) return
  copying.value = true
  try {
    await copyContactText(contact.value)
    copiedContact.value = contact.id
    clearTimeout(copyTimer)
    copyTimer = setTimeout(() => { copiedContact.value = '' }, 2000)
    ElMessage.success(t('about.contactCopied', { label: contact.label }))
  } catch {
    ElMessage.error(t('about.contactCopyFailed'))
  } finally {
    copying.value = false
  }
}

onUnmounted(() => clearTimeout(copyTimer))
</script>
<style scoped>
.calling { cursor:pointer; margin-top:clamp(20px,2.1vw,42px) }
.identity { display:flex; align-items:center; gap:18px; overflow-wrap:anywhere; font-size:clamp(22px,1.85vw,42px); letter-spacing:.04em }
.seal { flex:none; display:grid; place-items:center; width:clamp(44px,4vw,78px); aspect-ratio:1; border:1px solid #ffe0a1; background:linear-gradient(130deg,#287484,#122239); box-shadow:0 0 0 4px #fff1c724; border-radius:50%; overflow:hidden; font:normal clamp(28px,2.7vw,48px)/1 SectionBrush,serif; color:#ffe0a1 }
.seal img { width:100%; height:100%; object-fit:cover }
.calling .profile-view-btn { display:inline-flex; gap:17px; align-items:center; position:relative; border:0; background:linear-gradient(113deg,#fff0c8,#ffc771); border-radius:10px; padding:12px 26px 12px 24px; box-shadow:0 5px 0 #96562a,0 10px 32px #fc8e3344; color:#2b2432; font-size:clamp(16px,1.05vw,22px); font-weight:bold; cursor:pointer; margin-top:6px; transition:.3s }
button svg { width:30px; transition:transform .4s }
.calling button:hover { transform:translateY(-3px); filter:brightness(1.09) }
button:hover svg { transform:translateX(3px) }
@media(max-width:740px) { .identity { font-size:20px } .calling { margin-top:12px } .calling .profile-view-btn { padding:9px 20px } }
.profile-socials { display:flex; flex-wrap:wrap; gap:8px; margin:0 0 14px }
.profile-social-button { --social-icon-eye:#163945; display:grid; place-items:center; border-radius:50%; background:#102937db; color:#ffebbd; border:1px solid #ffdda378; width:42px; height:42px; cursor:pointer }
.profile-social-button:hover,.profile-social-button.copied { color:#89ffe2; border-color:currentColor }
</style>
