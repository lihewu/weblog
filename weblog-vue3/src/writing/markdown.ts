import { Marked } from 'marked'
import DOMPurify from 'dompurify'

function literal(text: string) {
  return text.replaceAll('&', '&amp;').replaceAll('<', '&lt;').replaceAll('>', '&gt;')
}

// 文章只支持 Markdown。原始 HTML 和外链图片都不作为活动内容加载。
const parser = new Marked({
  async: false,
  gfm: true,
  renderer: {
    html: ({ text }) => literal(text),
    image: ({ text }) => literal(text || '图片'),
  },
})

export function parseMarkdown(markdown: string) {
  return parser.parse(markdown, { async: false })
}

export function safeHref(href: string) {
  if (!href || /[\\\u0000-\u001f\u007f]/.test(href) || href.startsWith('//')) return false
  return /^(https?:\/\/|mailto:|\/(?!\/)|#)/i.test(href)
}

export function renderMarkdown(markdown: string) {
  const fragment = DOMPurify.sanitize(parseMarkdown(markdown), {
    RETURN_DOM_FRAGMENT: true,
    ALLOWED_TAGS: [
      'h1', 'h2', 'h3', 'h4', 'h5', 'h6', 'p', 'br', 'hr', 'blockquote', 'ul', 'ol', 'li',
      'strong', 'em', 'del', 'code', 'pre', 'a', 'table', 'thead', 'tbody', 'tr', 'th', 'td',
    ],
    ALLOWED_ATTR: ['href', 'title', 'start'],
    ALLOW_DATA_ATTR: false,
    ALLOW_ARIA_ATTR: false,
  })
  if (!fragment) throw new Error('无法安全渲染 Markdown')
  for (const link of fragment.querySelectorAll('a')) {
    const href = link.getAttribute('href')?.trim()
    if (!href || !safeHref(href)) {
      link.replaceWith(...link.childNodes)
    } else if (!href.startsWith('#')) {
      link.target = '_blank'
      link.rel = 'noopener noreferrer'
    }
  }
  return fragment
}
