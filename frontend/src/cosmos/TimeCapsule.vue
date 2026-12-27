<template>
  <dialog ref="box" class="realm-modal" :aria-label="$t('realm.time')" @click.self="box.close()">
    <section>
      <header><h2>{{ $t('realm.time') }}</h2><button @click="box.close()" :aria-label="$t('home.closePanel')">×</button></header>
      <p>{{ $t('realm.privacy') }}</p>
      <form @submit.prevent="seal">
        <textarea v-model.trim="draft" required maxlength="2000" :placeholder="$t('realm.write')" :aria-label="$t('realm.write')"></textarea>
        <label>{{ $t('realm.when') }} <input type="date" v-model="when" :min="tomorrow" required/></label>
        <button class="gold" :disabled="!draft || !when">{{ $t('realm.seal') }}</button>
      </form>
      <p role="status" v-if="status">{{ $t('realm.'+status) }}</p>
      <div v-for="(letter,i) in letters" :key="letter.id" class="letter">
        <span>{{ letter.sent }} → {{ letter.when }}</span>
        <button v-if="letter.when<=today" @click="open=open===letter.id?null:letter.id">{{ $t('realm.open') }}</button>
        <small v-else>{{ $t('realm.sealed') }}</small>
        <button @click="remove(i)" :aria-label="$t('realm.remove')">×</button>
        <p v-if="letter.when<=today && open===letter.id">{{ letter.text }}</p>
      </div>
    </section>
  </dialog>
</template>
<script setup>
import {ref, computed} from 'vue'
import {useI18n} from 'vue-i18n'
const emit=defineEmits(['sealed'])
const {t}=useI18n()
const key='cosmos-letters'
const box=ref(), letters=ref([]), open=ref(null), draft=ref(''), when=ref(''), status=ref('')
const dateString=d=>[d.getFullYear(),String(d.getMonth()+1).padStart(2,'0'),String(d.getDate()).padStart(2,'0')].join('-')
const today=ref(dateString(new Date()))
const tomorrow=computed(()=>{
  const d=new Date(today.value+'T12:00:00')
  d.setDate(d.getDate()+1)
  return dateString(d)
})
function showModal(){
  today.value=dateString(new Date())
  status.value=''
  open.value=null
  if(!when.value || when.value<=today.value) when.value=tomorrow.value
  try { letters.value=JSON.parse(localStorage.getItem(key)||'[]') } catch { status.value='failed' }
  box.value.showModal()
}
function write(list){
  try{
    localStorage.setItem(key,JSON.stringify(list))
    letters.value=list
    status.value=''
    return true
  }catch{ status.value='failed'; return false }
}
function seal(){
  today.value=dateString(new Date())
  if(!draft.value || when.value<=today.value){ status.value='future'; return }
  if(write([{id:Date.now(),sent:today.value,when:when.value,text:draft.value},...letters.value])){
    draft.value=''
    status.value='sealed'
    emit('sealed')
  }
}
function remove(index){
  if(confirm(t('realm.confirm'))) write(letters.value.filter((_,i)=>i!==index))
}
defineExpose({showModal})
</script>
<style scoped>
textarea,input { color:inherit; font:inherit; padding:10px; background:#031e3199; border:1px solid #fff4; border-radius:10px; color-scheme:dark; max-width:100% }
textarea { width:100%; min-height:126px; resize:vertical }
form,.letter { display:flex; gap:10px; flex-wrap:wrap; align-items:center; margin-top:14px; justify-content:space-between }
.letter { padding:12px 0; border-top:1px solid #fff3 }
.letter p { white-space:pre-wrap; width:100%; overflow-wrap:anywhere }
small { color:#ffd99d }
</style>
