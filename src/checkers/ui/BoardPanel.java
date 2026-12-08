package checkers.ui;

import checkers.model.Board;
import checkers.model.GameState;
import checkers.model.Move;
import checkers.model.MoveList;
import checkers.logic.MoveGenerator;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Панель отрисовки доски 10x10.
 * Клик мышью выбирает шашку и делает ход.
 * Клавиатура: R — новая партия (обрабатывается в MainFrame).
 */
public class BoardPanel extends JPanel {

    public interface Listener {
        void onMoveRequested(Move move);
    }

    private static final int CELL = 56; // пикселей на клетку
    private static final int MARGIN = 20;

    private GameState state;
    private Listener listener;

    private int selected = -1;             // индекс выбранной клетки
    private MoveList legalMoves = new MoveList();

    public BoardPanel(GameState state) {
        this.state = state;
        this.legalMoves = MoveGenerator.generate(state);   // инициализация ходов
        
        setPreferredSize(new Dimension(Board.SIZE * CELL + MARGIN * 2,
                                       Board.SIZE * CELL + MARGIN * 2));
        setBackground(new Color(30, 30, 30));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                handleClick(e.getX(), e.getY());
            }
        });
    }

    public void setListener(Listener l) { this.listener = l; }

    public void setState(GameState s) {
        this.state = s;
        this.selected = -1;
        this.legalMoves = MoveGenerator.generate(s);
        repaint();
    }

    private void handleClick(int mx, int my) {
        int col = (mx - MARGIN) / CELL;
        int row = (my - MARGIN) / CELL;
        if (!Board.inBounds(row, col)) return;

        int idx = Board.index(row, col);
        byte piece = state.board().get(idx);

        // Если уже выбрана шашка — попробовать сделать ход
        if (selected != -1) {
            Move found = findMove(selected, idx);
            if (found != null && listener != null) {
                listener.onMoveRequested(found);
                return;
            }
            // Клик по своей шашке — перевыбор
            if (piece != Board.EMPTY && isOwn(piece)) {
                selected = idx;
                repaint();
                return;
            }
            selected = -1;
            repaint();
            return;
        }

        // Ничего не выбрано — выбрать свою шашку
        if (piece != Board.EMPTY && isOwn(piece)) {
            selected = idx;
            repaint();
        }
    }

    private boolean isOwn(byte piece) {
        return state.whiteToMove() ? Board.isWhite(piece) : Board.isBlack(piece);
    }

    private Move findMove(int from, int to) {
        for (int i = 0; i < legalMoves.size(); i++) {
            Move m = legalMoves.get(i);
            if (m.from == from && m.to == to) return m;
        }
        return null;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                            RenderingHints.VALUE_ANTIALIAS_ON);

        Board b = state.board();

        // Клетки
        for (int row = 0; row < Board.SIZE; row++) {
            for (int col = 0; col < Board.SIZE; col++) {
                int x = MARGIN + col * CELL;
                int y = MARGIN + row * CELL;
                boolean playable = Board.isPlayable(row, col);
                g2.setColor(playable ? new Color(222, 184, 135) : new Color(245, 222, 179));
                g2.fillRect(x, y, CELL, CELL);
                g2.setColor(new Color(80, 60, 30));
                g2.drawRect(x, y, CELL, CELL);
            }
        }

        // Подсветка выбранной шашки и возможных ходов
        if (selected != -1) {
            int sx = MARGIN + Board.colOf(selected) * CELL;
            int sy = MARGIN + Board.rowOf(selected) * CELL;
            g2.setColor(new Color(0, 180, 0, 120));
            g2.fillRect(sx, sy, CELL, CELL);

            for (int i = 0; i < legalMoves.size(); i++) {
                Move m = legalMoves.get(i);
                if (m.from != selected) continue;
                int tx = MARGIN + Board.colOf(m.to) * CELL;
                int ty = MARGIN + Board.rowOf(m.to) * CELL;
                g2.setColor(new Color(0, 120, 255, 90));
                g2.fillRect(tx, ty, CELL, CELL);
            }
        }

        // Шашки
        for (int row = 0; row < Board.SIZE; row++) {
            for (int col = 0; col < Board.SIZE; col++) {
                byte p = b.get(row, col);
                if (p == Board.EMPTY) continue;
                int cx = MARGIN + col * CELL + CELL / 2;
                int cy = MARGIN + row * CELL + CELL / 2;
                int r  = CELL / 2 - 4;
                drawPiece(g2, cx, cy, r, p);
            }
        }
    }

    private void drawPiece(Graphics2D g2, int cx, int cy, int r, byte piece) {
        boolean white = Board.isWhite(piece);
        boolean king  = Board.isKing(piece);

        g2.setColor(white ? new Color(240, 240, 240) : new Color(40, 40, 40));
        g2.fillOval(cx - r, cy - r, r * 2, r * 2);
        g2.setColor(new Color(20, 20, 20));
        g2.setStroke(new BasicStroke(2f));
        g2.drawOval(cx - r, cy - r, r * 2, r * 2);

        if (king) {
            g2.setColor(white ? new Color(180, 140, 0) : new Color(220, 180, 40));
            int kr = r / 2;
            g2.fillOval(cx - kr, cy - kr, kr * 2, kr * 2);
        }
    }
}