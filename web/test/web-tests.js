// Run with: node web/test/web-tests.js   (no packages needed)
'use strict';
const assert = require('assert');
const api = require('../js/api.js');
const board = require('../js/board.js');
const app = require('../js/app.js');
const mock = require('../js/mock-api.js');
const history = require('../js/history.js');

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
        // The name sits at 0.9, not the desktop's 0.865, so the coordinate labels fit between
        // the cells and the name without touching it. The cells themselves are unchanged.
        close(g.labels[0], 0, 0.9);
        close(g.outlines[1][0], -0.5 * -0.59 - Math.sqrt(3) / 2 * 0.74, Math.sqrt(3) / 2 * -0.59 - 0.5 * 0.74);
    });
    await test('geometry: coordinate labels for every region sit outside the cells', () => {
        const g = board.geometry();
        assert.strictEqual(g.coords.length, 3);
        const inside = (p, corners) => {
            let hit = false;
            for (let i = 0, j = corners.length - 1; i < corners.length; j = i++) {
                const a = corners[i], b = corners[j];
                if ((a.y > p.y) !== (b.y > p.y) && p.x < (b.x - a.x) * (p.y - a.y) / (b.y - a.y) + a.x) hit = !hit;
            }
            return hit;
        };
        g.coords.forEach((region, index) => {
            assert.strictEqual(region.files.length, 8);
            assert.strictEqual(region.ranks.length, 4);
            region.files.concat(region.ranks).forEach(p => {
                assert.ok(Math.hypot(p.x, p.y) < 0.976, 'label outside the rim: ' + p.x + ',' + p.y);
                const onCell = g.cells.some(c => inside(p, c.corners));
                assert.ok(!onCell, 'region ' + index + ' label ' + p.x.toFixed(3) + ',' + p.y.toFixed(3) + ' covers a cell');
            });
        });
        assert.deepStrictEqual(g.coords[0].files.map((p, i) => board.fileLetter(i)), ['a', 'b', 'c', 'd', 'e', 'f', 'g', 'h']);
        assert.deepStrictEqual(g.coords[0].ranks.map((p, i) => board.rankLabel(i)), ['1', '2', '3', '4']);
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
    const save = require('../js/save.js');

    const PAWN = (region, file, rank) => ({ region, file, rank });
    async function playedGame(rng) {
        const m = mock.createMock(rng || (() => 0.0));
        const id = await m.newGame();
        const moves = [
            { from: PAWN(0, 0, 1), to: PAWN(0, 0, 2) },
            { from: PAWN(1, 0, 1), to: PAWN(1, 0, 2) },
            { from: PAWN(2, 0, 1), to: PAWN(2, 0, 2) },
            { from: PAWN(0, 1, 1), to: PAWN(0, 1, 2) }
        ];
        for (const move of moves) {
            await m.move(id, move.from, move.to);
        }
        const state = await m.getState(id);
        return { client: m, id, moves, state };
    }

    await test('history: every move is listed in order with its player and both squares', () => {
        const moves = [
            { from: { region: 0, file: 0, rank: 1 }, to: { region: 0, file: 0, rank: 2 } },
            { from: { region: 1, file: 2, rank: 1 }, to: { region: 1, file: 2, rank: 3 } },
            { from: { region: 2, file: 7, rank: 1 }, to: { region: 2, file: 7, rank: 2 } }
        ];
        const list = history.entries(moves, 0);
        assert.strictEqual(list.length, 3);
        assert.deepStrictEqual(list.map(e => e.number), [1, 2, 3]);
        assert.deepStrictEqual(list.map(e => e.player), [0, 1, 2]);
        assert.strictEqual(list[0].text, 'Player 1 (White): region 0, file 0, rank 1 to region 0, file 0, rank 2');
        assert.strictEqual(list[2].text, 'Player 3 (Neutral): region 2, file 7, rank 1 to region 2, file 7, rank 2');
        assert.deepStrictEqual(history.entries(moves, 1).map(e => e.player), [1, 2, 0]);
        assert.deepStrictEqual(history.entries(moves, 2).map(e => e.player), [2, 0, 1]);
    });
    await test('history: a loaded game shows its own moves, not an empty list', async () => {
        const game = await playedGame();
        const played = history.entries(game.moves, 0);
        const loaded = save.parse(save.toText(save.build(game.state, game.moves, 0)));
        const replayed = await save.replay(game.client, loaded);
        const shown = history.entries(replayed.moves, loaded.starter);
        assert.strictEqual(shown.length, 4);
        assert.deepStrictEqual(shown.map(e => e.text), played.map(e => e.text));
        assert.strictEqual(shown[3].text, 'Player 1 (White): region 0, file 1, rank 1 to region 0, file 1, rank 2');
    });
    await test('history: a new game starts empty and a broken move is skipped', () => {
        assert.deepStrictEqual(history.entries([], 0), []);
        assert.deepStrictEqual(history.entries(null, 0), []);
        assert.deepStrictEqual(history.entries([{ from: null, to: null }], 0), []);
        assert.deepStrictEqual(history.entries([{ from: { region: 0, file: 0, rank: 1 }, to: {} }], 0), []);
    });
    await test('save: a played game round-trips through the file format', async () => {
        const game = await playedGame();
        const file = save.build(game.state, game.moves, 0, '2026-12-10T21:00:00.000Z');
        const text = save.toText(file);
        assert.strictEqual(file.format, 'galahad-page-save');
        assert.strictEqual(file.version, 1);
        assert.strictEqual(file.moveCount, 4);
        assert.strictEqual(file.gameId, game.id);
        const loaded = save.parse(text);
        assert.strictEqual(loaded.starter, 0);
        assert.strictEqual(loaded.moveCount, 4);
        assert.deepStrictEqual(loaded.moves, game.moves);
        assert.strictEqual(loaded.position, save.fingerprint(game.state));
        assert.ok(text.indexOf('\n  "moves"') > 0, 'the file is indented JSON');
    });
    await test('save: the file name carries the game and the moment', () => {
        const file = save.build({ id: '7', cells: {}, turn: 0, over: false, winner: null }, [], 0, '2026-12-10T21:00:00.000Z');
        assert.strictEqual(save.fileName(file), 'three-player-chess-7-2026-12-10T21-00-00-000Z.json');
    });
    await test('save: build refuses to save before there is a game', () => {
        assert.throws(() => save.build(null, [], 0), /no game to save/);
        assert.throws(() => save.build({ id: '1', cells: {} }, [], null), /which player started/);
    });
    await test('save: parse rejects text that is not JSON', () => {
        assert.throws(() => save.parse('this is not a save'), /not valid JSON/);
    });
    await test('save: parse rejects a file from another program', () => {
        assert.throws(() => save.parse('{"format":"something-else","version":1}'), /not a saved game from this page/);
    });
    await test('save: parse rejects an edited move count', async () => {
        const game = await playedGame();
        const raw = JSON.parse(save.toText(save.build(game.state, game.moves, 0)));
        raw.moveCount = 9;
        assert.throws(() => save.parse(JSON.stringify(raw)), /says 9 moves but lists 4/);
    });
    await test('save: parse rejects a move that is off the board', async () => {
        const game = await playedGame();
        const raw = JSON.parse(save.toText(save.build(game.state, game.moves, 0)));
        raw.moves[2].to.file = 9;
        assert.throws(() => save.parse(JSON.stringify(raw)), /Move 3 in this save is not a square/);
    });
    await test('save: replay rebuilds the same position through the service', async () => {
        const game = await playedGame();
        const loaded = save.parse(save.toText(save.build(game.state, game.moves, 0)));
        const replayed = await save.replay(game.client, loaded);
        assert.strictEqual(save.fingerprint(replayed.state), loaded.position);
        assert.strictEqual(replayed.state.turn, game.state.turn);
        assert.strictEqual(replayed.moves.length, 4);
        assert.notStrictEqual(replayed.id, game.id, 'a load plays the moves into a fresh game');
    });
    await test('save: replay refuses moves that do not lead to the recorded position', async () => {
        const game = await playedGame();
        const loaded = save.parse(save.toText(save.build(game.state, game.moves, 0)));
        loaded.position = 'x#' + loaded.position.split('#')[1];
        await assert.rejects(save.replay(game.client, loaded), /do not lead to the position it records/);
    });
    await test('save: replay reports the move number when the service rejects a saved move', async () => {
        const game = await playedGame();
        const loaded = save.parse(save.toText(save.build(game.state, game.moves, 0)));
        loaded.moves[1] = { from: PAWN(2, 7, 3), to: PAWN(2, 7, 2) };
        await assert.rejects(save.replay(game.client, loaded), /Move 2 in this save was rejected/);
    });
    await test('save: replay gives up when the service never starts with the saved player', async () => {
        const game = await playedGame();
        const loaded = save.parse(save.toText(save.build(game.state, game.moves, 0)));
        loaded.starter = 1;
        await assert.rejects(save.replay(game.client, loaded, 3), /kept starting the game with another player/);
    });
    await test('client: the legal moves come from GET /games/{id}/moves', async () => {
        let seen;
        const body = JSON.stringify({ moves: [{ from: { region: 0, file: 1, rank: 1 }, to: { region: 0, file: 1, rank: 2 } }] });
        const fake = (url, options) => { seen = { url, options }; return Promise.resolve({ ok: true, status: 200, text: () => Promise.resolve(body) }); };
        const moves = await api.createClient('http://x/', fake).legalMoves('7');
        assert.strictEqual(seen.url, 'http://x/games/7/moves');
        assert.strictEqual(seen.options.method, 'GET');
        assert.deepStrictEqual(moves, [{ from: { region: 0, file: 1, rank: 1 }, to: { region: 0, file: 1, rank: 2 } }]);
    });
    await test('client: a missing or malformed move list reads as no moves', async () => {
        const missing = () => Promise.resolve({ ok: true, status: 200, text: () => Promise.resolve('{}') });
        const broken = () => Promise.resolve({ ok: true, status: 200, text: () => Promise.resolve('{"moves":[{"from":{"region":0,"file":1,"rank":1}}]}') });
        assert.deepStrictEqual(await api.createClient('http://x/', missing).legalMoves('1'), []);
        assert.deepStrictEqual(await api.createClient('http://x/', broken).legalMoves('1'), []);
    });
    await test('app: marksFor keeps only the moves that start on the selected square', () => {
        const legal = [
            { from: { region: 0, file: 1, rank: 1 }, to: { region: 0, file: 1, rank: 2 } },
            { from: { region: 0, file: 1, rank: 1 }, to: { region: 0, file: 1, rank: 3 } },
            { from: { region: 2, file: 0, rank: 0 }, to: { region: 2, file: 0, rank: 1 } }
        ];
        assert.deepStrictEqual(app.marksFor(legal, { region: 0, file: 1, rank: 1 }),
            [{ region: 0, file: 1, rank: 2 }, { region: 0, file: 1, rank: 3 }]);
        assert.deepStrictEqual(app.marksFor(legal, { region: 1, file: 0, rank: 0 }), []);
        assert.deepStrictEqual(app.marksFor(null, { region: 0, file: 1, rank: 1 }), []);
        assert.deepStrictEqual(app.marksFor([{ from: null, to: null }], { region: 0, file: 1, rank: 1 }), []);
    });
    console.log(passed + ' passed');
})();

