/*
 * Draws the 96-square three-player board from a game state, using the same
 * round geometry as the desktop window: RegionalBoardGeometry.java computes
 * the cells there, and this file uses the same constants and formulas so the
 * page shows the same board. Three regions of 8 files x 4 ranks meet at the
 * centre of a circle. Knows nothing about the network and nothing about the
 * rules: the squares it marks as legal are handed to it (story #32).
 */
(function (root) {
    'use strict';

    var FILES = 8;
    var RANKS = 4;
    var REGIONS = 3;
    // The piece pictures are the desktop theme images, copied into the page so the
    // browser can load them: joChess-1.0.1-sources/jchess/theme/default/images.
    // The desktop gives the black player the black set and every other player the
    // white set (Piece.setImage), so the page does the same.
    var PIECE_IMAGE_DIR = 'theme/default/images/';
    var TITLES = { KING: 'King', QUEEN: 'Queen', ROOK: 'Rook', BISHOP: 'Bishop', KNIGHT: 'Knight', PAWN: 'Pawn' };
    var NAMES = ['White', 'Black', 'Neutral'];
    var SVG_NS = 'http://www.w3.org/2000/svg';

    // Same constants as RegionalBoardGeometry.java, in units of the surround
    // circle's radius. Region 0 (White) faces down, the others follow clockwise.
    var SIN_120 = Math.sqrt(3) / 2;
    var SEAM_LENGTH = 0.54;
    var BACK_EDGE = 0.74;
    var BACK_HALF_WIDTH = 0.59;
    // How far outside a region's edge its coordinate labels sit. The file letters
    // hug the board so they stay clear of the player name that sits outside them.
    var FILE_GAP = 0.024;
    var RANK_GAP = 0.06;
    // The player name sits outside the coordinate labels, far enough that the two
    // never touch: the letters stop at BACK_EDGE + FILE_GAP + half a letter.
    var NAME_RADIUS = 0.9;
    // The name follows the arc of the board: straight at the bottom region and
    // tilted on the other two, so it stays clear of the coordinate labels below it.
    var NAME_ANGLE = [0, -60, 60];
    var FILE_LETTERS = ['a', 'b', 'c', 'd', 'e', 'f', 'g', 'h'];

    function rotate(region, x, y) {
        var sine = region === 1 ? SIN_120 : -SIN_120;
        return region === 0 ? { x: x, y: y }
            : { x: -0.5 * x - sine * y, y: sine * x - 0.5 * y };
    }

    function interpolate(a, b, fraction) {
        return { x: a.x + (b.x - a.x) * fraction, y: a.y + (b.y - a.y) * fraction };
    }

    // Cell corners, region outlines and label anchors, computed once.
    // Same construction as RegionalBoardGeometry: seams from the centre, a
    // straight back edge per region, and straight lines between them.
    function geometry() {
        var half = FILES / 2;
        var seams = [];
        var region, step, file, rank;
        for (region = 0; region < REGIONS; region++) {
            var tip = rotate(region, SIN_120 * SEAM_LENGTH, SEAM_LENGTH / 2);
            var seam = [{ x: 0, y: 0 }];
            for (step = 1; step <= half; step++) {
                seam.push(interpolate({ x: 0, y: 0 }, tip, step / half));
            }
            seams.push(seam);
        }
        var cells = [];
        var outlines = [];
        var labels = [];
        for (region = 0; region < REGIONS; region++) {
            var left = seams[(region + 1) % REGIONS];
            var right = seams[region];
            var grid = [];
            for (file = 0; file <= FILES; file++) {
                var back = rotate(region, BACK_HALF_WIDTH * (2.0 * file / FILES - 1), BACK_EDGE);
                var front = file < half ? left[half - file] : right[file - half];
                var column = [];
                for (rank = 0; rank <= RANKS; rank++) {
                    column.push(rank === RANKS ? front : interpolate(back, front, rank / RANKS));
                }
                grid.push(column);
            }
            outlines.push([grid[0][0], grid[FILES][0], right[half], right[0], left[half]]);
            labels.push(rotate(region, 0, NAME_RADIUS));
            for (file = 0; file < FILES; file++) {
                for (rank = 0; rank < RANKS; rank++) {
                    cells.push({
                        region: region, file: file, rank: rank,
                        corners: [grid[file][rank], grid[file + 1][rank], grid[file + 1][rank + 1], grid[file][rank + 1]],
                        center: null, clearance: 0
                    });
                }
            }
        }
        cells.forEach(function (cell) {
            var cx = 0, cy = 0;
            cell.corners.forEach(function (p) { cx += p.x / 4; cy += p.y / 4; });
            cell.center = { x: cx, y: cy };
            var nearest = Infinity;
            for (var i = 0; i < 4; i++) {
                var a = cell.corners[i];
                var b = cell.corners[(i + 1) % 4];
                var dx = b.x - a.x;
                var dy = b.y - a.y;
                var distance = Math.abs(dx * (cy - a.y) - dy * (cx - a.x)) / Math.hypot(dx, dy);
                nearest = Math.min(nearest, distance);
            }
            cell.clearance = nearest;
        });
        // Coordinate labels: the file letters along the back edge of each region and
        // the rank numbers along its left edge, both just outside the cells, on the
        // beige surround, so a label never covers a piece.
        var coords = [];
        var backLeft = { x: -BACK_HALF_WIDTH, y: BACK_EDGE };
        var leftTip = rotate(1, SIN_120 * SEAM_LENGTH, SEAM_LENGTH / 2);
        var along = { x: leftTip.x - backLeft.x, y: leftTip.y - backLeft.y };
        var length = Math.hypot(along.x, along.y);
        var outward = { x: along.y / length, y: -along.x / length };
        for (region = 0; region < REGIONS; region++) {
            var fileAnchors = [];
            for (file = 0; file < FILES; file++) {
                var across = BACK_HALF_WIDTH * (2.0 * (file + 0.5) / FILES - 1);
                fileAnchors.push(rotate(region, across, BACK_EDGE + FILE_GAP));
            }
            var rankAnchors = [];
            for (rank = 0; rank < RANKS; rank++) {
                var edge = interpolate(backLeft, leftTip, (rank + 0.5) / RANKS);
                rankAnchors.push(rotate(region, edge.x + outward.x * RANK_GAP, edge.y + outward.y * RANK_GAP));
            }
            coords.push({ files: fileAnchors, ranks: rankAnchors });
        }
        return { cells: cells, outlines: outlines, labels: labels, coords: coords };
    }

    var CACHED = null;
    function boardGeometry() {
        if (!CACHED) {
            CACHED = geometry();
        }
        return CACHED;
    }

    function points(corners) {
        return corners.map(function (p) { return p.x.toFixed(4) + ',' + p.y.toFixed(4); }).join(' ');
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

    function el(doc, name, attributes) {
        var node = doc.createElementNS(SVG_NS, name);
        Object.keys(attributes || {}).forEach(function (key) {
            node.setAttribute(key, attributes[key]);
        });
        return node;
    }

    // The letter of a file and the number of a rank, as a player says them out loud:
    // the outer rank of a region is rank 1, the files run a to h.
    function fileLetter(file) {
        return FILE_LETTERS[file];
    }

    function rankLabel(rank) {
        return String(rank + 1);
    }

    function coordinate(doc, anchor, text) {
        var node = el(doc, 'text', {
            'class': 'coord', x: anchor.x, y: anchor.y, 'font-size': 0.038
        });
        node.textContent = text;
        return node;
    }

    function render(container, state, selected, onCellClick, size, marks) {
        var doc = container.ownerDocument;
        var marked = marks || [];
        var geo = boardGeometry();
        var checked = (state.check || []).map(function (player) { return kingCell(state, player); });
        container.innerHTML = '';
        container.style.width = size + 'px';
        container.style.height = size + 'px';
        var svg = el(doc, 'svg', { viewBox: '-1.03 -1.03 2.06 2.06', width: size, height: size });
        svg.appendChild(el(doc, 'circle', { 'class': 'surround', cx: 0, cy: 0, r: 1 }));
        svg.appendChild(el(doc, 'circle', { 'class': 'rim', cx: 0, cy: 0, r: 0.976 }));
        geo.outlines.forEach(function (outline) {
            svg.appendChild(el(doc, 'polygon', { 'class': 'region-base', points: points(outline) }));
        });
        geo.cells.forEach(function (cell) {
            var square = el(doc, 'polygon', {
                'class': 'cell ' + ((cell.file + cell.rank) % 2 === 0 ? 'light' : 'dark'),
                points: points(cell.corners),
                'data-region': cell.region,
                'data-file': cell.file,
                'data-rank': cell.rank,
                tabindex: 0,
                role: 'button'
            });
            var piece = state.cells[cell.region + ',' + cell.file + ',' + cell.rank];
            square.setAttribute('aria-label', PIECE_LABEL(piece, cell));
            square.addEventListener('click', onCellClick.bind(null, cell));
            square.addEventListener('keydown', function (event) {
                if (event.key === 'Enter' || event.key === ' ') {
                    event.preventDefault();
                    onCellClick(cell);
                }
            });
            svg.appendChild(square);
            if (marked.some(function (mark) { return sameCell(mark, cell); })) {
                svg.appendChild(el(doc, 'polygon', { 'class': 'overlay legal', points: points(cell.corners) }));
                svg.appendChild(el(doc, 'circle', {
                    'class': 'mark-dot', cx: cell.center.x, cy: cell.center.y, r: (cell.clearance * 0.3).toFixed(4)
                }));
            }
            if (sameCell(cell, selected)) {
                svg.appendChild(el(doc, 'polygon', { 'class': 'overlay selected', points: points(cell.corners) }));
            }
            if (checked.some(function (k) { return sameCell(k, cell); })) {
                svg.appendChild(el(doc, 'polygon', { 'class': 'overlay in-check', points: points(cell.corners) }));
            }
            if (piece) {
                var group = el(doc, 'g', { 'class': 'piece player-' + piece.player });
                group.appendChild(el(doc, 'circle', {
                    cx: cell.center.x, cy: cell.center.y, r: (cell.clearance * 0.85).toFixed(4)
                }));
                // Same size as the desktop: clearance * 1.8 around the cell centre.
                var picture = (cell.clearance * 1.8).toFixed(4);
                group.appendChild(el(doc, 'image', {
                    href: pieceImage(piece),
                    x: (cell.center.x - cell.clearance * 0.9).toFixed(4),
                    y: (cell.center.y - cell.clearance * 0.9).toFixed(4),
                    width: picture,
                    height: picture
                }));
                svg.appendChild(group);
            }
        });
        geo.labels.forEach(function (anchor, region) {
            var label = el(doc, 'text', {
                'class': 'region-name', x: anchor.x, y: anchor.y, 'font-size': 0.055
            });
            if (NAME_ANGLE[region]) {
                label.setAttribute('transform', 'rotate(' + NAME_ANGLE[region] + ' ' + anchor.x + ' ' + anchor.y + ')');
            }
            label.textContent = NAMES[region];
            svg.appendChild(label);
        });
        geo.coords.forEach(function (region) {
            region.files.forEach(function (anchor, file) {
                svg.appendChild(coordinate(doc, anchor, fileLetter(file)));
            });
            region.ranks.forEach(function (anchor, rank) {
                svg.appendChild(coordinate(doc, anchor, rankLabel(rank)));
            });
        });
        container.appendChild(svg);
    }

    // Path of the desktop theme image for a piece: King-W.png for white and
    // neutral, King-B.png for black, as on the desktop board.
    function pieceImage(piece) {
        return PIECE_IMAGE_DIR + TITLES[piece.type] + (piece.player === 1 ? '-B' : '-W') + '.png';
    }

    function PIECE_LABEL(piece, cell) {
        var where = 'region ' + cell.region + ', file ' + cell.file + ', rank ' + cell.rank;
        if (!piece) {
            return 'empty square, ' + where;
        }
        return NAMES[piece.player].toLowerCase() + ' ' + piece.type.toLowerCase() + ', ' + where;
    }

    var board = { FILES: FILES, RANKS: RANKS, REGIONS: REGIONS, geometry: boardGeometry, render: render, kingCell: kingCell, sameCell: sameCell, pieceImage: pieceImage, fileLetter: fileLetter, rankLabel: rankLabel };
    if (typeof module !== 'undefined' && module.exports) {
        module.exports = board;
    } else {
        root.GalahadBoard = board;
    }
})(typeof self !== 'undefined' ? self : this);
