import java.awt.*;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.locks.ReentrantLock;
import javax.swing.*;

public class Processor implements Runnable {
    private int cpuId;
    private int timeQuantum = MainFrame.timeQuantum;
    private JPanel simulatorPanel;
    private RealTimeAnimationManager RRtoCPU;
    private FCFSAnimationManager FCFStoCPU;
    private BatchAnimationManager SJFtoCPU;
    private InteractiveAnimationManager NPPStoCPU;
    private volatile boolean isBusy = false;
    private ReentrantLock lock = new ReentrantLock();
    private static final int MAX_SHIFT_X = 230;
    private volatile boolean running = true; // Add a flag to control the execution loop

    public Processor(int cpuId, JPanel panel) {
        this.cpuId = cpuId;
        this.simulatorPanel = panel;
    }

    @Override
    public void run() {
        while (running && CPUSchedulingSimulator.simulationRunning && CPUSchedulingSimulator.completedProcesses.get() < CPUSchedulingSimulator.processes.size()) {
            synchronized (CPUSchedulingSimulator.isPaused) {
                while (CPUSchedulingSimulator.isPaused.get()) {
                    try {
                        CPUSchedulingSimulator.isPaused.wait();
                    } catch (InterruptedException e) {
                        // Handle InterruptedException: Log the interruption and exit the thread
                        System.out.println("Thread interrupted while waiting: " + e.getMessage());
                        return; // Exit the thread
                    }
                }
            }
            boolean processExecuted = false;
            processExecuted = executeProcessWithAffinity(QueueManager.mainQueue);

            if (!processExecuted) {
                try {
                    System.out.println("CPU " + cpuId + " is idle at time " + SystemTimer.getCurrentTime());
                    Thread.sleep(1000);
                } catch (InterruptedException e) {
                    // Handle InterruptedException: Log the interruption and exit the thread
                    System.out.println("Thread interrupted while sleeping: " + e.getMessage());
                    return; // Exit the thread
                }
            }
        }
    }


    private boolean executeProcessWithAffinity(ConcurrentLinkedQueue<Process> queue) {
        Process process = queue.poll();
        if (process != null) {
            Processor preferredProcessor = CPUSchedulingSimulator.processorsList.get(process.preferredCPU() - 1);
            if (preferredProcessor.lock.tryLock()) {
                try {
                    if (!preferredProcessor.isBusy) {
                        preferredProcessor.isBusy = true;
                        shiftQueue(queue, process.classification);
                        return preferredProcessor.executeProcess(process);
                    }
                } finally {
                    preferredProcessor.lock.unlock();
                    preferredProcessor.isBusy = false;
                }
            }

            for (Processor otherProcessor : CPUSchedulingSimulator.processorsList) {
                if (otherProcessor.cpuId != cpuId) {
                    if (otherProcessor.lock.tryLock()) {
                        try {
                            if (!otherProcessor.isBusy) {
                                otherProcessor.isBusy = true;
                                shiftQueue(queue, process.classification);
                                return otherProcessor.executeProcess(process);
                            }
                        } finally {
                            otherProcessor.lock.unlock();
                            otherProcessor.isBusy = false;
                        }
                    }
                }
            }

            synchronized (queue) {
                queue.add(process);
            }
        }
        return false;
    }

    private boolean executeProcess(Process process) {
        synchronized (process) {
            SwingUtilities.invokeLater(() -> {
                JLabel animationLabel = getAnimationLabel(process.pid);
                removeAnimationLabel(animationLabel);
            });

            int executionTime = process.classification.equals("Realtime") ? Math.min(timeQuantum, process.remainingTime) : process.remainingTime;

            SwingUtilities.invokeLater(() -> addAnimation(process));

            while (executionTime > 0 && process.remainingTime > 0) {
                synchronized (CPUSchedulingSimulator.isPaused) {
                    while (CPUSchedulingSimulator.isPaused.get()) {
                        try {
                            CPUSchedulingSimulator.isPaused.wait();
                        } catch (InterruptedException e) {

                            return false; // Exit the method if interrupted
                        }
                    }
                }
                isBusy = true;
                process.remainingTime--;
                executionTime--;
                process.turnaroundTime = SystemTimer.getCurrentTime() - process.arrivalTime;
                process.waitingTime = Math.max(0, process.turnaroundTime - process.burstTime);
                process.setStatus("Executing");
                updateGlobalProcessList(process);
                System.out.println("CPU " + cpuId + " processing " + process.pid + " (" + process.classification + ") at time " + SystemTimer.getCurrentTime());

                try {
                    Thread.sleep(1000);
                } catch (InterruptedException e) {

                    return false; // Exit the method if interrupted
                }
            }

            if (process.remainingTime == 0) {
                process.setStatus("Terminated");
                updateGlobalProcessList(process);
                isBusy = false;

                CPUSchedulingSimulator.completeProcess(process);
                SwingUtilities.invokeLater(() -> {
                    addGanttChartPanel(process);
                    proceedToTermination(process);
                });
                System.out.println("CPU " + cpuId + " completed process " + process.pid + " (" + process.classification + ") at time " + SystemTimer.getCurrentTime());
            } else if (process.classification.equals("Realtime")) {
                updateGlobalProcessList(process);

                if (process.remainingTime > 0) {
                    QueueManager.mainQueue.add(process);
                } else {
                    SwingUtilities.invokeLater(() -> {
                        JLabel animationLabel = getAnimationLabel(process.pid);
                        removeAnimationLabel(animationLabel);
                    });
                }

                SwingUtilities.invokeLater(() -> {
                    JLabel animationLabel = getAnimationLabel(process.pid);
                    removeAnimationLabel(animationLabel);

                    if (process.remainingTime > timeQuantum) {
                        CPUSchedulingSimulator.addAnimationManager(process, "RR");
                        CPUSchedulingSimulator.RRxlocation -= 30;
                    }
                    proceedToTermination(process);
                });

                System.out.println("CPU " + cpuId + " executed process " + process.pid + " for " + timeQuantum + " units (" + process.classification + ") at time " + SystemTimer.getCurrentTime());
            } else {
                QueueManager.mainQueue.add(process);
            }
            return true;
        }
    }


