// Usage: node test.mjs <console pipe> <server log> <config.yml>
import fs from 'node:fs'
import mineflayer from 'mineflayer'
import vec3 from 'vec3'

const { Vec3 } = vec3
const [pipe, log, config] = process.argv.slice(2)
const sleep = ms => new Promise(resolve => setTimeout(resolve, ms))
const failures = []

function check (name, ok, detail = '') {
  console.log(`${ok ? 'PASS' : 'FAIL'} ${name}${detail === '' ? '' : ` (${detail})`}`)
  if (!ok) failures.push(name)
}

async function until (condition, ms) {
  for (const end = Date.now() + ms; Date.now() < end; await sleep(100)) if (condition()) return true
  return condition()
}

/** Runs a console command and returns what the server printed after it. */
async function command (text, wait = 400) {
  const start = fs.readFileSync(log, 'utf8').length
  fs.appendFileSync(pipe, text + '\n')
  await sleep(wait)
  return fs.readFileSync(log, 'utf8').slice(start)
}

const list = await command('tyraenchants', 1000)
check('three levels of drill', ['3x3', '4x4', '6x6'].every(size => list.includes(size)))
for (const rule of ['spawn_mobs false', 'random_tick_speed 0', 'advance_time false']) await command('gamerule ' + rule)

const bot = mineflayer.createBot({ host: '127.0.0.1', port: 25565, version: '1.21.11', auth: 'offline', username: 'Miner' })
bot.on('error', error => console.log('bot error', error.message))
bot.on('kicked', reason => console.log('kicked', JSON.stringify(reason).slice(0, 300)))
const bars = []
bot._client.on('action_bar', packet => bars.push(JSON.stringify(packet)))
let spawned = false
bot.once('spawn', () => { spawned = true })
check('player joins', await until(() => spawned, 30000))
if (!spawned) process.exit(1)
await command('gamemode survival Miner')
// mineflayer can't read the enchantments of 1.21.11 items. A second is enough for everything here.
bot.digTime = () => 1000

// The player stands at z 0.5 with the feet at -60 (the ground is grass at -61) and looks south at a wall at z 2.
const BOX = { x: [-8, 8], y: [-60, -50], z: [2, 4] }
async function wall (material = 'stone') {
  await command('tp Miner 0.5 -60 0.5 0 0')
  await command(`fill -8 -60 2 8 -50 4 ${material}`)
  await command('kill @e[type=!player]')
  await sleep(500)
}

function missing (name = 'stone') {
  const result = []
  for (let x = BOX.x[0]; x <= BOX.x[1]; x++) {
    for (let y = BOX.y[0]; y <= BOX.y[1]; y++) {
      for (let z = BOX.z[0]; z <= BOX.z[1]; z++) {
        if (bot.blockAt(new Vec3(x, y, z))?.name !== name) result.push([x, y, z])
      }
    }
  }
  return result
}

async function hold (enchantments, damage = 0) {
  await command('kill @e[type=item]') // or the drops of the last test get into the hand first
  await command('clear Miner')
  await command(`give Miner diamond_pickaxe[enchantments={${enchantments}},damage=${damage}]`)
  await until(() => bot.inventory.items().length === 1, 3000)
  await sleep(300)
}

async function dig (x, y, z) {
  await bot.lookAt(new Vec3(x + 0.7, y + 0.7, z), true)
  await sleep(150)
  await bot.dig(bot.blockAt(new Vec3(x, y, z)), 'ignore', 'raycast').catch(error => console.log('dig', error.message))
  await sleep(700)
}

const levels = [[1, 3], [2, 4], [3, 6]]
for (const [level, size] of levels) {
  await wall()
  await hold(`"tyraenchants:drill":${level}`)
  await dig(0, -59, 2)
  const gone = missing()
  const heights = gone.map(([, y]) => y)
  check(`drill ${level} mines ${size}x${size}`, gone.length === size * size && gone.every(([, , z]) => z === 2), `${gone.length} blocks`)
  check(`drill ${level} keeps the floor`, Math.min(...heights) === -60 && Math.max(...heights) === -61 + size && bot.blockAt(new Vec3(0, -61, 2)).name === 'grass_block')
  const damage = (await command('data get entity Miner SelectedItem')).match(/"?minecraft:damage"?: (\d+)/)?.[1]
  check(`drill ${level} costs 1 durability`, Number(damage) === 1, `damage ${damage}`)
}

await wall()
await hold('"tyraenchants:drill":3')
bot.setControlState('sneak', true)
await sleep(500)
await dig(0, -59, 2)
bot.setControlState('sneak', false)
await sleep(300)
check('sneaking mines one block', missing().length === 1, `${missing().length} blocks`)

await wall()
for (const [x, block] of [[-1, 'furnace'], [1, 'obsidian'], [-2, 'spawner'], [2, 'dirt']]) await command(`setblock ${x} -58 2 ${block}`)
await sleep(300)
await dig(0, -59, 2)
check('obsidian breaks', bot.blockAt(new Vec3(1, -58, 2)).name === 'air')
check('furnace, spawner and dirt stay', ['furnace', 'spawner', 'dirt'].every((name, i) => bot.blockAt(new Vec3([-1, -2, 2][i], -58, 2)).name === name) &&
  missing().length === 36, `${missing().length} blocks changed`)

