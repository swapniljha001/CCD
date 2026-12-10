/*
 * Draws the 96-square three-player board from a game state.
 * Three blocks of 8 files x 4 ranks, one per player, turned 120 degrees around
 * the centre. Rank 3 of every block touches the centre, rank 0 is the home rank.
 * Knows nothing about the network.
 */
(function (root) {
    'use strict';

    var FILES = 8;
    var RANKS = 4;
    var REGIONS = 3;
    var GLYPHS = { KING: '\u265A', QUEEN: '\u265B', ROOK: '\u265C', BISHOP: '\u265D', KNIGHT: '\u265E', PAWN: '\u265F' };

    // Position of every block, for squares of the given size in pixels.
    function layout(size) {
        var width = FILES * size;
        var height = RANKS * size;
        var inner = width / (2 * Math.sqrt(3));
        var distance = inner + height / 2;
        var blocks = [];
        var minX = Infinity, minY = Infinity, maxX = -Infinity, maxY = -Infinity;
        for (var region = 0; region < REGIONS; region++) {
            var angle = 120 * region;
            var radians = angle * Math.PI / 180;
            var cx = -Math.sin(radians) * distance;
            var cy = Math.cos(radians) * distance;
            [[-1, -1], [1, -1], [1, 1], [-1, 1]].forEach(function (corner) {
                var dx = corner[0] * width / 2;
                var dy = corner[1] * height / 2;
                var x = cx + dx * Math.cos(radians) - dy * Math.sin(radians);
                var y = cy + dx * Math.sin(radians) + dy * Math.cos(radians);
                minX = Math.min(minX, x); maxX = Math.max(maxX, x);
                minY = Math.min(minY, y); maxY = Math.max(maxY, y);
            });
            blocks.push({ region: region, angle: angle, cx: cx, cy: cy });
        }
        var pad = size / 2;
        blocks.forEach(function (block) {
            block.left = block.cx - minX + pad - width / 2;
            block.top = block.cy - minY + pad - height / 2;
        });
        return { width: maxX - minX + 2 * pad, height: maxY - minY + 2 * pad, blockWidth: width, blockHeight: height, blocks: blocks };
    }

    function sameCell(a, b) {
        return !!a && !!b && a.region === b.region && a.file === b.file && a.rank === b.rank;
    }

    function kingCell(state, player) {
        for (var region = 0; region < REGIONS; region++) {
            for (var file = 0; file < FILES; file++) {
                for (var rank = 0; rank < RANKS; rank++) {
                    var piece = state.cells[region + ',' + file + ',' + rank];
                    if (piece && piece.type === 'KING' && piece.player === player) {
                        return { region: region, file: file, rank: rank };
                    }
                }
            }
        }
        return null;
    }

    function render(container, state, selected, onCellClick, size) {
        var doc = container.ownerDocument;
        var geometry = layout(size);
        var checked = (state.check || []).map(function (player) { return kingCell(state, player); });
        container.innerHTML = '';
        container.style.width = geometry.width + 'px';
        container.style.height = geometry.height + 'px';
        geometry.blocks.forEach(function (block) {
            var element = doc.createElement('div');
            element.className = 'region region-' + block.region;
            element.style.width = geometry.blockWidth + 'px';
            element.style.height = geometry.blockHeight + 'px';
            element.style.left = block.left + 'px';
            element.style.top = block.top + 'px';
            element.style.transform = 'rotate(' + block.angle + 'deg)';
            for (var rank = RANKS - 1; rank >= 0; rank--) {
                for (var file = 0; file < FILES; file++) {
                    var cell = { region: block.region, file: file, rank: rank };
                    var square = doc.createElement('button');
                    square.type = 'button';
                    square.className = 'square ' + ((file + rank) % 2 === 0 ? 'dark' : 'light');
                    square.style.width = size + 'px';
                    square.style.height = size + 'px';
                    square.style.left = (file * size) + 'px';
                    square.style.top = ((RANKS - 1 - rank) * size) + 'px';
                    square.setAttribute('data-region', cell.region);
                    square.setAttribute('data-file', cell.file);
                    square.setAttribute('data-rank', cell.rank);
                    if (sameCell(cell, selected)) {
                        square.className += ' selected';
                    }
                    if (checked.some(function (k) { return sameCell(k, cell); })) {
                        square.className += ' in-check';
                    }
                    var piece = state.cells[block.region + ',' + file + ',' + rank];
                    if (piece) {
                        var glyph = doc.createElement('span');
                        glyph.className = 'piece player-' + piece.player;
                        glyph.textContent = GLYPHS[piece.type] || '?';
                        glyph.style.fontSize = Math.round(size * 0.8) + 'px';
                        glyph.style.transform = 'rotate(' + (-block.angle) + 'deg)';
                        square.setAttribute('aria-label', PIECE_LABEL(piece));
                        square.appendChild(glyph);
                    }
                    square.addEventListener('click', onCellClick.bind(null, cell));
                    element.appendChild(square);
                }
            }
            container.appendChild(element);
        });
    }

    function PIECE_LABEL(piece) {
        var names = ['white', 'black', 'neutral'];
        return names[piece.player] + ' ' + piece.type.toLowerCase();
    }

    var board = { FILES: FILES, RANKS: RANKS, REGIONS: REGIONS, layout: layout, render: render, kingCell: kingCell, sameCell: sameCell };
    if (typeof module !== 'undefined' && module.exports) {
        module.exports = board;
    } else {
        root.GalahadBoard = board;
    }
})(typeof self !== 'undefined' ? self : this);
