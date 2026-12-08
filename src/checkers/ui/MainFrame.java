package checkers.ui;

import checkers.ai.MiniMax;
import checkers.ai.TranspositionTable;
import checkers.logic.Rules;
import checkers.model.GameState;
import checkers.model.Move;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;

/**
 * Главное окно: доска + панель статуса + кнопки.
 * Игрок — белые, компьютер — чёрные.
 * Компьютер ходит в отдельном потоке (чтобы не подвешивать интерфейс).
 */
public class MainFrame extends JFrame {

    private static final int AI_DEPTH = 5;
    private static final int AI_MOVE_DELAY_MS = 600; // задержка перед ходом компьютера
    private static final boolean ENABLE_UNDO = false; //отладочная функция отмены хода

    private final BoardPanel boardPanel;
    private final JLabel statusLabel;
    private final JButton newGameBtn;
    private final JButton undoBtn;
    private final MiniMax ai;

    private GameState state;
    private GameState previous;

    public MainFrame() {
        super("Международные шашки 10x10 — курсовая АСД");

        this.state = GameState.initial();
        this.ai = new MiniMax(new TranspositionTable(1 << 15));

        boardPanel = new BoardPanel(state);
        boardPanel.setListener(this::onMoveRequested);

        statusLabel = new JLabel("Ход белых (ваш)", SwingConstants.CENTER);
        statusLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
        statusLabel.setForeground(Color.WHITE);

        newGameBtn = new JButton("Новая партия (R)");
        newGameBtn.addActionListener(this::onNewGame);

        if (ENABLE_UNDO) {
            undoBtn = new JButton("Отменить ход");
            undoBtn.addActionListener(this::onUndo);
        } else {
            undoBtn = null;
        }

        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(new Color(30, 30, 30));
        top.add(statusLabel, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new GridBagLayout());
        bottom.setBackground(new Color(30, 30, 30));
        bottom.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(0, 4, 0, 4);

        // Левая — пустая 
        JPanel leftSpacer = new JPanel();
        leftSpacer.setBackground(new Color(30, 30, 30));
        gbc.gridx = 0;
        gbc.weightx = 1.0;
        bottom.add(leftSpacer, gbc);

        // Центр — «Новая партия»
        JPanel centerBtn = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        centerBtn.setBackground(new Color(30, 30, 30));
        centerBtn.add(newGameBtn);
        gbc.gridx = 1;
        gbc.weightx = 0.0;
        bottom.add(centerBtn, gbc);

        // Правая — «Отменить ход» или пустая
        JPanel rightBtn = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        rightBtn.setBackground(new Color(30, 30, 30));
        if (ENABLE_UNDO) {
            rightBtn.add(undoBtn);
        }
        gbc.gridx = 2;
        gbc.weightx = 1.0;
        bottom.add(rightBtn, gbc);

        setLayout(new BorderLayout());
        add(top, BorderLayout.NORTH);
        add(boardPanel, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);

        // Клавиатура: R — новая партия
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke("R"), "newGame");
        getRootPane().getActionMap().put("newGame", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { onNewGame(null); }
        });

        pack();
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
    }

    private void onNewGame(ActionEvent e) {
        state = GameState.initial();
        previous = null;
        boardPanel.setState(state);
        setStatus("Ход белых (ваш)");
        ai.clearTableIfNeeded();
    }

    private void onUndo(ActionEvent e) {
        if (!ENABLE_UNDO) return;
        if (previous != null) {
            state = previous;
            previous = null;
            boardPanel.setState(state);
            setStatus("Ход отменён. Ход " + (state.whiteToMove() ? "белых" : "чёрных"));
        }
    }

    private void onMoveRequested(Move m) {
        if (!state.whiteToMove()) return; // сейчас не ход игрока
        previous = state;
        state = state.apply(m);
        boardPanel.setState(state);

        Rules.Result r = Rules.checkResult(state);
        if (r != Rules.Result.NONE) {
            announce(r);
            return;
        }
        setStatus("Ход компьютера...");
        SwingUtilities.invokeLater(this::runAiMove);
    }
    
    private void runAiMove() {
        new Thread(() -> {
            // 1. Считаем ход (в фоне, интерфейс не подвисает)
            long start = System.currentTimeMillis();
            Move aiMove = ai.findBestMove(state, AI_DEPTH);
            long elapsed = System.currentTimeMillis() - start;

            // 2. Добираем задержку, чтобы ход не появлялся мгновенно
            long remaining = AI_MOVE_DELAY_MS - elapsed;
            if (remaining > 0) {
                try {
                    Thread.sleep(remaining);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
            }

            // 3. Применяем ход в EDT
            SwingUtilities.invokeLater(() -> {
                if (aiMove == null) {
                    announce(Rules.Result.WHITE_WIN);
                    return;
                }
                state = state.apply(aiMove);
                boardPanel.setState(state);
                Rules.Result r = Rules.checkResult(state);
                if (r != Rules.Result.NONE) {
                    announce(r);
                } else {
                    setStatus("Ход белых (ваш)");
                }
            });
        }, "AI-Thread").start();
    }

    private void announce(Rules.Result r) {
        String msg;
        switch (r) {
            case WHITE_WIN: msg = "Победа белых!"; break;
            case BLACK_WIN: msg = "Победа чёрных!"; break;
            case DRAW:      msg = "Ничья";         break;
            default:        msg = "Игра продолжается";
        }
        setStatus(msg);
        JOptionPane.showMessageDialog(this, msg, "Партия окончена",
                                      JOptionPane.INFORMATION_MESSAGE);
    }

    private void setStatus(String s) {
        statusLabel.setText(s);
    }
}