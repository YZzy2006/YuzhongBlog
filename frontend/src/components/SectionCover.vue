<script setup>
import { computed } from 'vue'
import { coverById } from '../utils/articleCovers'

const props = defineProps({ title: String, artwork: String, tone: String, playing: Boolean })
const sign = computed(() => ({
  'objects-2': 'pen', 'fantasy-3': 'sound', 'objects-1': 'lens', 'tech-1': 'circuit',
  'city-1': 'rail', 'seasons-3': 'mail', 'tech-3': 'stars', 'people-2': 'code'
})[props.artwork])
const bars = [4, 7, 13, 9, 19, 30, 16, 8, 13, 22, 11, 5, 8, 14, 21, 12, 6, 4]
</script>

<template>
  <header class="section-cover" :data-sign="sign" :style="{ '--tone': tone }">
    <img :src="coverById[artwork].src" alt="" decoding="async" fetchpriority="high">
    <svg class="hills" viewBox="0 0 640 160" preserveAspectRatio="none" aria-hidden="true">
      <path d="M0 46 32 72 58 65 93 85 114 83 148 105 197 98 226 107 259 103 287 115 322 108 355 95 376 99 435 67 462 75 500 56 515 65 570 47 640 90V160H0Z"/>
      <path d="M0 85 62 99 87 114 112 112 152 121 184 117 253 132 321 122 388 128 413 117 451 114 490 101 512 103 547 80 595 95 640 76V160H0Z"/>
      <path d="M0 103Q146 146 228 143T449 130L501 122 593 109 640 103V160H0Z"/>
    </svg>
    <div class="inscription">
      <h1 :class="{ brush: /[一-龥]/.test(title) }">{{ title }}<i aria-hidden="true">雨</i></h1>
      <p v-if="$slots.default"><slot /></p>
      <svg class="signature" viewBox="0 0 164 36" aria-hidden="true" :class="{ playing }">
        <g v-if="sign === 'sound'">
          <path d="M1 18h22m97 0h38"/>
          <path v-for="(bar,i) in bars" :key="i" class="meter" :d="'M'+(29+i*5)+' '+(18-bar/2)+'v'+bar" :style="{ animationDelay: -i*.34+'s' }"/>
        </g>
        <g v-else-if="sign === 'rail'">
          <path d="M1 17H157M1 21H157" opacity=".5"/>
          <circle v-for="x in [14, 58, 99, 145]" :key="x" :cx="x" cy="19" r="4" fill="var(--tone)"/>
          <g class="train"><path d="M22 15V6Q22 3 26 3H43L50 11V15ZM29 7V11M35 7V11M41 7L44 11"/></g>
        </g>
        <g v-else-if="sign === 'stars'">
          <path d="M2 21 30 14 57 25 74 11 106 18 128 7 159 13" opacity=".6"/>
          <circle v-for="([x,y], i) in [[2,21],[30,14],[57,25],[74,11],[106,18],[128,7],[159,13]]" :key="i" :cx="x" :cy="y" :r="i%2?2.7:1.5" fill="currentColor"/>
          <path class="spark" d="M74 1Q74 11 65 11Q74 11 74 21Q74 11 83 11Q74 11 74 1" fill="currentColor"/>
        </g>
        <g v-else-if="sign === 'lens'">
          <path d="M1 18H54M106 18H158" stroke-dasharray="1 4"/>
          <path class="focus" d="M62 12V6H69M90 6H97V12M62 24V30H69M90 30H97V24"/>
          <circle cx="79.5" cy="18" r="7"/><circle cx="79.5" cy="18" r="2" fill="currentColor"/>
        </g>
        <g v-else-if="sign === 'circuit'">
          <path d="M1 24H36L49 11H72L84 23H114L125 12H155M1 17H34L46 5H63M90 29H118L128 19H143"/>
          <circle v-for="([x,y],i) in [[63,5],[90,29],[143,19],[155,12]]" :key="i" :cx="x" :cy="y" r="2"/>
          <path class="signal" d="M1 24H36L49 11H72L84 23H114L125 12H155"/>
        </g>
        <g v-else-if="sign === 'code'">
          <path d="M12 8 2 18 12 28M25 6 17 30M30 8 40 18 30 28M54 13H100M54 22H83"/>
          <path class="caret" d="M90 19V26" stroke-width="3"/>
        </g>
        <g v-else-if="sign === 'mail'">
          <path d="M0 24Q30 5 53 19T86 16C89 -4 59 8 82 20Q105 31 129 15" stroke-dasharray="3 5"/>
          <path class="flight" d="M130 13 155 4 148 27 141 18 155 4 138 15 139 24 143 20Z"/>
        </g>
        <g v-else>
          <path class="ink" d="M2 23Q34 12 87 13T45 23Q28 24 105 19"/>
          <path class="pen" d="M110 19 114 11 133 2 127 12 119 21 110 19 123 11M117 10 122 17"/>
        </g>
      </svg>
    </div>
  </header>
