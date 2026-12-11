/*
 * Wires the page together: starts a game, shows the board, sends moves,
 * shows whose turn it is, the result, and the reason for a rejected move.
 * Also saves the game to a file and loads it back (story #18), and marks the
 * squares the selected piece may move to, as the service lists them (story #32),
 * and lists the moves played under the board (story #19).
 */
(function (root) {
    'use strict';

    var BOARD_SIZE = 680;

    function playerLabel(player) {
        return player === null || player === undefined ? '?' : 'Player ' + (player + 1) + ' (' + root.GalahadApi.PLAYER_NAMES[player] + ')';
    }

    // The squares the selected piece may go to, taken from the move list the
    // service returned for the player to move. No rule lives in this file: a square
    // is marked because the service listed it, and for no other reason.
    function marksFor(legal, cell) {
        var targets = [];
        if (!cell || !Array.isArray(legal)) {
            return targets;
        }
        legal.forEach(function (move) {
            if (!move || !move.from || !move.to) {
                return;
            }
            if (move.from.region === cell.region && move.from.file === cell.file && move.from.rank === cell.rank) {
                targets.push({ region: move.to.region, file: move.to.file, rank: move.to.rank });
            }
        });
        return targets;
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
        var historyElement = doc.getElementById('move-history');
        var newGameButton = doc.getElementById('new-game');
        var saveGameButton = doc.getElementById('save-game');
        var loadGameButton = doc.getElementById('load-game');
        var loadFileInput = doc.getElementById('load-file');
        var gameId = null;
        var state = null;
        var selected = null;
        var busy = false;
        var starter = null;
        var moves = [];
        // The squares the selected piece may move to, and whether the service
        // actually answered for the current selection. Without an answer the page
        // behaves as it did before: any square can be tried and the service decides.
        var marks = [];
        var marksKnown = false;
        var marksAsked = 0;

        function say(text, isError) {
            messageElement.textContent = text || '';
            messageElement.className = isError ? 'message error' : 'message';
        }

        function draw() {
            statusElement.textContent = state ? describeStatus(state) : 'No game yet.';
            if (state) {
                root.GalahadBoard.render(boardElement, state, selected, onCellClick, BOARD_SIZE, marks);
            }
        }

        function pieceAt(cell) {
            return state.cells[cell.region + ',' + cell.file + ',' + cell.rank];
        }

        function isMarked(cell) {
            return marks.some(function (mark) { return root.GalahadBoard.sameCell(mark, cell); });
        }

        function forgetMarks() {
            marks = [];
            marksKnown = false;
            marksAsked++;
        }

        // Asks for the legal moves of the selected piece and marks them. An answer
        // that arrives after the selection changed is thrown away, and a call that
        // fails leaves the board exactly as it was, with no message for the player.
        function askMarks() {
            var wanted = selected;
            var ticket = ++marksAsked;
            marks = [];
            marksKnown = false;
            if (!wanted || !gameId || !client.legalMoves) {
                return;
            }
            client.legalMoves(gameId).then(function (legal) {
                if (ticket !== marksAsked) {
                    return;
                }
                marks = marksFor(legal, wanted);
                marksKnown = true;
                draw();
            }, function () {
                if (ticket !== marksAsked) {
                    return;
                }
                forgetMarks();
                draw();
            });
        }

        function select(cell) {
            selected = cell;
            if (cell) {
                askMarks();
            } else {
                forgetMarks();
            }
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
                    select(cell);
                    say('');
                }
                draw();
                return;
            }
            if (root.GalahadBoard.sameCell(selected, cell)) {
                select(null);
                say('');
                draw();
                return;
            }
            if (piece && piece.player === state.turn) {
                select(cell);
                say('');
                draw();
                return;
            }
            // With a move list in hand only a marked square plays. Any other square
            // just drops the selection, so a wrong guess never comes back as a
            // rejected move.
            if (marksKnown && !isMarked(cell)) {
                select(null);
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
                select(null);
                moves.push({ from: from, to: to });
                say('Move played.');
            }, function (error) {
                select(null);
                say('Move rejected: ' + error.message, true);
            }).then(function () {
                busy = false;
                draw();
                drawHistory();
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
                select(null);
                starter = fresh.turn;
                moves = [];
                say('New game started. Players move clockwise.');
            }, function (error) {
                say(error.message, true);
            }).then(function () {
                busy = false;
                draw();
                drawHistory();
            });
        }

        // Writes the moves so far and the position they lead to into a JSON file
        // the player can keep, so the same game can be picked up later.
        function saveGame() {
            if (!state) {
                say('There is no game to save yet.', true);
                return;
            }
            var file;
            try {
                file = root.GalahadSave.build(state, moves, starter);
            } catch (error) {
                say(error.message, true);
                return;
            }
            var name = root.GalahadSave.fileName(file);
            var blob = new root.Blob([root.GalahadSave.toText(file)], { type: 'application/json' });
            var url = root.URL.createObjectURL(blob);
            var link = doc.createElement('a');
            link.href = url;
            link.download = name;
            doc.body.appendChild(link);
            link.click();
            doc.body.removeChild(link);
            root.setTimeout(function () { root.URL.revokeObjectURL(url); }, 1000);
            say('Saved ' + moves.length + (moves.length === 1 ? ' move' : ' moves') + ' to ' + name + '.');
        }

        // Reads the file the player picked, replays its moves through the service
        // and only then puts the new game on the board, so a file that does not
        // work leaves the game that is already there untouched.
        function onFileChosen() {
            var file = loadFileInput && loadFileInput.files ? loadFileInput.files[0] : null;
            if (!file) {
                return;
            }
            busy = true;
            say('Reading ' + file.name + '...');
            var reader = new root.FileReader();
            reader.onerror = function () {
                busy = false;
                say('Could not read ' + file.name + '.', true);
            };
            reader.onload = function () {
                var loaded;
                try {
                    loaded = root.GalahadSave.parse(String(reader.result));
                } catch (error) {
                    busy = false;
                    say('Could not load that game: ' + error.message, true);
                    return;
                }
                say('Replaying ' + loaded.moveCount + (loaded.moveCount === 1 ? ' move' : ' moves') + ' from ' + file.name + '...');
                root.GalahadSave.replay(client, loaded).then(function (game) {
                    gameId = game.id;
                    state = game.state;
                    starter = loaded.starter;
                    moves = game.moves.slice();
                    select(null);
                    say('Loaded ' + file.name + ': ' + moves.length + (moves.length === 1 ? ' move' : ' moves') + ' replayed.');
                }, function (error) {
                    say('Could not load that game: ' + error.message, true);
                }).then(function () {
                    busy = false;
                    draw();
                    drawHistory();
                });
            };
            reader.readAsText(file);
        }

        // Keeps the move list under the board in step with the moves played, so a
        // loaded game shows that game's moves and a new game starts from none.
        function drawHistory() {
            root.GalahadHistory.render(historyElement, moves, starter);
        }

        function loadGame() {
            if (!loadFileInput) {
                say('This page has no file picker.', true);
                return;
            }
            loadFileInput.value = '';
            loadFileInput.click();
        }

        newGameButton.addEventListener('click', newGame);
        if (saveGameButton) {
            saveGameButton.addEventListener('click', saveGame);
        }
        if (loadGameButton) {
            loadGameButton.addEventListener('click', loadGame);
        }
        if (loadFileInput) {
            loadFileInput.addEventListener('change', onFileChosen);
        }
        draw();
        newGame();
        return { newGame: newGame, saveGame: saveGame, loadGame: loadGame };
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

    var app = { describeStatus: describeStatus, playerLabel: playerLabel, marksFor: marksFor, start: start, boot: boot };
    if (typeof module !== 'undefined' && module.exports) {
        module.exports = app;
    } else {
        root.GalahadApp = app;
        root.document.addEventListener('DOMContentLoaded', boot);
    }
})(typeof self !== 'undefined' ? self : this);