// The other way around: durability per block, and hard blocks stay
const defaults = fs.readFileSync(config, 'utf8')
fs.writeFileSync(config, defaults.replace('area-costs-one-block: true', 'area-costs-one-block: false').replace('break-harder-blocks: true', 'break-harder-blocks: false'))
await command('tyraenchants reload')
await wall()
await command('setblock 1 -59 2 obsidian')
await hold('"tyraenchants:drill":1')
await dig(0, -59, 2)
const single = (await command('data get entity Miner SelectedItem')).match(/"?minecraft:damage"?: (\d+)/)?.[1]
check('config: obsidian stays, durability per block', bot.blockAt(new Vec3(1, -59, 2)).name === 'obsidian' && Number(single) === 8, `damage ${single}`)

await wall()
await hold('"tyraenchants:drill":3', 1551) // 10 uses left of 1561
await dig(0, -59, 2)
const worn = (await command('data get entity Miner SelectedItem')).split('\n')[0]
check('the area never breaks the pickaxe', missing().length === 9 && /diamond_pickaxe/.test(worn) && /damage"?: 1560/.test(worn), `${missing().length} blocks, ${worn.slice(-160)}`)
fs.writeFileSync(config, defaults)
await command('tyraenchants reload')

// Digging down from a stone floor
await command('fill -8 -61 -8 8 -61 8 stone')
await command('tp Miner 0.5 -60 0.5 0 0')
await hold('"tyraenchants:drill":1')
await sleep(500)
await dig(0, -61, 1)
let hole = 0
for (let x = -8; x <= 8; x++) for (let z = -8; z <= 8; z++) if (bot.blockAt(new Vec3(x, -61, z)).name === 'air') hole++
check('digging down is flat', hole === 9, `${hole} blocks`)
await command('fill -8 -61 -8 8 -61 8 grass_block')

// Haste
await command('tp Miner 0.5 -60 0.5 0 0')
await hold('"tyraenchants:haste":2')
await sleep(500)
console.log((await command('data get entity Miner SelectedItem')).split('\n')[0])
const effect = await command('data get entity Miner active_effects')
check('Haste II while holding', /haste/.test(effect) && /amplifier: 1b/.test(effect), effect.split('\n')[0].slice(-160))
await command('clear Miner')
await sleep(2500)
check('no Haste without the pickaxe', !/haste/.test(await command('data get entity Miner active_effects')))

// XP: 3 to 7 per diamond ore, so 9 ores are 27 to 63 without a boost. This also tests reload.
async function xp (enchantments) {
  await command('experience set Miner 0 levels'); await command('experience set Miner 0 points')
  await wall('diamond_ore')
  await hold(enchantments)
  await dig(0, -59, 2)
  await sleep(500)
  // Summing the orbs is hard from here, so the player collects them.
  await command('execute as @e[type=experience_orb] run tp @s Miner')
  await sleep(6000)
  const level = Number((await command('experience query Miner levels')).match(/has (\d+) experience levels/)?.[1])
  const points = Number((await command('experience query Miner points')).match(/has (\d+) experience points/)?.[1])
  return level * level + 6 * level + points // right up to level 16
}
const normal = await xp('"tyraenchants:drill":1')
check('9 ores give normal XP', normal >= 27 && normal <= 63, `${normal} XP`)
const original = fs.readFileSync(config, 'utf8')
fs.writeFileSync(config, original.replace('[1.5, 2.0, 3.0]', '[1.5, 2.0, 5.0]'))
check('reload works', (await command('tyraenchants reload')).includes('Config reloaded'))
const boosted = await xp('"tyraenchants:drill":1,"tyraenchants:xp_boost":3')
check('XP Boost multiplies it', boosted >= 135 && boosted <= 315, `${boosted} XP`)
fs.writeFileSync(config, original.replace('[3, 4, 6]', '[3, 4, 600]'))
check('a mistake in the config is reported', (await command('tyraenchants reload')).includes('drill.sizes'))
fs.writeFileSync(config, original)
await command('tyraenchants reload')

// Commands
await command('clear Miner')
await command('tyraenchants book drill 3 Miner')
await command('tyraenchants pickaxe Miner')
await until(() => bot.inventory.items().length === 2, 3000)
const items = (await command('data get entity Miner Inventory')).replace(/"/g, '')
check('book and pickaxe', /stored_enchantments: \{tyraenchants:drill: 3\}/.test(items) &&
  /netherite_pickaxe/.test(items) && /tyraenchants:haste: 2/.test(items) && /tyraenchants:xp_boost: 3/.test(items), items.split('\n')[0].slice(0, 400))
await command('op Miner')
await command('clear Miner')
await command('give Miner iron_pickaxe')
await sleep(300)
bot.chat('/tyraenchants add drill 2')
await sleep(700)
check('add', /tyraenchants:drill"?: 2/.test(await command('data get entity Miner SelectedItem')))
bot.setQuickBarSlot(1)
await sleep(300)
bot.setQuickBarSlot(0)
check('shows the area when held', await until(() => bars.some(bar => bar.includes('4x4')), 2000))
bot.chat('/tyraenchants remove drill')
await sleep(700)
check('remove', !/tyraenchants:drill/.test(await command('data get entity Miner SelectedItem')))

bot.quit()
console.log(failures.length === 0 ? 'All passed' : `Failed: ${failures.join(', ')}`)
process.exit(failures.length === 0 ? 0 : 1)
