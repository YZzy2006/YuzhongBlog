import { defineAsyncComponent } from 'vue'

// The floating assistant mounts on every route. Only a rendered reply needs Markdown.
export default defineAsyncComponent(() => import('./ConfiguredPreview.js'))
