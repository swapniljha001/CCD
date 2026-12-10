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
    await test('geometry: 96 cells and 3 outlines, everything inside the surround circle', () => {
        const g = board.geometry();
        assert.strictEqual(g.cells.length, 96);
        assert.strictEqual(g.outlines.length, 3);
        assert.strictEqual(g.labels.length, 3);
        for (let region = 0; region < 3; region++)
            assert.strictEqual(g.cells.filter(c => c.region === region).length, 32);
        g.cells.forEach(c => c.corners.forEach(p => assert.ok(Math.hypot(p.x, p.y) < 1)));
        [3, 4].forEach(file => assert.ok(g.cells.some(c => c.file === file && c.rank === 3 &&
            c.corners.some(p => Math.hypot(p.x, p.y) < 1e-9))));
    });
    await test('geometry: same numbers as RegionalBoardGeometry.java (region 0 faces down)', () => {
        const g = board.geometry();
        const close = (p, x, y) => { assert.ok(Math.abs(p.x - x) < 1e-9 && Math.abs(p.y - y) < 1e-9); };
        close(g.outlines[0][0], -0.59, 0.74);
        close(g.outlines[0][1], 0.59, 0.74);
        close(g.outlines[0][2], Math.sqrt(3) / 2 * 0.54, 0.27);
        close(g.outlines[0][3], 0, 0);
        close(g.labels[0], 0, 0.865);
        close(g.outlines[1][0], -0.5 * -0.59 - Math.sqrt(3) / 2 * 0.74, Math.sqrt(3) / 2 * -0.59 - 0.5 * 0.74);
    });
    await test('piece images: desktop theme pictures, black set only for the black player', () => {
        assert.strictEqual(board.pieceImage({ type: 'KING', player: 0 }), 'theme/default/images/King-W.png');
        assert.strictEqual(board.pieceImage({ type: 'KING', player: 2 }), 'theme/default/images/King-W.png');
        assert.strictEqual(board.pieceImage({ type: 'KING', player: 1 }), 'theme/default/images/King-B.png');
        ['KING', 'QUEEN', 'ROOK', 'BISHOP', 'KNIGHT', 'PAWN'].forEach(t => {
            ['-W', '-B'].forEach(side => {
                const file = require('path').join(__dirname, '..', board.pieceImage({ type: t, player: side === '-B' ? 1 : 0 }));
                assert.ok(require('fs').existsSync(file), 'missing ' + file);
            });
        });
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

