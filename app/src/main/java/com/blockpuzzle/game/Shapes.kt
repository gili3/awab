package com.blockpuzzle.game

const val N = 8
const val COLORS = 8

class Cell(val y: Int, val x: Int)

class PieceShape(val cells: List<Cell>, val h: Int, val w: Int) {
    val size: Int get() = cells.size
}

class Piece(val shape: PieceShape, val color: Int)

object Shapes {
    private const val DEF =
        "X,XX,XXX,XXXX,XXXXX,X/X,X/X/X,X/X/X/X,X/X/X/X/X,XX/XX,XXX/XXX/XXX,X./XX,.X/XX,XX/X.,XX/.X," +
            "X./X./XX,.X/.X/XX,XX/X./X.,XX/.X/.X,XXX/.X.,.X./XXX,X./XX/X.,.X/XX/.X,XX./.XX,.XX/XX.," +
            ".X/XX/X.,X./XX/.X,X./X./X./XX,.X/.X/.X/XX,XXXX/X...,XXXX/...X,XXX/.X./.X.,.X./.X./XXX," +
            ".X./XXX/.X.,XX./.X./.XX,X../X../XXX,..X/..X/XXX,XXX/X../X..,XXX/..X/..X"

    val all: List<PieceShape> = DEF.split(",").map { parse(it) }

    private fun parse(s: String): PieceShape {
        val rows = s.split("/")
        val cells = ArrayList<Cell>()
        rows.forEachIndexed { y, row ->
            row.forEachIndexed { x, ch -> if (ch == 'X') cells.add(Cell(y, x)) }
        }
        return PieceShape(cells, rows.size, rows[0].length)
    }
}