    private void addGanttChartPanel(Process process) {
        switch (cpuId) {
            case 1:
                MainFrame.chartCPU1.add(new GanttChartPanel(process));
                break;
            case 2:
                MainFrame.chartCPU2.add(new GanttChartPanel(process));
                break;
            case 3:
                MainFrame.chartCPU3.add(new GanttChartPanel(process));
                break;
            case 4:
                MainFrame.chartCPU4.add(new GanttChartPanel(process));
                break;
        }
    }

    private void proceedToTermination(Process process) {
        switch (process.classification) {
            case "Realtime":
                RRtoCPU.proceedToTermination();
                break;
            case "System":
                FCFStoCPU.proceedToTermination();
                break;
            case "Interactive":
                NPPStoCPU.proceedToTermination();
                break;
            case "Batch":
                SJFtoCPU.proceedToTermination();
                break;
        }
    }

    private void addAnimation(Process process) {
        switch (process.classification) {
            case "Realtime":
                RRtoCPU = new RealTimeAnimationManager(230, process.pid, cpuId);
                simulatorPanel.add(RRtoCPU);
                RRtoCPU.proceedToCPU();
                CPUSchedulingSimulator.RRxlocation += 30;
                break;
            case "System":
                FCFStoCPU = new FCFSAnimationManager(230, process.pid, cpuId);
                simulatorPanel.add(FCFStoCPU);
                FCFStoCPU.proceedToCPU();
                CPUSchedulingSimulator.FCFSxlocation += 30;
                break;
            case "Interactive":
                NPPStoCPU = new InteractiveAnimationManager(230, process.pid, cpuId);
                simulatorPanel.add(NPPStoCPU);
                NPPStoCPU.proceedToCPU();
                CPUSchedulingSimulator.NPPSxlocation += 30;
                break;
            case "Batch":
                SJFtoCPU = new BatchAnimationManager(230, process.pid, cpuId);
                simulatorPanel.add(SJFtoCPU);
                SJFtoCPU.proceedToCPU();
                CPUSchedulingSimulator.SJFxlocation += 30;
                break;
        }
    }

    private JLabel getAnimationLabel(int pid) {
        synchronized (simulatorPanel) {
            for (Component comp : simulatorPanel.getComponents()) {
                if (comp instanceof JLabel && ((JLabel) comp).getText().equals("P" + pid)) {
                    return (JLabel) comp;
                }
            }
        }
        return null;
    }

    private void removeAnimationLabel(JLabel label) {
        if (label != null) {
            synchronized (simulatorPanel) {
                simulatorPanel.remove(label);
                simulatorPanel.repaint();
            }
        }
    }

    private void updateGlobalProcessList(Process process) {
        CPUSchedulingSimulator.updateProcess(process);
    }

    private void shiftQueue(ConcurrentLinkedQueue<Process> queue, String classification) {
        synchronized (simulatorPanel) {
            for (Process p : queue) {
                JLabel label = getAnimationLabel(p.pid);
                if (label != null) {
                    Point location = label.getLocation();
                    if (location.x < MAX_SHIFT_X) {
                        location.x += 30; // Shift right by the defined amount
                        label.setLocation(location);
                    }
                }
            }
            simulatorPanel.repaint();
        }
    }

    public void stopProcessing() {
        running = false;
    }
}
