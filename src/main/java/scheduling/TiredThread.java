package scheduling;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

public class TiredThread extends Thread implements Comparable<TiredThread> {
    //@INV: if (alive.get() == false) implies busy.get() == false
    //@INV: timeUsed.get() >= 0 && timeIdle.get() >= 0 && idleStartTime.get()>=0

    private static final Runnable POISON_PILL = () -> {}; // Special task to signal shutdown

    private final int id; // Worker index assigned by the executor
    private final double fatigueFactor; // Multiplier for fatigue calculation

    private final AtomicBoolean alive = new AtomicBoolean(true); // Indicates if the worker should keep running

    // Single-slot handoff queue; executor will put tasks here
    private final BlockingQueue<Runnable> handoff = new ArrayBlockingQueue<>(1);

    private final AtomicBoolean busy = new AtomicBoolean(false); // Indicates if the worker is currently executing a task

    private final AtomicLong timeUsed = new AtomicLong(0); // Total time spent executing tasks
    private final AtomicLong timeIdle = new AtomicLong(0); // Total time spent idle
    private final AtomicLong idleStartTime = new AtomicLong(0); // Timestamp when the worker became idle

    //@PRE: 0.5<=fatigueFactor<=1.5
    //@POST: trivial
    public TiredThread(int id, double fatigueFactor) {
        this.id = id;
        this.fatigueFactor = fatigueFactor;
        this.idleStartTime.set(System.nanoTime());
        setName(String.format("FF=%.2f", fatigueFactor));
    }

    //@PRE: none
    //@POST: trivial
    public int getWorkerId() {
        return id;
    }

    //@PRE: none
    //@POST: trivial
    public double getFatigue() {
        return fatigueFactor * timeUsed.get();
    }

    //@PRE: none
    //@POST: trivial
    public boolean isBusy() {
        return busy.get();
    }

    //@PRE: none
    //@POST: trivial
    public long getTimeUsed() {
        return timeUsed.get();
    }

    //@PRE: none
    //@POST: trivial
    public long getTimeIdle() {
        return timeIdle.get();
    }
    
    //@PRE: num>=0
    //@POST: @PRE(timeIdle.get()) + num ==  timeIdle.get()
    public void addAndGetTimeIdle(long num){
        timeIdle.addAndGet(num);
    }
    
    //@PRE: num>=0
    //@POST: @PRE(timeUsed.get()) + num ==  timeUsed.get()
    public void addAndGetTimeUsed(long num){
        timeUsed.addAndGet(num);
    }
    
    //@PRE: num>=0
    //@POST: trivial
    public void setIdleStartTime(long num){
        idleStartTime.set(num);
    }
    
    //@PRE: none
    //@POST: trivial
    public Long getIdleStartTime(){
        return idleStartTime.get();
    }

    /**
     * Assign a task to this worker.
     * This method is non-blocking: if the worker is not ready to accept a task,
     * it throws IllegalStateException.
     */

    //@PRE: task!=null
    //@PRE: alive.get() == true
    //@POST: handoff.contains(task) == true
    public void newTask(Runnable task){
       if (task == null){
        throw new IllegalArgumentException("task can't be null");
       } 
       if (!alive.get()) {
            throw new IllegalStateException("Thread is dead!");
        }
        handoff.add(task);
    }
    
    /**
     * Request this worker to stop after finishing current task.
     * Inserts a poison pill so the worker wakes up and exits.
     */
    
    //@PRE: none
    //@POST: alive.get() == false
    //@POST: if @PRE(alive.get()) == true then a POISON_PILL was inserted to handoff (only once)
    public void shutdown() {
        // idempotent: only the first call inserts the poison pill.
        // a second put() could block forever, since handoff has capacity 1 and the worker may already be gone
        if (!alive.compareAndSet(true, false)) {
            return;
        }
        try{
                handoff.put(POISON_PILL);
        }
        catch(InterruptedException e){
                e.printStackTrace();
                Thread.currentThread().interrupt();
        }
    }

    
    //@PRE: isBusy == false
    //@PRE: alive.get() == true
    //@POST: isBusy == false
    //@POST: alive.get() == false
    @Override
    public void run() {
       try {
        while (true) {
            // We are about to block. We rely on 'idleStartTime' 
            //    (which was set in the constructor or at the end of the previous loop).
            
            // Wait for work (BLOCKS HERE)
            Runnable task = handoff.take();

            // Check for Poison Pill
            if (task == POISON_PILL) {
                return; // Exit loop
            }

            // Do the work
            busy.set(true);
            
            //in case of task throws exception
            try {
                task.run();
            } catch (Exception e) {
                System.err.println("Task failed: " + e.getMessage());
            } finally {
                busy.set(false);
            }
        }

        } catch (InterruptedException e) {
        // If we were NOT busy, it means we were waiting at handoff.take()
            if (!busy.get()) {
                long now = System.nanoTime();
                timeIdle.addAndGet(now - idleStartTime.get());
            }
        // Standard restore interrupt
        Thread.currentThread().interrupt();
        }    
    }
    
    //@PRE: o != null
    //@POST: trivial
    @Override
    public int compareTo(TiredThread o) {
        if(o==null)
            throw new IllegalArgumentException("other thread is null");
        return Double.compare(this.getFatigue(), o.getFatigue());
    }

    //@PRE: none
    //@POST: trivial
    @Override
    public String toString() {
        // Convert nanoseconds to milliseconds for readability
        long usedMs = timeUsed.get() / 1_000_000;
        long idleMs = timeIdle.get() / 1_000_000;
        
        return String.format("[Worker #%d] Fatigue Factor: %.2f, Accumulated Fatigue: %.2f, Work Time: %d ms, Idle Time: %d ms",
                id, 
                fatigueFactor, 
                getFatigue(), 
                usedMs, 
                idleMs);
    } 
}