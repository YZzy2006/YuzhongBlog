const clean = value => typeof value === 'string' ? value.trim() : ''

export function normalizeContacts(settings = {}) {
  const email = clean(settings.contact_email)
  const classifiedEmail = (key, provider) => Object.prototype.hasOwnProperty.call(settings, key)
    ? clean(settings[key])
    : isContactEmail(email, provider) ? email : ''
  return {
    github: clean(settings.contact_github),
    qq: clean(settings.contact_qq),
    email,
    qqEmail: classifiedEmail('contact_qq_email', 'qq'),
    gmail: classifiedEmail('contact_gmail', 'gmail'),
    wechat: clean(settings.contact_wechat)
  }
}

export function isContactEmail(value, provider) {
  const email = clean(value)
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) return false
  const domain = email.split('@').pop().toLowerCase()
  if (provider === 'qq') return ['qq.com', 'foxmail.com'].includes(domain)
  if (provider === 'gmail') return ['gmail.com', 'googlemail.com'].includes(domain)
  return true
}

export function safeContactLink(value) {
  try {
    const url = new URL(clean(value))
    return url.protocol === 'https:' && !url.username && !url.password ? url.href : ''
  } catch {
    return ''
  }
}

export async function copyContactText(text, browser = globalThis) {
  if (!text) throw new Error('Empty contact')
  try {
    await browser.navigator.clipboard.writeText(text)
    return
  } catch {
    const doc = browser.document
    const previousFocus = doc.activeElement
    const input = doc.createElement('textarea')
    input.value = text
    input.readOnly = true
    input.style.cssText = 'position:fixed;left:-9999px;top:0;opacity:0'
    doc.body.appendChild(input)
    try {
      input.select()
      if (!doc.execCommand?.('copy')) throw new Error('Clipboard unavailable')
    } finally {
      input.remove()
      previousFocus?.focus({ preventScroll: true })
    }
  }
}
