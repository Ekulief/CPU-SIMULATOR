import javax.swing.*;
import java.awt.*;
import java.util.Random;

public class GanttChartPanel extends JPanel {
    private final Process process;
    private final Color processColor;
    private final Random random = new Random();

    public GanttChartPanel(Process proc) {
        this.process = proc;
        this.processColor = generateRandomColor();
        setLayout(new BorderLayout());
        setVisible(true);

        JPanel panel = new JPanel() {
            private final int height = 20;
            private final int width = 1000;

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                int currentTime = 0;
                int totalBurstTime = getTotalBurstTime();

                Color color = processColor;
                int rectWidth = calculateWidth(process.getBurstTime(), totalBurstTime);

                if (currentTime < process.getArrivalTime()) {
                    int idleTime = process.getArrivalTime() - currentTime;
                    g.setColor(Color.blue);
                    int idleWidth = calculateWidth(idleTime, totalBurstTime);
                    g.fillRect(currentTime * width / totalBurstTime, 0, idleWidth, height);
                    currentTime += idleTime;
                }

                g.setColor(color);
                g.fillRect(currentTime * width / totalBurstTime, 0, rectWidth, height);

                // Draw process name at the center of the rectangle
                g.setColor(Color.BLACK);
                FontMetrics metrics = g.getFontMetrics();
                int textWidth = metrics.stringWidth(Integer.toString(process.getId()));
                int textX = currentTime * width / totalBurstTime + (rectWidth - textWidth) / 2;
                int textY = (height - metrics.getHeight()) / 2 + metrics.getAscent();
                g.drawString(Integer.toString(process.getId()), textX, textY);

                // Display start and end times at the edges of the rectangle
                g.drawString(String.valueOf(currentTime), currentTime * width / totalBurstTime, height + 15);
                g.drawString(String.valueOf(currentTime + process.getBurstTime()), (currentTime + process.getBurstTime()) * width / totalBurstTime, height + 15);

                currentTime += process.getBurstTime();
            }

            private int getTotalBurstTime() {
                return CPUSchedulingSimulator.processes.stream().mapToInt(Process::getBurstTime).sum();
            }

            private int calculateWidth(int burstTime, int totalBurstTime) {
                return burstTime * width / totalBurstTime;
            }

            @Override
            public Dimension getPreferredSize() {
                int totalBurstTime = getTotalBurstTime();
                int panelWidth = totalBurstTime * width / totalBurstTime;
                return new Dimension(Math.max(panelWidth, width), height + 40); // Adjusted height to fit text and rectangle
            }
        };

        panel.setLayout(new FlowLayout(FlowLayout.LEFT)); // Align content to the top left
        JScrollPane scrollPane = new JScrollPane(panel);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scrollPane.setPreferredSize(new Dimension(320, 50)); // Adjusted scroll pane size
        add(scrollPane, BorderLayout.CENTER);
    }

    private Color generateRandomColor() {
        float hue = random.nextFloat();
        float saturation = 0.6f; // 0.6 for vibrant colors
        float brightness = 0.9f; // 0.9 for bright colors
        return Color.getHSBColor(hue, saturation, brightness);
    }
}