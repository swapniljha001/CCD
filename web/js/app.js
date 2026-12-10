/*
 * Wires the page together: starts a game, shows the board, sends moves,
 * shows whose turn it is, the result, and the reason for a rejected move.
 */
(function (root) {
    'use strict';

    var BOARD_SIZE = 680;

    function playerLabel(player) {
        return player === null || player === undefined ? '?' : 'Player ' + (player + 1) + ' (' + root.GalahadApi.PLAYER_NAMES[player] + ')';
    }

    function describeStatus(state) {
        if (state.over) {
            return state.winner === null ? 'Game over.' : 'Game over. ' + playerLabel(state.winner) + ' wins.';
        }
        var text = 'Turn: ' + playerLabel(state.turn);
        if (state.check && state.check.length) {
            text += ' | In check: ' + state.check.map(playerLabel).join(', ');
        }
        return text;
    }

    function start(doc, location, client) {
        var boardElement = doc.getElementById('board');
        var statusElement = doc.getElementById('status');
        var messageElement = doc.getElementById('message');
        var newGameButton = doc.getElementById('new-game');
        var gameId = null;
        var state = null;
        var selected = null;
        var busy = false;
        var starter = null;
        var moves = [];

        function say(text, isError) {
            messageElement.textContent = text || '';
            messageElement.className = isError ? 'message error' : 'message';
        }

        function draw() {
            statusElement.textContent = state ? describeStatus(state) : 'No game yet.';
            if (state) {
                root.GalahadBoard.render(boardElement, state, selected, onCellClick, BOARD_SIZE);
            }
        }

        function pieceAt(cell) {
            return state.cells[cell.region + ',' + cell.file + ',' + cell.rank];
        }

        function onCellClick(cell) {
            if (!state || busy || state.over) {
                return;
            }
            var piece = pieceAt(cell);
            if (!selected) {
                if (!piece) {
                    say('Pick one of your pieces first.', false);
                } else if (piece.player !== state.turn) {
                    say('It is ' + playerLabel(state.turn) + '\'s turn. Pick one of their pieces.', true);
                } else {
                    selected = cell;
                    say('');
                }
                draw();
                return;
            }
            if (root.GalahadBoard.sameCell(selected, cell)) {
                selected = null;
                say('');
                draw();
                return;
            }
            if (piece && piece.player === state.turn) {
                selected = cell;
                say('');
                draw();
                return;
            }
            var from = { region: selected.region, file: selected.file, rank: selected.rank };
            var to = { region: cell.region, file: cell.file, rank: cell.rank };
            busy = true;
            client.move(gameId, from, to).then(function () {
                return client.getState(gameId);
            }).then(function (fresh) {
                state = fresh;
                selected = null;
                moves.push({ from: from, to: to });
                say('Move played.');
            }, function (error) {
                selected = null;
                say('Move rejected: ' + error.message, true);
            }).then(function () {
                busy = false;
                draw();
            });
        }

        function newGame() {
            busy = true;
            say('Starting a new game...');
            client.newGame().then(function (id) {
                gameId = id;
                return client.getState(id);
            }).then(function (fresh) {
                state = fresh;
                selected = null;
                starter = fresh.turn;
                moves = [];
                say('New game started. Players move clockwise.');
            }, function (error) {
                say(error.message, true);
            }).then(function () {
                busy = false;
                draw();
            });
        }

        newGameButton.addEventListener('click', newGame);
        draw();
        newGame();
        return { newGame: newGame };
    }

    function boot() {
        var params = new URLSearchParams(root.location.search);
        var client = params.get('mock')
            ? root.GalahadMock.createMock()
            : root.GalahadApi.createClient(params.get('api') || '');
        if (params.get('mock')) {
            root.document.getElementById('mode').textContent = 'Demo mode: fake service, no real chess rules.';
        }
        start(root.document, root.location, client);
    }

    var app = { describeStatus: describeStatus, playerLabel: playerLabel, start: start, boot: boot };
    if (typeof module !== 'undefined' && module.exports) {
        module.exports = app;
    } else {
        root.GalahadApp = app;
        root.document.addEventListener('DOMContentLoaded', boot);
    }
})(typeof self !== 'undefined' ? self : this);

