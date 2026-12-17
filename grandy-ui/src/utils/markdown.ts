import { marked } from 'marked'
import DOMPurify from 'dompurify'

marked.setOptions({
  gfm: true,
  breaks: true
})

/**
 * 将 Markdown 安全渲染为 HTML，并将表格包裹在可横向滚动容器中
 */
export function renderMarkdown(raw: string): string {
  if (!raw) return ''
  const parsed = marked.parse(raw)
  const html = typeof parsed === 'string' ? parsed : ''
  const clean = DOMPurify.sanitize(html, {
    USE_PROFILES: { html: true }
  })
  return clean
    .replace(/<table>/g, '<div class="md-table-wrap"><table>')
    .replace(/<\/table>/g, '</table></div>')
}
