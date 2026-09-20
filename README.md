# CPU Scheduling Simulator

A Java Swing application that simulates **multilevel queue CPU scheduling on a four-processor system**, with animated queues, per-CPU Gantt charts, and average turnaround and waiting times. Users enter processes, choose a classification for each one, and watch them move from their queue onto a CPU and out to the terminated area.

---
## Team

Barry, John Joeffrey
Bibit-Chee, Lieflander Luke A.
Bilal, Majd Eddin
Carbonell, Theron
---
 
## Features

- **Introduction screen** describing the learning objectives (CPU scheduling, multiprocessing, multilevel queues) before the simulation starts
- **Process input window** for adding processes one at a time, with arrival time, burst time, priority, and classification
- **Predefined process sets** (Set 1, Set 2, Set 3) for quick demos
- **Configurable time quantum** for the real-time queue
- **Four ready queues, one per process class**, each with its own scheduling behavior
- **Four simulated CPUs** that run in parallel, each on its own thread
- **Animated simulation:** processes appear in their queue at their arrival time, move to a CPU, and then to the terminated area
- **Gantt chart for each CPU**, built as processes finish or are preempted
- **Live process table** showing waiting time, turnaround time, and status for every process
- **Simulation clock** and **average turnaround and waiting time** displayed at the end
- **Play, Stop (pause), and New Simulation** controls

---

## Scheduling Model

Each process is assigned one of four classifications. Each classification has its own queue, scheduling algorithm, and preferred CPU.

| Classification | Algorithm | Preferred CPU | Ordering among processes arriving together |
|---|---|---|---|
| Realtime | Round Robin (uses the time quantum) | CPU 1 | By process ID |
| System | First Come First Served (FCFS) | CPU 2 | By process ID |
| Interactive | Non-preemptive Priority Scheduling (NPPS) | CPU 3 | By priority, then process ID |
| Batch | Shortest Job First (SJF) | CPU 4 | By burst time, then process ID |

How the simulation runs:

1. The simulation clock ticks once per second. At each tick, processes whose arrival time matches the clock join the ready queue, in the order Realtime, System, Interactive, Batch.
2. Each of the four CPU threads takes the next process from the queue. A process is first offered to its **preferred CPU** (processor affinity); if that CPU is busy, any idle CPU takes it.
3. **Realtime** processes run for at most one time quantum and are re-queued if they still have time left. All other classes run to completion once they start.
4. When a process finishes, its turnaround time (finish time minus arrival time) and waiting time (turnaround minus burst time) are recorded and its block is added to that CPU's Gantt chart.
5. When every process has finished, a completion message appears and the averages are shown.

---

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Java |
| UI | Java Swing (Nimbus look and feel), NetBeans GUI Builder `.form` files |
| Concurrency | One thread per simulated CPU, a `java.util.Timer` for the clock, a shared `ConcurrentLinkedQueue` ready queue |
| Build | Apache Ant (NetBeans project); an IntelliJ IDEA module file is also included |

---

## Project Structure

| Path | Contents |
|---|---|
| `SimulatorGUIv8.2/SimulatorGUI/src/` | All source code |
| `SimulatorGUIv8.2/SimulatorGUI/nbproject/`, `build.xml` | NetBeans / Ant project files |
| `SimulatorGUIv8.2.zip` | Archived copy of the v8.2 project |
| `out/production/` | Compiled classes from earlier builds (v8, v8.1, v8.2) |

Main source files:

| File | Role |
|---|---|
| `IntroductionGUI.java` | Entry point; introduction screen |
| `InputWindow.java` | Process entry, predefined sets, time quantum |
| `MainFrame.java` | Main simulation window with queues, CPUs, Gantt charts, and results |
| `CPUSchedulingSimulator.java` | Simulation clock, arrival handling, completion, pause, resume, and reset |
| `Processor.java` | Behavior of one CPU thread |
| `Process.java` | Process data and preferred-CPU mapping |
| `QueueManager.java`, `SystemTimer.java` | Shared ready queue and simulation clock |
| `GanttChartPanel.java` | Per-CPU Gantt chart drawing |
| `RealTimeAnimationManager.java`, `FCFSAnimationManager.java`, `InteractiveAnimationManager.java`, `BatchAnimationManager.java` | Animated process icons for each queue |
| `ProcessTableModel.java`, `ProcessExecutionLog.java` | Table model and execution record |

---

## Getting Started

### Prerequisites

- **JDK 8 or newer**
- **NetBeans** or **IntelliJ IDEA** (recommended), or just the JDK for command-line use

### Run from an IDE

1. Open `SimulatorGUIv8.2/SimulatorGUI` as a NetBeans project, or open the repository folder in IntelliJ IDEA (source root: `SimulatorGUIv8.2/SimulatorGUI/src`).
2. Run the `IntroductionGUI` class.

### Run from the command line

```bash
cd SimulatorGUIv8.2/SimulatorGUI
mkdir out
javac -d out src/*.java
java -cp out IntroductionGUI
```

### Using the simulator

1. On the introduction screen, click **Start Simulation**.
2. Enter each process's arrival time, burst time, priority, and classification, and click **Add**. Alternatively, pick **Set 1**, **Set 2**, or **Set 3** from the predefined sets.
3. Enter a **time quantum** (used by the Realtime queue).
4. Click **Start Simulation** to open the main window, then press **Play**.
5. Use **Stop** to pause and **Play** to resume. **New Simulation** clears everything so you can start over.

---

## Known Limitations

- The simulator uses one shared ready queue in arrival order. The Interactive (priority) and Batch (shortest job) orderings therefore only apply to processes that arrive at the same clock tick, not across processes that are already waiting.
- The simulation runs in real time (one clock tick per second), so long bursts take a while to finish.
- The number of CPUs is fixed at four, and each classification is tied to a preferred CPU.
- Compiled `out/` folders and an archived copy of the project are included in the repository, which adds clutter and duplicates the source.

---

