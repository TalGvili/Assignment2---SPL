package scheduling;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import static org.junit.jupiter.api.Assertions.*;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;


public class TiredThreadTest {
   @Test
    public void testNewTask_Validations() throws InterruptedException {
        TiredThread worker = new TiredThread(1, 1);  
        Runnable dummyTask = () -> {};
        // 2. Kill the thread explicitly
        worker.start();
        worker.shutdown(); 
        worker.join(); // Wait here until it is definitely dead!
        assertAll("TiredThread Validation Checks",
            // Check 1: Null task throws exception
            () -> assertThrows(IllegalArgumentException.class, () -> worker.newTask(null),"Should throw for null task"),            
            // Check 2: Adding a task to a dead worker throws an exepction
            () -> assertThrows(IllegalStateException.class, () -> worker.newTask(dummyTask), "Should throw IllegalStateException because the thread is terminated")
        );
    }
    // 2. Test Functionality: Does the thread actually run the task?
    @Test
    public void testNewTask_Execution() throws InterruptedException {
        // Setup
        TiredThread worker = new TiredThread(1, 1.0);
        worker.start(); 

        // We use a flag to verify the task actually ran
        AtomicBoolean taskRan = new AtomicBoolean(false);
        Runnable simpleTask = () -> taskRan.set(true);

        // Action
        worker.newTask(simpleTask);

        // Wait a bit for the thread to wake up and do the work
        Thread.sleep(100);

        // Assert
        assertTrue(taskRan.get(), "The task should have been executed by the worker");
    }
    @Test
    public void testNewTask_Reusability() throws InterruptedException {
        // Setup
        TiredThread worker = new TiredThread(1, 1.0);
        worker.start();

        // We use a counter to track how many tasks finished
        AtomicInteger tasksFinished = new AtomicInteger(0);

        // 1. Run First Task
        worker.newTask(() -> tasksFinished.incrementAndGet());
        
        // Give the worker 50ms to finish the task (plenty of time)
        Thread.sleep(50);
        
        assertEquals(1, tasksFinished.get(), "First task should be done");

        // 2. Run Second Task immediately after
        worker.newTask(() -> tasksFinished.incrementAndGet());

        // Give it another 50ms
        Thread.sleep(50);

        // If the worker was dead, this counter would still be 1
        assertEquals(2, tasksFinished.get(), "Worker should be alive to process the second task");
        
        worker.shutdown();
    }
    // 5. OVERFLOW: Does it throw exception when we overload it?
    @Test
    @Timeout(value = 1, unit = TimeUnit.SECONDS) // <--- Force fail if stuck > 1 sec
    public void testNewTask_ThrowsWhenBusy() throws InterruptedException {
        // Setup
        TiredThread worker = new TiredThread(1, 1.0);
        worker.start();

        // 1. Submit a task that sleeps for 200ms (blocking the worker)
        worker.newTask(() -> {
            try { Thread.sleep(200); } catch (InterruptedException e) {}
        });

        // 2. Wait 20ms to let the worker start processing
        Thread.sleep(20);

        // 3. Try to overload the queue
        // This should throw IMMEDIATELY. If it waits, the test will fail due to Timeout.
        assertThrows(IllegalStateException.class, () -> {
            worker.newTask(() -> {}); 
            worker.newTask(() -> {}); 
        }, "Should throw IllegalStateException immediately (do not use .put())");
        
        worker.shutdown();
    }
  
    @Test
    public void testMetrics_ManualUpdates() {
        TiredThread worker = new TiredThread(1, 1.0);
        
        // 1. Check Initial State
        assertEquals(0, worker.getTimeUsed(), "New thread should have 0 time used");

        // 2. Manually add time (simulating what Executor does)
        worker.addAndGetTimeUsed(100);
        
        // 3. Verify it stored the value
        assertEquals(100, worker.getTimeUsed(), "Metric should update after manual addition");
        
        // 4. Verify Accumulation
        worker.addAndGetTimeUsed(50);
        assertEquals(150, worker.getTimeUsed(), "Metric should accumulate values");
    } 
    @Test
    public void testCompareTo() {
        TiredThread worker1 = new TiredThread(1, 1.0);
        TiredThread worker2 = new TiredThread(2, 1.0);

        // Initially equal
        assertEquals(0, worker1.compareTo(worker2));

        // Make Worker 1 tired
        worker1.addAndGetTimeUsed(100);
        
        // Worker 1 (100) > Worker 2 (0)
        // result > 0 means worker1 is "larger" (more tired)
        assertTrue(worker1.compareTo(worker2) > 0, "Worker with more fatigue should be 'greater' than fresh worker");

        // Make Worker 2 VERY tired
        worker2.addAndGetTimeUsed(500);
        
        // Worker 1 (100) < Worker 2 (500)
        // result < 0 means worker1 is "smaller" (less tired)
        assertTrue(worker1.compareTo(worker2) < 0, "Less tired worker should be 'smaller'");
    }
    @Test
    public void testShutdown_DrainsQueue() throws InterruptedException {
        TiredThread worker = new TiredThread(1, 1.0);
        worker.start();
        
        AtomicBoolean task2Ran = new AtomicBoolean(false);

        // 1. Submit Task 1 (Blocks the worker for 100ms)
        worker.newTask(() -> {
            try { Thread.sleep(100); } catch (InterruptedException e) {}
        });

        Thread.sleep(20);

        // 2. Submit Task 2 (Sits in the queue because worker is busy)
        worker.newTask(() -> task2Ran.set(true));

        // 3. Call Shutdown IMMEDIATELY
        // The worker is still busy with Task 1.
        // Task 2 is still in the queue.
        // Shutdown must NOT kill the worker until Task 2 is done.
        worker.shutdown();
        
        // 4. Wait for the worker to die naturally
        worker.join(2000); // Should finish in ~100ms

        // 5. Verify Task 2 actually ran
        assertTrue(task2Ran.get(), "Shutdown should allow pending tasks in the queue to finish");
        assertFalse(worker.isAlive(), "Thread should be dead after processing tasks");
    }
    @Test
    public void testShutdown_MultipleCalls() {
        TiredThread worker = new TiredThread(1, 1.0);
        worker.start();

        worker.shutdown();
        
        assertDoesNotThrow(() -> worker.shutdown());
        
        // Verify it eventually dies
        assertDoesNotThrow(() -> worker.join(1000));
        assertFalse(worker.isAlive(), "Worker should be dead, even after calling shutdown twice");
    }
}