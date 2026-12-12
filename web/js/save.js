/*
 * Saves the game to a file and loads it back (story #18).
 *
 * The page has no chess rules of its own, so a save file holds the moves that
 * were played and the position they lead to. Loading asks the service for a new
 * game, replays those moves through POST /games/{id}/moves and then checks the
 * result against the recorded position, so a file that has been edited is
 * refused instead of showing a wrong board.
 *
 * The service picks the first player at random and cannot be told which player
 * starts, so loading asks for a game until one starts with the player the save
 * file records. That takes one to three tries in practice.
 */
(function (root) {
    'use strict';

    var FORMAT = 'galahad-page-save';
    var VERSION = 1;
    var STARTER_ATTEMPTS = 40;

    function api() {
        return typeof require === 'function' ? require('./api.js') : root.GalahadApi;
    }

    function SaveError(message) {
        this.name = 'SaveError';
        this.message = message;
    }
    SaveError.prototype = Object.create(Error.prototype);

    function isWhole(value, low, high) {
        return typeof value === 'number' && value === Math.floor(value) && value >= low && value <= high;
    }

    function isSquare(value) {
        return !!value && typeof value === 'object'
            && isWhole(value.region, 0, 2) && isWhole(value.file, 0, 7) && isWhole(value.rank, 0, 3);
    }

    function copySquare(square) {
        return { region: square.region, file: square.file, rank: square.rank };
    }

    // The whole position as one string: 96 cells in board order, then the turn,
    // running or finished, and the winner. Two states with the same string are
    // the same position.
    function fingerprint(state) {
        var key = api().cellKey;
        var parts = [];
        for (var region = 0; region < 3; region++) {
            for (var file = 0; file < 8; file++) {
                for (var rank = 0; rank < 4; rank++) {
                    var piece = state.cells[key(region, file, rank)];
                    parts.push(piece ? piece.type + ':' + piece.player : '.');
                }
            }
        }
        return parts.join('|') + '#' + state.turn + '#' + (state.over ? 'over' : 'playing') + '#' + state.winner;
    }

    function build(state, moves, starter, savedAt) {
        if (!state) {
            throw new SaveError('There is no game to save yet.');
        }
        if (!isWhole(starter, 0, 2)) {
            throw new SaveError('The page does not know which player started.');
        }
        return {
            format: FORMAT,
            version: VERSION,
            savedAt: savedAt || new Date().toISOString(),
            gameId: state.id === undefined ? null : state.id,
            starter: starter,
            moveCount: moves.length,
            moves: moves.map(function (move) {
                return { from: copySquare(move.from), to: copySquare(move.to) };
            }),
            position: fingerprint(state)
        };
    }

    function toText(save) {
        return JSON.stringify(save, null, 2) + '\n';
    }

    function fileName(save) {
        var game = save.gameId === null || save.gameId === undefined ? 'game' : save.gameId;
        var stamp = String(save.savedAt || '').replace(/[:.]/g, '-');
        return 'three-player-chess-' + game + '-' + stamp + '.json';
    }

    function parse(text) {
        var raw;
        try {
            raw = JSON.parse(text);
        } catch (e) {
            throw new SaveError('This file is not a saved game: it is not valid JSON.');
        }
        if (!raw || typeof raw !== 'object') {
            throw new SaveError('This file is not a saved game.');
        }
        if (raw.format !== FORMAT) {
            throw new SaveError('This file is not a saved game from this page.');
        }
        if (!isWhole(raw.version, 1, VERSION)) {
            throw new SaveError('This save was written by another version of the page.');
        }
        if (!isWhole(raw.starter, 0, 2)) {
            throw new SaveError('This save does not say which player started.');
        }
        if (!Array.isArray(raw.moves)) {
            throw new SaveError('This save has no move list.');
        }
        if (raw.moveCount !== raw.moves.length) {
            throw new SaveError('This save says ' + raw.moveCount + ' moves but lists ' + raw.moves.length + '.');
        }
        raw.moves.forEach(function (move, index) {
            if (!move || !isSquare(move.from) || !isSquare(move.to)) {
                throw new SaveError('Move ' + (index + 1) + ' in this save is not a square on the board.');
            }
        });
        if (typeof raw.position !== 'string' || raw.position.indexOf('#') < 0) {
            throw new SaveError('This save does not record the position it ends in.');
        }
        return {
            format: raw.format,
            version: raw.version,
            savedAt: raw.savedAt,
            gameId: raw.gameId,
            starter: raw.starter,
            moveCount: raw.moveCount,
            moves: raw.moves.map(function (move) {
                return { from: copySquare(move.from), to: copySquare(move.to) };
            }),
            position: raw.position
        };
    }

    function replay(client, save, attempts) {
        var left = attempts || STARTER_ATTEMPTS;

        function startMatching() {
            return client.newGame().then(function (id) {
                return client.getState(id).then(function (fresh) {
                    if (fresh.turn === save.starter) {
                        return { id: id, state: fresh };
                    }
                    if (left <= 1) {
                        throw new SaveError('The service kept starting the game with another player. Nothing was loaded, please try again.');
                    }
                    left -= 1;
                    return startMatching();
                });
            });
        }

        return startMatching().then(function (game) {
            var chain = Promise.resolve();
            save.moves.forEach(function (move, index) {
                chain = chain.then(function () {
                    return client.move(game.id, move.from, move.to).then(null, function (error) {
                        throw new SaveError('Move ' + (index + 1) + ' in this save was rejected: ' + error.message);
                    });
                });
            });
            return chain.then(function () {
                return client.getState(game.id);
            }).then(function (state) {
                if (fingerprint(state) !== save.position) {
                    throw new SaveError('The moves in this save do not lead to the position it records.');
                }
                return { id: game.id, state: state, moves: save.moves };
            });
        });
    }

    var save = {
        FORMAT: FORMAT,
        VERSION: VERSION,
        STARTER_ATTEMPTS: STARTER_ATTEMPTS,
        SaveError: SaveError,
        build: build,
        toText: toText,
        fileName: fileName,
        parse: parse,
        fingerprint: fingerprint,
        replay: replay
    };
    if (typeof module !== 'undefined' && module.exports) {
        module.exports = save;
    } else {
        root.GalahadSave = save;
    }
})(typeof self !== 'undefined' ? self : this);
