/*
#    This program is free software: you can redistribute it and/or modify
#    it under the terms of the GNU General Public License as published by
#    the Free Software Foundation, either version 3 of the License, or
#    (at your option) any later version.
#
#    This program is distributed in the hope that it will be useful,
#    but WITHOUT ANY WARRANTY; without even the implied warranty of
#    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
#    GNU General Public License for more details.
#
#    You should have received a copy of the GNU General Public License
#    along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

/*
 * Author: Mateusz Sławomir Lach ( matlak, msl )
 */
package jchess;

import jchess.Moves.castling;

class Move
{

    private final Square from;
    private final Square to;
    private final Piece movedPiece;
    private final Piece takenPiece;
    private final Piece promotedTo;
    private final Square enPassantCapture;
    private final castling castlingMove;
    private final boolean wasPawnTwoFieldsMove;
    final boolean pieceHadMoved;
    final boolean legacyRegionalRules;

    Move(Square from, Square to, castling castlingMove, Square enPassantCapture, Piece promotedPiece,
            boolean legacyRegionalRules)
    {
        this.from = new Square(from);
        this.to = to == null ? null : new Square(to);
        this.movedPiece = from.piece;
        this.takenPiece = to == null ? null : (enPassantCapture == null ? to : enPassantCapture).piece;
        this.enPassantCapture = enPassantCapture;
        this.castlingMove = castlingMove;
        this.promotedTo = promotedPiece;
        this.legacyRegionalRules = legacyRegionalRules;
        this.wasPawnTwoFieldsMove = to != null && movedPiece instanceof Pawn && promotedPiece == null
                && from.getRegion() == to.getRegion() && from.pozX == to.pozX
                && Math.abs(to.pozY - from.pozY) == 2;
        this.pieceHadMoved = movedPiece instanceof King && ((King) movedPiece).wasMotion
                || movedPiece instanceof Rook && ((Rook) movedPiece).wasMotion;
    }

    static Move stalemate(Square kingSquare, boolean legacyRegionalRules)
    {
        return new Move(kingSquare, null, castling.none, null, null, legacyRegionalRules);
    }

    boolean isStalemate()
    {
        return to == null;
    }

    public Square getFrom()
    {
        return this.from;
    }

    public Square getTo()
    {
        return this.to;
    }

    public Piece getMovedPiece()
    {
        return this.movedPiece;
    }

    public Piece getTakenPiece()
    {
        return this.takenPiece;
    }

    public boolean wasEnPassant()
    {
        return enPassantCapture != null;
    }

    Square getEnPassantCapture()
    {
        return enPassantCapture;
    }

    public boolean wasPawnTwoFieldsMove()
    {
        return this.wasPawnTwoFieldsMove;
    }

    public castling getCastlingMove()
    {
        return this.castlingMove;
    }

    public Piece getPromotedPiece()
    {
        return this.promotedTo;
    }
}
