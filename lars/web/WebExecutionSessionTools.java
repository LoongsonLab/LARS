package lars.web;

import lars.tools.BHTSimulator;
import lars.tools.BitmapDisplay;
import lars.tools.CacheSimulator;
import lars.tools.DigitalLabSim;
import lars.tools.FloatRepresentation;
import lars.tools.InstructionCounter;
import lars.tools.InstructionStatistics;
import lars.tools.KeyboardAndDisplaySimulator;
import lars.tools.LoongArchXray;
import lars.tools.MemoryReferenceVisualization;

import javax.swing.*;

/**
 * PRD v0.6 FR-10：每个 Web 执行会话独占的辅助工具（Swing 工具）实例，
 * 避免多用户共享 ApiServer 进程级单例导致的 state 串线与 disconnect 误伤他人。
 */
public final class WebExecutionSessionTools {

    private InstructionCounter instructionCounter;
    private InstructionStatistics instructionStatistics;
    private BHTSimulator bhtSimulator;
    private BitmapDisplay bitmapDisplay;
    private MemoryReferenceVisualization memViz;
    private CacheSimulator cacheSimulator;
    private LoongArchXray loongArchXray;
    private FloatRepresentation floatRepresentation;
    private DigitalLabSim digitalLabSim;
    private KeyboardAndDisplaySimulator keyboardSimulator;

    WebExecutionSessionTools() {
    }

    private static void runOnEdtAndWait(Runnable r) {
        if (SwingUtilities.isEventDispatchThread()) {
            r.run();
        } else {
            try {
                SwingUtilities.invokeAndWait(r);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }
    }

    public synchronized InstructionCounter getOrCreateInstructionCounter() {
        if (instructionCounter == null) {
            instructionCounter = new InstructionCounter();
            runOnEdtAndWait(() -> instructionCounter.action());
        }
        return instructionCounter;
    }

    public synchronized InstructionCounter getInstructionCounterIfPresent() {
        return instructionCounter;
    }

    public synchronized InstructionStatistics getOrCreateInstructionStatistics() {
        if (instructionStatistics == null) {
            instructionStatistics = new InstructionStatistics();
            runOnEdtAndWait(() -> instructionStatistics.action());
        }
        return instructionStatistics;
    }

    public synchronized InstructionStatistics getInstructionStatisticsIfPresent() {
        return instructionStatistics;
    }

    public synchronized BHTSimulator getOrCreateBhtSimulator() {
        if (bhtSimulator == null) {
            bhtSimulator = new BHTSimulator();
            runOnEdtAndWait(() -> bhtSimulator.action());
        }
        return bhtSimulator;
    }

    public synchronized BitmapDisplay getOrCreateBitmapDisplay() {
        if (bitmapDisplay == null) {
            bitmapDisplay = new BitmapDisplay();
            runOnEdtAndWait(() -> bitmapDisplay.action());
        }
        return bitmapDisplay;
    }

    public synchronized MemoryReferenceVisualization getOrCreateMemViz() {
        if (memViz == null) {
            memViz = new MemoryReferenceVisualization();
            runOnEdtAndWait(() -> memViz.action());
        }
        return memViz;
    }

    public synchronized CacheSimulator getOrCreateCacheSimulator() {
        if (cacheSimulator == null) {
            cacheSimulator = new CacheSimulator();
            runOnEdtAndWait(() -> cacheSimulator.action());
        }
        return cacheSimulator;
    }

    public synchronized LoongArchXray getOrCreateLoongArchXray() {
        if (loongArchXray == null) {
            loongArchXray = new LoongArchXray();
            runOnEdtAndWait(() -> loongArchXray.action());
        }
        return loongArchXray;
    }

    public synchronized FloatRepresentation getOrCreateFloatRepresentation() {
        if (floatRepresentation == null) {
            floatRepresentation = new FloatRepresentation();
            // 与历史 ApiServer 一致：在 EDT 上触发一次空任务，保证后续 Swing 访问线程安全
            runOnEdtAndWait(() -> { });
        }
        return floatRepresentation;
    }

    public synchronized DigitalLabSim getOrCreateDigitalLab() {
        if (digitalLabSim == null) {
            digitalLabSim = new DigitalLabSim();
            runOnEdtAndWait(() -> digitalLabSim.action());
        }
        return digitalLabSim;
    }

    public synchronized KeyboardAndDisplaySimulator getOrCreateKeyboardSimulator() {
        if (keyboardSimulator == null) {
            keyboardSimulator = new KeyboardAndDisplaySimulator();
            runOnEdtAndWait(() -> keyboardSimulator.action());
        }
        return keyboardSimulator;
    }

}
