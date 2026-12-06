const modules = import.meta.glob('../../../assets/icons/svg/*.svg')
const re = /\/([^/]+)\.svg$/

const svgIcons = Object.keys(modules).map(i => {
  return i.match(re)[1]
})

export default svgIcons
