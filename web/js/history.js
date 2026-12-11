/*
 * Turns the moves the page has played into the list shown under the board
 * (story #19). It knows only the numbers the service sends: the player of a
 * move is worked out from the player who started the game, because the three
 * players take their turns clockwise, which is the rule the service applies.
 * It reads nothing from the board and keeps no rules of its own.
 */
(function (root) {
    'use strict';

    var PLAYER_NAMES = ['White', 'Black', 'Neutral'];
    var PLAYERS = 3;

    function playerOfMove(starter, index) {
        var first = (starter === null || starter === undefined) ? 0 : Number(starter);
        return (first + index) % PLAYERS;
    }

    function square(value) {
        return {
            region: Number(value.region),
            file: Number(value.file),
            rank: Number(value.rank)
        };
    }

    function describe(player, from, to) {
        return 'Player ' + (player + 1) + ' (' + PLAYER_NAMES[player] + '): region ' + from.region +
            ', file ' + from.file + ', rank ' + from.rank + ' to region ' + to.region +
            ', file ' + to.file + ', rank ' + to.rank;
    }

    // One entry per move, in the order the moves were played.
    function entries(moves, starter) {
        var list = [];
        (moves || []).forEach(function (move, index) {
            if (!move || !move.from || !move.to) {
                return;
            }
            var from = square(move.from);
            var to = square(move.to);
            if (isNaN(from.region) || isNaN(from.file) || isNaN(from.rank) ||
                isNaN(to.region) || isNaN(to.file) || isNaN(to.rank)) {
                return;
            }
            var player = playerOfMove(starter, index);
            list.push({
                number: index + 1,
                player: player,
                from: from,
                to: to,
                text: describe(player, from, to)
            });
        });
        return list;
    }

    // Writes the list into the page. An empty game gives an empty list, not a
    // list left over from the game before.
    function render(listElement, moves, starter) {
        var list = entries(moves, starter);
        if (!listElement) {
            return list;
        }
        var doc = listElement.ownerDocument;
        listElement.innerHTML = '';
        list.forEach(function (entry) {
            var item = doc.createElement('li');
            item.textContent = entry.text;
            listElement.appendChild(item);
        });
        return list;
    }

    var history = { entries: entries, render: render, playerOfMove: playerOfMove };
    if (typeof module !== 'undefined' && module.exports) {
        module.exports = history;
    } else {
        root.GalahadHistory = history;
    }
})(typeof self !== 'undefined' ? self : this);
