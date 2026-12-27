import { mkdirSync, existsSync, statSync } from 'fs'
import { PET_LIST } from '../src/config/pets.js'
import { join, dirname } from 'path'
import { fileURLToPath } from 'url'
import sharp from 'sharp'

const __dirname = dirname(fileURLToPath(import.meta.url))
const petsDir = join(__dirname, '..', 'public', 'pets')
const thumbsDir = join(petsDir, 'thumbs')
const ids = new Set(process.argv.slice(2))
const sprites = PET_LIST.filter(pet => !ids.size || ids.has(pet.id))

mkdirSync(thumbsDir, { recursive: true })

let created = 0
for (const { sprite: spritePath, cols, rows } of sprites) {
  const filename = spritePath.split('/').pop()
  const inputFile = join(petsDir, filename)
  const outputFile = join(thumbsDir, filename.replace(/\.\w+$/, '.webp'))

  if (!existsSync(inputFile)) continue
  if (existsSync(outputFile) && statSync(outputFile).mtimeMs >= statSync(inputFile).mtimeMs) continue

  const meta = await sharp(inputFile).metadata()
  const cellW = Math.round(meta.width / cols)
  const cellH = Math.round(meta.height / rows)

  await sharp(inputFile)
    .extract({ left: 0, top: 0, width: cellW, height: cellH })
    .resize(48, 48, { fit: 'contain', background: 'transparent' })
    .webp({ quality: 80 })
    .toFile(outputFile)

  created++
}

console.log(`Thumbs: ${created} created, ${sprites.length - created} cached, ${sprites.length} total`)
