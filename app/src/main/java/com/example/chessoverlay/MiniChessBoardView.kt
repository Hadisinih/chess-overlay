package com.example.chessoverlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.MotionEvent
import android.view.View
import kotlin.math.min

class MiniChessBoardView(context: Context) : View(context) {

    private val lightSquarePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#E2E8F0")
        style = Paint.Style.FILL
    }

    private val darkSquarePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#475569")
        style = Paint.Style.FILL
    }

    private val selectedSquarePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#8838BDF8")
        style = Paint.Style.FILL
    }

    private val piecePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0F172A")
        textAlign = Paint.Align.CENTER
    }

    // board[row][col], row 0 = baris atas (8), row 7 = baris bawah (1)
    private val board: Array<Array<String>> = Array(8) { Array(8) { "" } }
    private var selectedRow: Int? = null
    private var selectedCol: Int? = null

    private var boardLeft = 0f
    private var boardTop = 0f
    private var squareSize = 0f

    init {
        resetBoard()
    }

    fun resetBoard() {
        val initialSetup = arrayOf(
            arrayOf("♜", "♞", "♝", "♛", "♚", "♝", "♞", "♜"),
            arrayOf("♟", "♟", "♟", "♟", "♟", "♟", "♟", "♟"),
            arrayOf("", "", "", "", "", "", "", ""),
            arrayOf("", "", "", "", "", "", "", ""),
            arrayOf("", "", "", "", "", "", "", ""),
            arrayOf("", "", "", "", "", "", "", ""),
            arrayOf("♙", "♙", "♙", "♙", "♙", "♙", "♙", "♙"),
            arrayOf("♖", "♘", "♗", "♕", "♔", "♗", "♘", "♖")
        )
        for (r in 0 until 8) {
            for (c in 0 until 8) {
                board[r][c] = initialSetup[r][c]
            }
        }
        selectedRow = null
        selectedCol = null
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width <= 0 || height <= 0) return

        val availableSize = min(width, height).toFloat()
        squareSize = availableSize / 8f
        boardLeft = (width - availableSize) / 2f
        boardTop = (height - availableSize) / 2f

        piecePaint.textSize = squareSize * 0.72f
        val textOffset = (piecePaint.descent() + piecePaint.ascent()) / 2f

        for (row in 0 until 8) {
            for (col in 0 until 8) {
                val left = boardLeft + col * squareSize
                val top = boardTop + row * squareSize
                val right = left + squareSize
                val bottom = top + squareSize

                val isLight = (row + col) % 2 == 0
                canvas.drawRect(left, top, right, bottom, if (isLight) lightSquarePaint else darkSquarePaint)

                if (selectedRow == row && selectedCol == col) {
                    canvas.drawRect(left, top, right, bottom, selectedSquarePaint)
                }

                val piece = board[row][col]
                if (piece.isNotEmpty()) {
                    val centerX = left + squareSize / 2f
                    val centerY = top + squareSize / 2f - textOffset
                    canvas.drawText(piece, centerX, centerY, piecePaint)
                }
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action != MotionEvent.ACTION_DOWN) return false
        if (squareSize <= 0f) return false

        val col = ((event.x - boardLeft) / squareSize).toInt()
        val row = ((event.y - boardTop) / squareSize).toInt()

        if (row !in 0..7 || col !in 0..7) {
            selectedRow = null
            selectedCol = null
            invalidate()
            return true
        }

        val currentSelRow = selectedRow
        val currentSelCol = selectedCol

        if (currentSelRow == null || currentSelCol == null) {
            if (board[row][col].isNotEmpty()) {
                selectedRow = row
                selectedCol = col
                invalidate()
            }
        } else {
            if (currentSelRow == row && currentSelCol == col) {
                selectedRow = null
                selectedCol = null
            } else {
                board[row][col] = board[currentSelRow][currentSelCol]
                board[currentSelRow][currentSelCol] = ""
                selectedRow = null
                selectedCol = null
            }
            invalidate()
        }
        return true
    }
}
