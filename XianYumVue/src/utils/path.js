// 浏览器端 path.resolve 的最小实现，替代 Node 的 path 模块
function normalize(parts) {
  const result = []
  for (const part of parts) {
    if (!part || part === '.') {
      continue
    }
    if (part === '..') {
      if (result.length && result[result.length - 1] !== '..') {
        result.pop()
      } else {
        result.push('..')
      }
    } else {
      result.push(part)
    }
  }
  return result
}

export function resolve(...paths) {
  let resolved = ''
  let isAbsolute = false

  for (let i = paths.length - 1; i >= -1 && !isAbsolute; i--) {
    const p = i >= 0 ? paths[i] : '/'
    if (!p) {
      continue
    }
    resolved = p + '/' + resolved
    isAbsolute = p.charAt(0) === '/'
  }

  const segments = normalize(resolved.split('/'))
  const result = segments.join('/')
  return (isAbsolute ? '/' : '') + result
}

export default { resolve }
