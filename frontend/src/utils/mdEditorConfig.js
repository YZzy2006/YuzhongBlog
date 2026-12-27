import { config } from 'md-editor-v3'
import hljs from './markdownHighlight'

// Lazy-load heavy extensions only when actually needed
let configured = false

export async function ensureMdConfig() {
  if (configured) return
  configured = true

  const [katexMod, mermaidMod, echartsMod] = await Promise.all([
    import('katex'),
    import('mermaid'),
    import('echarts')
  ])

  await import('katex/dist/katex.min.css')

  config({
    editorExtensions: {
      highlight: { instance: hljs },
      katex: { instance: katexMod.default },
      mermaid: { instance: mermaidMod.default },
      echarts: {
        instance: echartsMod,
        parseOption: (text) => JSON.parse(text)
      }
    },
    // Disable CDN loading to prevent Tracking Prevention warnings
    editorConfig: {
      languageUserDefined: {}
    }
  })
}

ensureMdConfig()
