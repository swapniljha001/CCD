/*
 * Talks to the game service (story #15, branch 15_MS_S5_backend_game_service).
 *
 *   POST /games            -> 201 { id }
 *   GET  /games/{id}       -> { turn, status, winner, cells: [96 cells] }
 *   GET  /games/{id}/moves -> { moves: [ { from: {region,file,rank}, to: {region,file,rank} } ] }
 *                             every legal move of the player to move, empty when the game is over
 *   POST /games/{id}/moves -> body { fromRegion, fromFile, fromRank, toRegion, toFile, toRank }
 *                             200 = new state, 400 = { error: "reason" }
 *
 * A cell is { region, file, rank, piece, owner }: piece is a name such as "Rook" (or null),
 * owner is the player colour (white, black, neutral). Region, file and rank are the engine
 * coordinates (region 0-2, file 0-7, rank 0-3). The reader below also accepts
 * piece: { type, player } so a small change in the service does not break the page.
 * The service has no promotion field, so the page sends none.
 */
(function (root) {
    'use strict';

    var PLAYER_NAMES = ['White', 'Black', 'Neutral'];
    var CELL_COUNT = 96;

    function ApiError(message, status) {
        this.name = 'ApiError';
        this.message = message;
        this.status = status;
    }
    ApiError.prototype = Object.create(Error.prototype);

    function toPlayer(value) {
        if (value === null || value === undefined) {
            return null;
        }
        if (typeof value === 'number') {
            return value;
        }
        var text = String(value).toLowerCase();
        var byName = PLAYER_NAMES.map(function (n) { return n.toLowerCase(); }).indexOf(text);
        if (byName >= 0) {
            return byName;
        }
        var number = parseInt(text, 10);
        return isNaN(number) ? null : number;
    }

    function toType(value) {
        if (value && typeof value === 'object') {
            value = value.type || value.name;
        }
        return String(value).toUpperCase();
    }

    function cellKey(region, file, rank) {
        return region + ',' + file + ',' + rank;
    }

    // One square of a move, as numbers, so the page never has to care whether the
    // service sent numbers or strings.
    function square(value) {
        return { region: Number(value.region), file: Number(value.file), rank: Number(value.rank) };
    }

    // The answer of GET /games/{id}/moves. Anything that is not a list of moves
    // reads as no moves at all: a page that gets no list keeps playing as before.
    function normalizeMoves(raw) {
        var list = raw && raw.moves;
        if (!Array.isArray(list)) {
            return [];
        }
        var moves = [];
        list.forEach(function (move) {
            if (!move || !move.from || !move.to) {
                return;
            }
            var from = square(move.from);
            var to = square(move.to);
            if (isNaN(from.region) || isNaN(from.file) || isNaN(from.rank) ||
                isNaN(to.region) || isNaN(to.file) || isNaN(to.rank)) {
                return;
            }
            moves.push({ from: from, to: to });
        });
        return moves;
    }

    function normalizeState(raw) {
        if (!raw || !Array.isArray(raw.cells)) {
            throw new ApiError('The game service sent no board (cells are missing).');
        }
        if (raw.cells.length !== CELL_COUNT) {
            throw new ApiError('Expected ' + CELL_COUNT + ' cells but got ' + raw.cells.length + '.');
        }
        var cells = {};
        raw.cells.forEach(function (cell) {
            var piece = null;
            if (cell.piece) {
                var owner = cell.piece.player !== undefined ? cell.piece.player
                    : (cell.piece.owner !== undefined ? cell.piece.owner : (cell.owner !== undefined ? cell.owner : cell.player));
                piece = { type: toType(cell.piece), player: toPlayer(owner) };
            }
            cells[cellKey(cell.region, cell.file, cell.rank)] = piece;
        });
        var winner = toPlayer(raw.winner);
        var status = String(raw.status || 'running').toLowerCase();
        var check = (raw.check || raw.inCheck || []);
        if (!Array.isArray(check)) {
            check = [check];
        }
        return {
            id: raw.id,
            turn: toPlayer(raw.turn),
            status: status,
            winner: winner,
            over: winner !== null || status === 'over' || status === 'finished',
            check: check.map(toPlayer),
            cells: cells
        };
    }

    function reasonFrom(text) {
        try {
            var body = JSON.parse(text);
            return body.reason || body.error || body.message || text;
        } catch (e) {
            return text;
        }
    }

    function createClient(baseUrl, fetchImpl) {
        var base = (baseUrl || '').replace(/\/$/, '');
        var doFetch = fetchImpl || function () { return root.fetch.apply(root, arguments); };

        function call(method, path, body) {
            var options = { method: method, headers: {} };
            if (body !== undefined) {
                options.headers['Content-Type'] = 'application/json';
                options.body = JSON.stringify(body);
            }
            return doFetch(base + path, options).then(function (response) {
                return response.text().then(function (text) {
                    if (!response.ok) {
                        throw new ApiError(reasonFrom(text) || ('Request failed (' + response.status + ')'), response.status);
                    }
                    return text ? JSON.parse(text) : {};
                });
            }, function () {
                throw new ApiError('Cannot reach the game service at ' + (base || 'this server') + '.');
            });
        }

        return {
            newGame: function () {
                return call('POST', '/games').then(function (created) { return created.id; });
            },
            getState: function (id) {
                return call('GET', '/games/' + encodeURIComponent(id)).then(function (raw) {
                    raw.id = raw.id !== undefined ? raw.id : id;
                    return normalizeState(raw);
                });
            },
            move: function (id, from, to) {
                var body = {
                    fromRegion: from.region, fromFile: from.file, fromRank: from.rank,
                    toRegion: to.region, toFile: to.file, toRank: to.rank
                };
                return call('POST', '/games/' + encodeURIComponent(id) + '/moves', body);
            },
            legalMoves: function (id) {
                return call('GET', '/games/' + encodeURIComponent(id) + '/moves').then(normalizeMoves);
            }
        };
    }

    var api = {
        PLAYER_NAMES: PLAYER_NAMES,
        CELL_COUNT: CELL_COUNT,
        ApiError: ApiError,
        cellKey: cellKey,
        normalizeState: normalizeState,
        normalizeMoves: normalizeMoves,
        createClient: createClient
    };
    if (typeof module !== 'undefined' && module.exports) {
        module.exports = api;
    } else {
        root.GalahadApi = api;
    }
})(typeof self !== 'undefined' ? self : this);