</template>

<style scoped>

.section-cover {
  --focus:50%; isolation:isolate; position:relative; border-radius:24px; overflow:hidden;
  min-height:clamp(180px,16vw,228px); display:flex; align-items:center;
  padding:25px clamp(26px,4.3vw,64px); margin-bottom:26px;
  background:var(--tone); color:white; text-align:left;
  box-shadow:0 13px 34px #0520361c;
}
[data-sign=pen] { --focus:68% }
[data-sign=sound] { --focus:31% }
[data-sign=code] { --focus:35% }
[data-sign=mail] { --focus:54% }
.section-cover img {
  position:absolute; inset:0 0 0 auto; width:78%; height:100%; object-fit:cover;
  object-position:50% var(--focus); z-index:-3;
}
.section-cover::before {
  content:''; position:absolute; inset:0; z-index:-2;
  background:linear-gradient(98deg,var(--tone) 24%,color-mix(in srgb,var(--tone) 76%,transparent) 35%,transparent 73%),
    linear-gradient(16deg,#00163180,transparent 92%), #10233914;
  box-shadow:inset 0 0 0 1px #ffffff29; border-radius:inherit;
}
.hills { position:absolute; left:0; width:58%; height:81%; bottom:0; z-index:-1; fill:#c7eee9; opacity:.065; mask-image:linear-gradient(90deg,black 42%,transparent) }
.hills path:nth-child(2) { fill:#00162c }
.inscription { width:48%; text-shadow:0 2px 10px #07203599 }
h1 { font:italic 600 clamp(30px,3vw,44px)/1.12 Georgia,serif; margin:0; text-wrap:balance; color:white }
h1.brush { font:400 clamp(44px,4.2vw,63px)/1.08 SectionBrush,KaiTi,serif; letter-spacing:.06em }
i { font:400 16px/1 SectionBrush,serif; display:inline-block; vertical-align:top; background:#ab4536; color:#fff2db; margin:.36em 0 0 .5em; padding:2px; border-radius:4px; border:1px solid #ffcdb9bd; transform:rotate(6deg); text-shadow:none }
p { font-size:14px; color:#f4faff; margin:11px 0 0; line-height:1.65; max-width:31em; text-wrap:balance }
.signature { width:142px; display:block; margin-top:10px; color:#ffdda2; fill:none; stroke:currentColor; stroke-linecap:round; stroke-linejoin:round; stroke-width:1.6 }
.signature * { transform-box:fill-box; transform-origin:center }
@media(prefers-reduced-motion:no-preference) {
  .section-cover img { transition:transform 1.3s cubic-bezier(.16,.75,.26,1) }
  .section-cover:hover img { transform:scale(1.045) }
  .section-cover:hover .train { transform:translateX(79px) }
  .section-cover:hover .focus { transform:scale(.7) }
  .section-cover:hover .spark { transform:rotate(90deg) scale(1.4) }
  .section-cover:hover .flight { transform:translate(6px,-3px) rotate(-8deg) }
  .section-cover:hover .pen { transform:translate(17px,-2px) rotate(12deg) }
  .train,.focus,.spark,.flight,.pen { transition:transform 1s cubic-bezier(.2,.8,.3,1) }
  .section-cover:hover .meter,.playing .meter { animation:level .78s ease-in-out 2 alternate }
  .playing .meter { animation-iteration-count:infinite }
  .section-cover:hover .caret { animation:level .6s steps(2) 3 }
  .signal,.ink { stroke-dasharray:260; animation:trace 1.5s ease-out }
  .section-cover:hover .signal { stroke:white; stroke-width:2.6; stroke-dasharray:12 200; animation:trace 1.5s linear reverse }
  @keyframes level { 50% { transform:scaleY(.25) } }
  @keyframes trace { from { stroke-dashoffset:260 } to { stroke-dashoffset:0 } }
}
@media(max-width:720px) {
  .section-cover { min-height:152px; padding:20px; border-radius:19px; margin-bottom:18px }
  .inscription { width:65% }
  .section-cover::before { background:linear-gradient(95deg,var(--tone) 13%,#06182b92 50%,#06182b16 93%) }
  .section-cover img { width:90%; object-position:32% var(--focus) }
  h1 { font-size:clamp(22px,5vw,29px) }
  h1.brush { font-size:clamp(31px,8.7vw,44px); letter-spacing:.01em }
  i { font-size:12px; margin-left:4px }
  p { font-size:12px; margin-top:7px }
  .signature { width:106px; margin-top:6px }
}
</style>
