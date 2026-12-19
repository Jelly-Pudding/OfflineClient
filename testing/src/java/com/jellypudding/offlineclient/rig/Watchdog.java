package com.jellypudding.offlineclient.rig;

import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.lang.management.ThreadInfo;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

// Ends the game when a run outlives its time limit or never comes to its tests. A hung run
// never waits for a person.
public final class Watchdog implements PreLaunchEntrypoint {

    private static final String LIMIT_PROPERTY = "rig.limit";
    private static final int DEFAULT_LIMIT_SECONDS = 7200;
    // The tests have the game within a minute. Now and then the test library and the game each
    // wait for the other from the first tick on and the run would sit out its whole limit.
    private static final int START_SECONDS = 300;
    private static final int TIMED_OUT = 3;
    private static final String PID_FILE = "pid.txt";
    private static final String TIMEOUT_FILE = "timeout.txt";
    private static final CountDownLatch TESTS_BEGAN = new CountDownLatch(1);

    @Override
    public void onPreLaunch() {
        Path out = RigConfig.out();
        try {
            Files.createDirectories(out);
            Files.writeString(out.resolve(PID_FILE), ProcessHandle.current().pid() + "\n");
        } catch (IOException e) {
            throw new IllegalStateException("The rig cannot write to " + out, e);
        }
        Thread guard = new Thread(() -> guard(out), "Rig watchdog");
        guard.setDaemon(true);
        guard.start();
    }

    public static void testsBegan() {
        TESTS_BEGAN.countDown();
    }

    private static void guard(Path out) {
        int limit = Integer.getInteger(LIMIT_PROPERTY, DEFAULT_LIMIT_SECONDS);
        int start = Math.min(START_SECONDS, limit);
        long ends = System.nanoTime() + TimeUnit.SECONDS.toNanos(limit);
        String why;
        try {
            if (TESTS_BEGAN.await(start, TimeUnit.SECONDS)) {
                TimeUnit.NANOSECONDS.sleep(ends - System.nanoTime());
                why = "The run passed its limit of " + limit + " seconds and was ended.";
            } else {
                why = "The game did not come to its tests in " + start + " seconds and was ended. Start the run"
                    + " again.";
            }
        } catch (InterruptedException e) {
            return;
        }
        try {
            Files.writeString(out.resolve(TIMEOUT_FILE), why + "\n\n" + threads());
        } catch (IOException e) {
            // The halt below matters more than the line written before it.
        }
        Runtime.getRuntime().halt(TIMED_OUT);
    }

    // A thread's own summary stops after eight frames and the frame that matters often lies deeper.
    private static String threads() {
        StringBuilder text = new StringBuilder();
        for (ThreadInfo thread : ManagementFactory.getThreadMXBean().dumpAllThreads(true, true)) {
            text.append('"').append(thread.getThreadName()).append("\" ").append(thread.getThreadState());
            if (thread.getLockName() != null) {
                text.append(" on ").append(thread.getLockName());
            }
            if (thread.getLockOwnerName() != null) {
                text.append(" held by \"").append(thread.getLockOwnerName()).append('"');
            }
            text.append('\n');
            for (StackTraceElement frame : thread.getStackTrace()) {
                text.append("\tat ").append(frame).append('\n');
            }
            text.append('\n');
        }
        return text.toString();
    }
}
