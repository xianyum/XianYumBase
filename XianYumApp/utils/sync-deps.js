// 依赖清单同步脚本：扫描 uni_modules 与 node_modules 的实际 package.json，重新生成 pages/mine/deps/deps.js
// 用法：在项目根目录执行 node utils/sync-deps.js
const fs = require('fs')
const path = require('path')

const ROOT = path.resolve(__dirname, '..')
const TARGET = path.join(ROOT, 'pages', 'mine', 'deps', 'deps.js')

const readJson = (file) => {
  try {
    return JSON.parse(fs.readFileSync(file, 'utf8'))
  } catch (e) {
    return null
  }
}

// 列出目录下的一级子目录名（忽略隐藏目录）
const listDirs = (dir) => {
  if (!fs.existsSync(dir)) return []
  return fs
    .readdirSync(dir, { withFileTypes: true })
    .filter((item) => item.isDirectory() && !item.name.startsWith('.'))
    .map((item) => item.name)
    .sort()
}

const normalizeText = (text) => String(text || '').replace(/\s+/g, ' ').trim()

const literal = (value) => JSON.stringify(value)

// uni_modules：id / name / version / description
const uniModules = []
const uniModulesDir = path.join(ROOT, 'uni_modules')
for (const name of listDirs(uniModulesDir)) {
  const pkg = readJson(path.join(uniModulesDir, name, 'package.json'))
  if (!pkg) continue
  const id = pkg.id || name
  uniModules.push({
    id,
    name: pkg.name || id,
    version: pkg.version || '-',
    desc: normalizeText(pkg.description)
  })
}

// node_modules：顶层包 + @scope/xxx 作用域包
const buildDeps = []
const addDep = (pkg) => {
  if (pkg && pkg.name) buildDeps.push({ name: pkg.name, version: pkg.version || '-' })
}
const nodeModulesDir = path.join(ROOT, 'node_modules')
for (const name of listDirs(nodeModulesDir)) {
  if (name.startsWith('@')) {
    for (const sub of listDirs(path.join(nodeModulesDir, name))) {
      addDep(readJson(path.join(nodeModulesDir, name, sub, 'package.json')))
    }
  } else {
    addDep(readJson(path.join(nodeModulesDir, name, 'package.json')))
  }
}
buildDeps.sort((a, b) => a.name.localeCompare(b.name))

const uniLines = uniModules
  .map(
    (item) =>
      `  { id: ${literal(item.id)}, name: ${literal(item.name)}, version: ${literal(item.version)}, desc: ${literal(item.desc)} }`
  )
  .join(',\n')

const depLines = buildDeps
  .map((item) => `  { name: ${literal(item.name)}, version: ${literal(item.version)} }`)
  .join(',\n')

const content = `// 依赖清单：由 utils/sync-deps.js 自动生成，请勿手动修改
// 依赖安装或升级后，在项目根目录执行：node utils/sync-deps.js
export const UNI_MODULES = [
${uniLines}
]

export const BUILD_DEPS = [
${depLines}
]
`

fs.writeFileSync(TARGET, content, 'utf8')
console.log(
  `已生成 ${path.relative(ROOT, TARGET)}：uni_modules ${uniModules.length} 个，npm 依赖 ${buildDeps.length} 个`
)
