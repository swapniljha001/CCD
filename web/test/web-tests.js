// Run with: node web/test/web-tests.js   (no packages needed)
'use strict';
const assert = require('assert');
const api = require('../js/api.js');
const board = require('../js/board.js');
const mock = require('../js/mock-api.js');

let passed = 0;
async function test(name, fn) {
    try { await fn(); passed++; console.log('ok   ' + name); }
    catch (e) { console.log('FAIL ' + name + '\n     ' + e.message); process.exitCode = 1; }
}

function rawState(extra) {
    const cells = [];
    for (let region = 0; region < 3; region++)
        for (let file = 0; file < 8; file++)
            for (let rank = 0; rank < 4; rank++)
                cells.push({ region, file, rank, piece: rank === 1 ? { type: 'pawn', player: region } : null });
    return Object.assign({ id: 'g1', turn: 2, status: 'running', winner: null, cells }, extra);
}

(async () => {
    await test('normalizeState reads 96 cells, turn and pieces', () => {
        const s = api.normalizeState(rawState());
        assert.strictEqual(Object.keys(s.cells).length, 96);
        assert.strictEqual(s.turn, 2);
        assert.deepStrictEqual(s.cells['1,3,1'], { type: 'PAWN', player: 1 });
        assert.strictEqual(s.cells['1,3,0'], null);
        assert.strictEqual(s.over, false);
    });
    await test('normalizeState accepts player names and a winner', () => {
        const s = api.normalizeState(rawState({ turn: 'black', winner: 'white', status: 'over' }));
        assert.strictEqual(s.turn, 1);
        assert.strictEqual(s.winner, 0);
        assert.strictEqual(s.over, true);
    });
    await test('normalizeState rejects a board that is not 96 cells', () => {
        const raw = rawState(); raw.cells.pop();
        assert.throws(() => api.normalizeState(raw), /96/);
    });
    await test('client: illegal move (HTTP 400) surfaces the reason', async () => {
        const fake = () => Promise.resolve({ ok: false, status: 400, text: () => Promise.resolve('{"reason":"King would be in check"}') });
        await assert.rejects(api.createClient('http://x', fake).move('1', {}, {}), /King would be in check/);
    });
    await test('client: sends from and to as JSON (no promotion field) to /games/{id}/moves', async () => {
        let seen;
        const fake = (url, options) => { seen = { url, options }; return Promise.resolve({ ok: true, status: 200, text: () => Promise.resolve('{}') }); };
        await api.createClient('http://x/', fake).move('7', { region: 0, file: 1, rank: 1 }, { region: 0, file: 1, rank: 2 });
        assert.strictEqual(seen.url, 'http://x/games/7/moves');
        assert.strictEqual(seen.options.method, 'POST');
        assert.deepStrictEqual(JSON.parse(seen.options.body), { fromRegion: 0, fromFile: 1, fromRank: 1, toRegion: 0, toFile: 1, toRank: 2 });
    });
    await test('normalizeState reads the real service shape (piece name + owner colour)', () => {
        const raw = rawState({ turn: 'white', status: 'playing' });
        raw.cells = raw.cells.map(c => ({ region: c.region, file: c.file, rank: c.rank, piece: c.piece ? 'Pawn' : null, owner: c.piece ? ['white', 'black', 'neutral'][c.region] : null }));
        const s = api.normalizeState(raw);
        assert.deepStrictEqual(s.cells['2,0,1'], { type: 'PAWN', player: 2 });
        assert.strictEqual(s.turn, 0);
        assert.strictEqual(s.over, false);
    });
    await test('client: the service error key is shown as the reason', async () => {
        const fake = () => Promise.resolve({ ok: false, status: 400, text: () => Promise.resolve('{"error":"This piece cannot move there"}') });
        await assert.rejects(api.createClient('http://x', fake).move('1', {}, {}), /cannot move there/);
    });
    await test('client: network failure gives a readable message', async () => {
        const fake = () => Promise.reject(new TypeError('Failed to fetch'));
        await assert.rejects(api.createClient('http://x', fake).newGame(), /Cannot reach the game service/);
    });
    await test('layout: three blocks, rank 3 edges form a triangle, nothing off screen', () => {
        const l = board.layout(50);
        assert.strictEqual(l.blocks.length, 3);
        l.blocks.forEach(b => { assert.ok(b.left > -1 && b.top > -1); });
        assert.ok(l.width > 0 && l.height > 0);
        // blocks 120 degrees apart
        assert.deepStrictEqual(l.blocks.map(b => b.angle), [0, 120, 240]);
    });
    await test('mock: turn order is clockwise and wrong-turn move is rejected with a reason', async () => {
        const m = mock.createMock(() => 0.0); // player 0 starts
        const id = await m.newGame();
        await assert.rejects(m.move(id, { region: 1, file: 0, rank: 1 }, { region: 1, file: 0, rank: 2 }), /not that player/);
        await m.move(id, { region: 0, file: 0, rank: 1 }, { region: 0, file: 0, rank: 2 });
        assert.strictEqual((await m.getState(id)).turn, 1);
        await m.move(id, { region: 1, file: 0, rank: 1 }, { region: 1, file: 0, rank: 2 });
        assert.strictEqual((await m.getState(id)).turn, 2);
    });
    console.log(passed + ' passed');
})();
