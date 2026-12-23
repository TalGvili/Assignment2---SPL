package scheduling;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class TiredExecutorTest {

    // 1. INPUT VALIDATION
    @Test
    public void testConstructor_InvalidInput() {
        assertAll("Constructor Validations",
            () -> assertThrows(IllegalArgumentException.class, () -> new TiredExecutor(0)),
            () -> assertThrows(IllegalArgumentException.class, () -> new TiredExecutor(-10))
        );
    }
    @Test
    public void testSubmit_NullTask() throws InterruptedException {
        TiredExecutor executor = new TiredExecutor(1);
        assertThrows(IllegalArgumentException.class, () -> executor.submit(null));
        executor.shutdown();
    }

    // 2. ROBUSTNESS 
    @Test
    public void testRobustness_SingleFailure() throws InterruptedException {
        TiredExecutor executor = new TiredExecutor(2);
        
        // This task will crash
        Runnable failingTask = () -> { 
            throw new IllegalArgumentException("CRASH TEST DUMMY"); 
        };

        List<Runnable> tasks = Collections.singletonList(failingTask);

        // The executor itself swallows the error (prints to console), so it should NOT throw here.
        // The error handling logic is now inside LinearAlgebraEngine, not here.
        assertDoesNotThrow(() -> executor.submitAll(tasks));
        
        executor.shutdown();
    }

    @Test
    public void testRobustness_MixedSuccessAndFailure() throws InterruptedException {
        TiredExecutor executor = new TiredExecutor(4);
        AtomicInteger successCount = new AtomicInteger(0);
        
        List<Runnable> tasks = new ArrayList<>();
        // Add 10 successful tasks
        for (int i = 0; i < 10; i++) tasks.add(successCount::incrementAndGet);
        // Add 1 failing task in the middle
        tasks.add(() -> { throw new IllegalStateException("Boom"); });
        // Add 10 more successful tasks
        for (int i = 0; i < 10; i++) tasks.add(successCount::incrementAndGet);

        // Executor should survive the crash and finish the other tasks
        assertDoesNotThrow(() -> executor.submitAll(tasks));

        // Verify that the valid tasks actually finished
        assertEquals(20, successCount.get(), "The successful tasks should have run despite the crash in the middle");
        
        executor.shutdown();
    }

    // 3. THREAD POOL MECHANICS (Reuse & Identity)
    @Test
    public void testThreadPool_ThreadReuse() throws InterruptedException {
        int poolSize = 3;
        int numTasks = 30; 
        TiredExecutor executor = new TiredExecutor(poolSize);
        
        // 1. string set 
        Set<String> threadNames = new HashSet<>();
        
        List<Runnable> tasks = new ArrayList<>();
        for (int i = 0; i < numTasks; i++) {
            tasks.add(() -> {
                // 2. locking the set before writing to it
                synchronized(threadNames) {
                    threadNames.add(Thread.currentThread().getName());
                }
                
                try { Thread.sleep(5); } catch (InterruptedException e) {}
            });
        }

        executor.submitAll(tasks);
        executor.shutdown();

        assertEquals(poolSize, threadNames.size());
    }

    // 4. PARALLELISM CHECK
    @Test
    public void testParallelism_Efficiency() throws InterruptedException {
        int numThreads = 5;
        TiredExecutor executor = new TiredExecutor(numThreads);
        long sleepTime = 200;

        List<Runnable> tasks = new ArrayList<>();
        for (int i = 0; i < numThreads; i++) {
            tasks.add(() -> {
                try { Thread.sleep(sleepTime); } catch (InterruptedException e) {}
            });
        }

        long start = System.currentTimeMillis();
        executor.submitAll(tasks);
        long duration = System.currentTimeMillis() - start;

        // If serial: 200 * 5 = 1000ms. If parallel: ~200ms.
        assertTrue(duration < (sleepTime * numThreads * 0.6), 
            "Tasks ran too slowly (" + duration + "ms). Expected parallelism.");
        
        executor.shutdown();
    }

    // 5. METRICS & REPORTS
    @Test
    public void testMetrics_FatigueUpdates() throws InterruptedException {
        TiredExecutor executor = new TiredExecutor(1);
        
        // Before work: Check report exists
        String initialReport = executor.getWorkerReport();
        assertNotNull(initialReport);

        // Do work: Sleep 50ms to force 'Time Used' to increase
        List<Runnable> tasks = Collections.singletonList(() -> {
            try { Thread.sleep(50); } catch (InterruptedException e) {}
        });
        executor.submitAll(tasks);

        // After work: Report should look different (metrics updated)
        String finalReport = executor.getWorkerReport();
        assertNotEquals(initialReport, finalReport, "Worker metrics (TimeUsed) should update after tasks");
        
        executor.shutdown();
    }

    // 6. STRESS & STABILITY
    @Test
    @Timeout(value = 5, unit = TimeUnit.SECONDS) // Fail if deadlocked
    public void testStress_HighVolume() throws InterruptedException {
        int numThreads = 8;
        int numTasks = 5000;
        TiredExecutor executor = new TiredExecutor(numThreads);
        AtomicInteger counter = new AtomicInteger(0);

        List<Runnable> tasks = new ArrayList<>();
        for (int i = 0; i < numTasks; i++) {
            tasks.add(counter::incrementAndGet);
        }

        executor.submitAll(tasks);

        assertEquals(numTasks, counter.get(), "Lost tasks during high volume execution");
        executor.shutdown();
    }

    // 7. EDGE CASES
    @Test
    public void testSubmitAll_EmptyList() throws InterruptedException {
        TiredExecutor executor = new TiredExecutor(2);
        // Should not throw, should not hang
        assertDoesNotThrow(() -> executor.submitAll(new ArrayList<>()));
        executor.shutdown();
    }
    @Test
    public void testPriorityQueue_PrefersFreshThreads() throws InterruptedException {
        int poolSize = 2;
        TiredExecutor executor = new TiredExecutor(poolSize);

        // We need a thread-safe way to record which thread did which task.
        // Index 0 will hold the name of the thread that did the SHORT task.
        // Index 1 will hold the name of the thread that did the NEW task.
        List<String> results = new ArrayList<>();

        // 1. Create the Setup Tasks
        Runnable longTask = () -> {
            try { Thread.sleep(200); } catch (InterruptedException e) {}
        };

        Runnable shortTask = () -> {
            try { Thread.sleep(10); } catch (InterruptedException e) {}
            // Record who did the short task
            synchronized (results) {
                results.add(Thread.currentThread().getName());
            }
        };

        // 2. Submit both. The pool has 2 threads, so both start immediately.
        List<Runnable> setupTasks = new ArrayList<>();
        setupTasks.add(longTask);
        setupTasks.add(shortTask);
        
        executor.submitAll(setupTasks); 
        // submitAll waits until both are finished and back in the heap.

        // --- At this point, the heap has re-sorted the threads ---
        // The thread that did longTask has Fatigue ≈ 200 * factor
        // The thread that did shortTask has Fatigue ≈ 10 * factor
        // The shortTask thread MUST be at the top of the heap.

        Runnable checkTask = () -> {
            // Record who picks up the new task
            synchronized (results) {
                results.add(Thread.currentThread().getName());
            }
        };

        executor.submitAll(Collections.singletonList(checkTask));
        executor.shutdown();

        // 3. Verification
        String workerWhoDidShortTask = results.get(0);
        String workerWhoDidNewTask = results.get(1);

        System.out.println("Short task ran by: " + workerWhoDidShortTask);
        System.out.println("New task ran by:   " + workerWhoDidNewTask);

        // They should be the exact same thread
        assertEquals(workerWhoDidShortTask, workerWhoDidNewTask, 
            "The fresher thread (who did the short task) should have been picked!");
    }
    @Test
    public void testLifecycle_SubmitAfterShutdown() throws InterruptedException {
        TiredExecutor executor = new TiredExecutor(2);
        
        // 1. Shutdown the executor immediately
        executor.shutdown();
        
        // 2. Try to submit a task
        Runnable task = () -> System.out.println("Should not run");
        
        // 3. Verify that it throws the expected exception
        // The TiredThread throws IllegalStateException("Thread is dead!") when alive is false.
        assertThrows(IllegalStateException.class, () -> {
            executor.submit(task);
        }, "Submitting a task after shutdown should throw IllegalStateException");
    }
    // 9. CONCURRENCY (Multiple Clients)
    @Test
    public void testConcurrency_MultipleSubmitters() throws InterruptedException {
        int poolSize = 4;
        TiredExecutor executor = new TiredExecutor(poolSize);
        AtomicInteger totalTasksExecuted = new AtomicInteger(0);
        
        int numClientThreads = 5; // 5 "Users" using the system at once
        int tasksPerClient = 100;
        
        // Create threads that act as "Clients" submitting work to the same executor
        List<Thread> clientThreads = new ArrayList<>();
        
        for (int i = 0; i < numClientThreads; i++) {
            Thread client = new Thread(() -> {
                List<Runnable> batch = new ArrayList<>();
                for (int j = 0; j < tasksPerClient; j++) {
                    batch.add(totalTasksExecuted::incrementAndGet);
                }
                // Each client calls submitAll concurrently
                executor.submitAll(batch);
            });
            clientThreads.add(client);
            client.start();
        }
        
        // Wait for all clients to finish
        for (Thread client : clientThreads) {
            client.join();
        }
        
        executor.shutdown();
        
        // Verify total count
        assertEquals(numClientThreads * tasksPerClient, totalTasksExecuted.get(), 
            "All tasks from all concurrent clients should have been executed safely");
    }
}