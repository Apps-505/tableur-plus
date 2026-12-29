// Génère les icônes des succès à partir des images de achievements/ (voir README.md).
import { readdirSync, readFileSync, writeFileSync } from 'node:fs'
import { join } from 'node:path'
import svg2vectordrawable from 'svg2vectordrawable'

const source = new URL('achievements/', import.meta.url).pathname
const drawables = new URL('../../shared/src/commonMain/composeResources/drawable/', import.meta.url).pathname

const files = readdirSync(source).filter((file) => file.endsWith('.svg'))
for (const file of files) {
    const xml = await svg2vectordrawable(readFileSync(join(source, file), 'utf8'), { floatPrecision: 2, xmlTag: true })
    writeFileSync(join(drawables, `achievement_${file.replace('.svg', '.xml')}`), xml)
}
console.log(`${files.length} icônes de succès générées`)
