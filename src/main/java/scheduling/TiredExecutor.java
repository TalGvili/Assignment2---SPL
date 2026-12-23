package scheduling;

import java.util.concurrent.PriorityBlockingQueue;
import java.util.concurrent.atomic.AtomicInteger;

public class TiredExecutor {
    //@INV: workers.length > 0
    //@INV: idleMinHeap.size() <= workers.length 
    //@INV: 0<=inFlight<=workers.length

    private final TiredThread[] workers;
    private final PriorityBlockingQueue<TiredThread> idleMinHeap = new PriorityBlockingQueue<>();
    private final AtomicInteger inFlight = new AtomicInteger(0);

    //@PRE: numThreads > 0
    //@POST: workers.length == numThreads
    //@POST: workers.length == numThreads
    //@POST: for all i,j: workers[i].id != workers[j].id
    //@POST: for all i: workers[i] != null
    //@POST: idleMinHeap.size() == numThreads
    //@POST: for all i: worker[i] activated
    public TiredExecutor(int numThreads) {
        if (numThreads <= 0){
            throw new IllegalArgumentException("Invalid number of threads");
        }

        workers = new TiredThread[numThreads];
        for (int i = 0; i < numThreads; i++){
            TiredThread threadToAdd = new TiredThread(i, randonFatigueFactor()); //make thread with: 0.5<=fatigue factor<=1.5 
            workers[i] = threadToAdd;
            workers[i].start(); //if there are no tasks until thread operates run(), he will enter to blocked state because of take() function in TiredThread run() function.
            idleMinHeap.add(threadToAdd);
        }
    }
 
    //@PRE: task!=null 
    //@POST: Task successfully assigned to a worker (Worker is now busy)
    public void submit(Runnable task) {
        //according to the assignment instructions - "blocking if none are currently idle.."
        if (task == null){
            throw new IllegalArgumentException("Task can't be null");
        }
        try {
            //LAE is going to be blocked if idleMinHeap is empty
            TiredThread threadLeastFatigue = idleMinHeap.take();
            //increment number of tasks that are running at the moment
            inFlight.incrementAndGet();
            //The wrapper make an order that first we make the task, then after the task is finished, we decrement the number of tasks that are running at the moment, and then add back the TiredThread to queue (because is not busy)
            Runnable wrapper = ()-> {
                long startWork = System.nanoTime();
                try {
                    // We just woke up! Calculate how long we slept.
                    long now = System.nanoTime();
                    long idleDuration = now - threadLeastFatigue.getIdleStartTime();
                    threadLeastFatigue.addAndGetTimeIdle(idleDuration);
                    startWork = System.nanoTime();
                    task.run();
                } finally {
                    long endWork = System.nanoTime();
                    //Update work metrics
                    long workDuration = endWork - startWork;
                    threadLeastFatigue.addAndGetTimeUsed(workDuration);
                    
                    // 7. Reset idle timer for the NEXT wait
                    threadLeastFatigue.setIdleStartTime(System.nanoTime());
                    
                    //first we bring back the worker to the heap, in order to prevent situation which in flight = 0 (bacuse of decrement) and then we add the worker, a gap that we have 0 workers in heap and 0 in flight
                    idleMinHeap.add(threadLeastFatigue);
                    inFlight.decrementAndGet();
                    //according to Java, we have to use synchronized before we operate notifyAll(), otherwise in causes RunTime error.
                    synchronized(this){
                        if (inFlight.get() == 0){
                            notifyAll();
                        }
                    }
                }
            };
            try {
                threadLeastFatigue.newTask(wrapper);    
            } catch (IllegalStateException e) {
                inFlight.decrementAndGet();
                idleMinHeap.add(threadLeastFatigue); // if something went wrong and exception was thrown, we should return worker back to heap
                throw e;
            }
            
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    //@PRE: tasks != null
    //@PRE: tasks does not contain null elements
    //@POST: inFlight.get() == 0 (All submitted tasks are completed)
    public void submitAll(Iterable<Runnable> tasks) {
        // submit tasks one by one and wait untill all finish
        if (tasks == null){
            throw new IllegalArgumentException("Tasks can't be null");
        }
        for (Runnable task:tasks){
            if (task == null){
                throw new IllegalArgumentException("Task can't be null");
            }
            submit(task);
        }
        //we need to synchronized before wait(), because it prevents situation which we have 1 task, that makes notify all before main thread operates wait(), that cause main thread stuck on wait() with nobody that can notify to it.  
        synchronized(this){
            while (inFlight.get()> 0) {
                try {
                    //releases lock
                    wait();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }
    }

    //@PRE: none 
    //@POST: for all i : workers[i].isAlive == false
    public void shutdown() throws InterruptedException {
        for (int i = 0; i < workers.length; i++){
            workers[i].shutdown();
        }
    }

    
    //@PRE: none 
    //@POST: Result != null
    public synchronized String getWorkerReport() {
        StringBuilder sb = new StringBuilder(); // StringBuilder
        
        for (int i = 0; i < workers.length; i++) {
            sb.append(workers[i].toString()); // Adding the text
            sb.append("\n"); // Maked new line for a new worker
        }
        
        return sb.toString();
    }

    //@PRE: none 
    //@POST: trivial
    private double randonFatigueFactor(){
        return 0.5 + Math.random();
    }
}
