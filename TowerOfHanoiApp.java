//package Tower;





import javax.swing.*;

import javax.swing.Timer;



import java.awt.*;

import java.awt.event.*;

import java.util.*;

import java.util.List;

import java.util.ArrayDeque;

import java.util.Deque;



public class TowerOfHanoiApp {



    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            JFrame f = new JFrame("Tower of Hanoi - GUI");

            f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

            f.setLayout(new BorderLayout());



            HanoiPanel hanoiPanel = new HanoiPanel(5); // default disks = 5

            ControlsPanel controls = new ControlsPanel(hanoiPanel);



            f.add(hanoiPanel, BorderLayout.CENTER);

            f.add(controls, BorderLayout.SOUTH);

            f.pack();

            f.setLocationRelativeTo(null);

            f.setVisible(true);

        });

    }



    // -------------------------- Controls Panel --------------------------

    static class ControlsPanel extends JPanel {

        private final JSpinner diskSpinner;

        private final JSlider speedSlider;

        private final JCheckBox manualPlay;

        private final JButton startBtn, pauseBtn, resetBtn;

        private final HanoiPanel hanoi;



        ControlsPanel(HanoiPanel hanoiPanel) {

            this.hanoi = hanoiPanel;

            setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

            setLayout(new GridBagLayout());

            GridBagConstraints gc = new GridBagConstraints();

            gc.insets = new Insets(4, 6, 4, 6);

            gc.anchor = GridBagConstraints.WEST;



            // Disk count

            gc.gridx = 0; gc.gridy = 0;

            add(new JLabel("Disks:"), gc);



            diskSpinner = new JSpinner(new SpinnerNumberModel(hanoi.getDiskCount(), 3, 12, 1));

            gc.gridx = 1;

            add(diskSpinner, gc);



            // Speed

            gc.gridx = 2;

            add(new JLabel("Speed:"), gc);



            speedSlider = new JSlider(50, 1000, hanoi.getSpeed());

            speedSlider.setMajorTickSpacing(250);

            speedSlider.setMinorTickSpacing(50);

            speedSlider.setPaintTicks(true);

            speedSlider.setToolTipText("Animation delay (ms)");

            gc.gridx = 3; gc.weightx = 1.0; gc.fill = GridBagConstraints.HORIZONTAL;

            add(speedSlider, gc);



            // Manual play toggle

            manualPlay = new JCheckBox("Manual play");

            manualPlay.setSelected(hanoi.isManual());

            gc.gridx = 4; gc.weightx = 0; gc.fill = GridBagConstraints.NONE;

            add(manualPlay, gc);



            // Buttons

            startBtn = new JButton("Start");

            pauseBtn = new JButton("Pause");

            resetBtn = new JButton("Reset");

            pauseBtn.setEnabled(false);



            JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));

            buttons.add(startBtn);

            buttons.add(pauseBtn);

            buttons.add(resetBtn);



            gc.gridx = 5;

            add(buttons, gc);



            // Listeners

            diskSpinner.addChangeListener(e -> {

                if (!hanoi.isRunning()) {

                    int n = (int) diskSpinner.getValue();

                    hanoi.setDiskCount(n);

                } else {

                    JOptionPane.showMessageDialog(this, "Stop the animation to change disk count.", "Info", JOptionPane.INFORMATION_MESSAGE);

                    diskSpinner.setValue(hanoi.getDiskCount());

                }

            });



            speedSlider.addChangeListener(e -> hanoi.setSpeed(speedSlider.getValue()));



            manualPlay.addActionListener(e -> {

                boolean manual = manualPlay.isSelected();

                if (hanoi.isRunning()) {

                    JOptionPane.showMessageDialog(this, "Pause/Reset first to switch mode.", "Info", JOptionPane.INFORMATION_MESSAGE);

                    manualPlay.setSelected(hanoi.isManual());

                } else {

                    hanoi.setManual(manual);

                }

            });



            startBtn.addActionListener(e -> {

                if (hanoi.isManual()) {

                    JOptionPane.showMessageDialog(this, "Manual mode: Click a source rod, then a destination rod.", "Manual Play", JOptionPane.INFORMATION_MESSAGE);

                } else {

                    hanoi.startSolve();

                    startBtn.setEnabled(false);

                    pauseBtn.setEnabled(true);

                    diskSpinner.setEnabled(false);

                    manualPlay.setEnabled(false);

                }

            });



            pauseBtn.addActionListener(e -> {

                if (hanoi.isRunning()) {

                    hanoi.pause();

                    pauseBtn.setText("Resume");

                } else if (hanoi.hasMovesRemaining()) {

                    hanoi.resume();

                    pauseBtn.setText("Pause");

                }

            });



            resetBtn.addActionListener(e -> {

                hanoi.reset();

                startBtn.setEnabled(true);

                pauseBtn.setEnabled(false);

                pauseBtn.setText("Pause");

                diskSpinner.setEnabled(true);

                manualPlay.setEnabled(true);

            });

        }

    }



    // -------------------------- GUI Panel --------------------------

    static class HanoiPanel extends JPanel implements MouseListener {

        private static class Move { int from, to, disk; Move(int f, int t, int d){ from=f; to=t; disk=d; } }



        private final Color bgColor = Color.WHITE;

        private final Color rodColor = new Color(70, 70, 70);

        private final Color baseColor = new Color(50, 50, 50);



        private final Deque<Integer>[] rods = new ArrayDeque[3];

        private final java.util.List<Move> moves = new ArrayList<>();



        private int n;

        private int selectedRod = -1;

        private int currentMove = 0;

        private long moveCount = 0;



        private Timer timer;

        private int delayMs = 500;

        private boolean manualMode = false;



        // Layout geometry

        private int margin = 40;

        private int rodWidth = 10;

        private int diskHeight = 18;

        private int gap = 5;



        public HanoiPanel(int n) {

            this.n = n;

            setPreferredSize(new Dimension(900, 420));

            setBackground(bgColor);

            addMouseListener(this);

            for (int i = 0; i < 3; i++) rods[i] = new ArrayDeque<>();

            initRods();

        }



        // -------------------- Public API for controls --------------------

        public int getDiskCount() { return n; }

        public void setDiskCount(int n) { this.n = n; reset(); }



        public int getSpeed() { return delayMs; }

        public void setSpeed(int ms) {

            delayMs = ms;

            if (timer != null) timer.setDelay(delayMs);

            repaint();

        }



        public boolean isManual() { return manualMode; }

        public void setManual(boolean manual) { this.manualMode = manual; repaint(); }



        public boolean isRunning() { return timer != null && timer.isRunning(); }

        public boolean hasMovesRemaining() { return currentMove < moves.size(); }



        public void startSolve() {

            if (manualMode) return;

            generateMoves();

            timer = new Timer(delayMs, e -> {

                if (currentMove < moves.size()) {

                    Move m = moves.get(currentMove++);

                    doMove(m.from, m.to);

                } else {

                    ((Timer) e.getSource()).stop();

                    showCompletion();

                }

            });

            timer.start();

        }



        public void pause() { if (timer != null) timer.stop(); }

        public void resume() { if (timer != null) timer.start(); }



        public void reset() {

            if (timer != null) { timer.stop(); timer = null; }

            initRods();

            moves.clear();

            currentMove = 0;

            moveCount = 0;

            selectedRod = -1;

            repaint();

        }



        // -------------------- Model Helpers --------------------

        private void initRods() {

            for (Deque<Integer> d : rods) d.clear();

            for (int i = n; i >= 1; i--) rods[0].push(i); // smallest is top

        }



        private void generateMoves() {

            moves.clear();

            currentMove = 0;

            recurse(n, 0, 2, 1);

        }



        private void recurse(int k, int from, int to, int aux) {

            if (k == 0) return;

            recurse(k - 1, from, aux, to);

            moves.add(new Move(from, to, k));

            recurse(k - 1, aux, to, from);

        }



        private boolean legal(int from, int to) {

            if (from == to) return false;

            if (rods[from].isEmpty()) return false;

            if (rods[to].isEmpty()) return true;

            return rods[from].peek() < rods[to].peek();

        }



        private void doMove(int from, int to) {

            if (!legal(from, to)) {

                Toolkit.getDefaultToolkit().beep();

                return;

            }

            int disk = rods[from].pop();

            rods[to].push(disk);

            moveCount++;

            repaint();

            if (rods[2].size() == n && rods[0].isEmpty() && rods[1].isEmpty()) {

                if (timer != null && timer.isRunning()) timer.stop();

                showCompletion();

            }

        }



        private void showCompletion() {

            long optimal = (1L << n) - 1;

            String msg = String.format("Completed!\nMoves: %d (optimal: %d)", moveCount, optimal);

            JOptionPane.showMessageDialog(this, msg, "Solved", JOptionPane.INFORMATION_MESSAGE);

        }



        // -------------------- Painting --------------------

        @Override

        protected void paintComponent(Graphics g) {

            super.paintComponent(g);

            Graphics2D g2 = (Graphics2D) g.create();

            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);



            int w = getWidth(), h = getHeight();

            int rodSpacing = w / 3;

            int baseY = h - margin;



            // Base platform

            g2.setColor(baseColor);

            for (int r = 0; r < 3; r++) {

                int cx = rodSpacing * r + rodSpacing / 2;

                g2.fillRect(cx - 80, baseY, 160, 8);

            }



            // Rods

            for (int r = 0; r < 3; r++) {

                int cx = rodSpacing * r + rodSpacing / 2;

                g2.setColor(rodColor);

                g2.fillRoundRect(cx - rodWidth / 2, margin, rodWidth, baseY - margin, 6, 6);



                // Highlight selected rod

                if (r == selectedRod && manualMode) {

                    g2.setColor(new Color(60, 140, 255, 90));

                    g2.fillRoundRect(cx - 90, margin, 180, baseY - margin + 8, 12, 12);

                }

            }



            // Disks: draw bottom-to-top using descending iterator

            int maxDiskWidth = rodSpacing - 100;

            for (int r = 0; r < 3; r++) {

                int cx = rodSpacing * r + rodSpacing / 2;

                int level = 0;

                Iterator<Integer> it = rods[r].descendingIterator(); // tail (bottom) to head (top)

                while (it.hasNext()) {

                    int disk = it.next();

                    int diskWidth = 50 + (int) ((maxDiskWidth - 50) * (disk / (double) n));

                    int dx = cx - diskWidth / 2;

                    int dy = baseY - 8 - level * (diskHeight + gap);



                    Color c = colorForDisk(disk);

                    g2.setColor(c);

                    g2.fillRoundRect(dx, dy, diskWidth, diskHeight, 14, 14);



                    g2.setColor(c.darker());

                    g2.drawRoundRect(dx, dy, diskWidth, diskHeight, 14, 14);



                    g2.setColor(Color.BLACK);

                    g2.setFont(g2.getFont().deriveFont(Font.BOLD, 12f));

                    g2.drawString(String.valueOf(disk), dx + diskWidth / 2 - 4, dy + 13);



                    level++;

                }

            }



            // HUD

            g2.setColor(Color.BLACK);

            String mode = manualMode ? "Manual" : (isRunning() ? "Auto (running)" : "Auto (stopped)");

            long optimalMoves = (1L << n) - 1;

            String info = String.format("Mode: %s | Disks: %d | Moves: %d / %d", mode, n, moveCount, optimalMoves);

            g2.drawString(info, 10, 18);

            if (!manualMode && moves.size() > 0) {

                g2.drawString("Animation: " + currentMove + " / " + moves.size(), 10, 36);

                g2.drawString("Delay: " + delayMs + " ms", 10, 54);

            } else if (manualMode) {

                g2.drawString("Click a source rod, then a destination rod.", 10, 36);

            }



            g2.dispose();

        }



        private Color colorForDisk(int disk) {

            // Smooth gradient palette per disk index

            int r = (int) (80 + 140 * (disk / (double) n));

            int g = (int) (220 - 150 * (disk / (double) n));

            int b = (int) (120 + 90 * Math.sin(disk));

            return new Color(clamp(r), clamp(g), clamp(b));

        }



        private int clamp(int v) { return Math.max(0, Math.min(255, v)); }



        // -------------------- Mouse (manual mode) --------------------

        @Override public void mouseClicked(MouseEvent e) {

            if (!manualMode) return;

            int rod = rodFromX(e.getX());

            if (rod < 0) return;



            if (selectedRod == -1) {

                // Select source if it has at least one disk

                if (rods[rod].isEmpty()) {

                    Toolkit.getDefaultToolkit().beep();

                    return;

                }

                selectedRod = rod;

            } else {

                // Attempt move

                if (legal(selectedRod, rod)) {

                    doMove(selectedRod, rod);

                } else {

                    Toolkit.getDefaultToolkit().beep();

                }

                selectedRod = -1;

            }

            repaint();

        }



        private int rodFromX(int x) {

            int w = getWidth();

            int rodSpacing = w / 3;

            for (int r = 0; r < 3; r++) {

                int cx = rodSpacing * r + rodSpacing / 2;

                int left = cx - 90, right = cx + 90;

                if (x >= left && x <= right) return r;

            }

            return -1;

        }



        @Override public void mousePressed(MouseEvent e) {}

        @Override public void mouseReleased(MouseEvent e) {}

        @Override public void mouseEntered(MouseEvent e) {}

        @Override public void mouseExited(MouseEvent e) {}

    }

}