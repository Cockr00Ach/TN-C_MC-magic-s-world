// Lossless WebP playback stream. Pillow only decodes the original RGBA frames.
// XOR consecutive frames so the JAR compressor can skip unchanged pixels.
const fs = require('node:fs')
const frames = require('node:child_process').execFileSync('python', ['-c', `
from PIL import Image, ImageSequence
import sys
im = Image.open('art/origin.webp')
assert im.size == (1280, 720) and im.n_frames == 30
for frame in ImageSequence.Iterator(im):
    sys.stdout.buffer.write(frame.convert('RGBA').tobytes())
    assert frame.info['duration'] == 100
`], {maxBuffer: 120000000})
const size = 1280 * 720 * 4
if (frames.length !== 30 * size) throw Error('Incomplete WebP')
for (let i = frames.length - 1; i >= size; --i) frames[i] ^= frames[i-size]
fs.mkdirSync('build/frames', {recursive:true})
fs.writeFileSync('build/frames/origin.bin', require('node:zlib').deflateSync(frames,{level:4}))
