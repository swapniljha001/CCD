/*
 * A stand-in for the game service so the page can be tried without story #15.
 * It enforces turn order and "own piece, real square, not onto your own piece".
 * It does NOT know chess rules. Use it with index.html?mock=1 only.
 */
(function (root) {
    'use strict';

    var BACK_RANK = ['ROOK', 'KNIGHT', 'BISHOP', 'QUEEN', 'KING', 'BISHOP', 'KNIGHT', 'ROOK'];

    function ApiError(message, status) {
        var error = new Error(message);
        error.name = 'ApiError';
        error.status = status;
        return error;
    }

    function api() {
        return typeof require === 'function' ? require('./api.js') : root.GalahadApi;
    }

    function createMock(random) {
        var rng = random || Math.random;
        var games = {};
        var nextId = 1;

        function snapshot(game) {
            var cells = [];
            for (var region = 0; region < 3; region++) {
                for (var file = 0; file < 8; file++) {
                    for (var rank = 0; rank < 4; rank++) {
                        cells.push({ region: region, file: file, rank: rank, piece: game.board[region + ',' + file + ',' + rank] || null });
                    }
                }
            }
            return { id: game.id, turn: game.turn, status: 'running', winner: null, cells: cells };
        }

        return {
            newGame: function () {
                var game = { id: String(nextId++), turn: Math.floor(rng() * 3), board: {} };
                for (var region = 0; region < 3; region++) {
                    for (var file = 0; file < 8; file++) {
                        game.board[region + ',' + file + ',0'] = { type: BACK_RANK[file], player: region };
                        game.board[region + ',' + file + ',1'] = { type: 'PAWN', player: region };
                    }
                }
                games[game.id] = game;
                return Promise.resolve(game.id);
            },
            getState: function (id) {
                var game = games[id];
                return game ? Promise.resolve(api().normalizeState(snapshot(game))) : Promise.reject(ApiError('Unknown game ' + id, 404));
            },
            move: function (id, from, to) {
                var game = games[id];
                if (!game) {
                    return Promise.reject(ApiError('Unknown game ' + id, 404));
                }
                var fromKey = from.region + ',' + from.file + ',' + from.rank;
                var toKey = to.region + ',' + to.file + ',' + to.rank;
                var piece = game.board[fromKey];
                var target = game.board[toKey];
                var reason = null;
                if (!piece) {
                    reason = 'There is no piece on the start square.';
                } else if (piece.player !== game.turn) {
                    reason = 'It is not that player\'s turn.';
                } else if (fromKey === toKey) {
                    reason = 'The piece must move to a different square.';
                } else if (target && target.player === piece.player) {
                    reason = 'You cannot capture your own piece.';
                }
                if (reason) {
                    return Promise.reject(ApiError(reason, 400));
                }
                game.board[toKey] = piece;
                delete game.board[fromKey];
                game.turn = (game.turn + 1) % 3;
                return Promise.resolve(snapshot(game));
            }
        };
    }

    var mock = { createMock: createMock };
    if (typeof module !== 'undefined' && module.exports) {
        module.exports = mock;
    } else {
        root.GalahadMock = mock;
    }
})(typeof self !== 'undefined' ? self : this);
