package memory;
import org.junit.jupiter.api.Test; 
import static org.junit.jupiter.api.Assertions.*;

public class SharedMatrixTest {

    @Test
    public void testConstructor_ValidInput(){
        SharedMatrix m1 = new SharedMatrix(new double[][] {{1,0},
                                                           {2,3}}); 
    
        assertAll("Vector initialazation logic and safety check ", 
        //situation 1 - matrix == null
        () -> assertThrows(IllegalArgumentException.class, () -> new SharedMatrix(null), "Null matrix should throw"),
        //situation 2 - exists i: matrix[i] != null
        () -> assertThrows(IllegalArgumentException.class, () -> new SharedMatrix(new double [][] {{0,1},null}), "Null vector (in matrix) should throw"),
        //situation 3 - exists i,j: matrix[i].length != matrix[j].length
        () -> assertThrows(IllegalArgumentException.class, () -> new SharedMatrix(new double [][] {{0,1},{},{1,2,3}}), "Not a rectangle should throw"),
        //situation 4 - value check
        () -> assertEquals(2, m1.get(0).length(), "Length Check"),
        () -> assertEquals(2, m1.get(1).length(), "Length Check"),
        () -> assertEquals(VectorOrientation.ROW_MAJOR, m1.get(0).getOrientation(), "Orientation Check"),
        () -> assertEquals(VectorOrientation.ROW_MAJOR, m1.get(1).getOrientation(), "Orientation Check"),
        () -> assertEquals(1.0, m1.get(0).get(0), "Values Check"),
        () -> assertEquals(0, m1.get(0).get(1), "Values Check"),
        () -> assertEquals(2.0, m1.get(1).get(0), "Values Check"),
        () -> assertEquals(3.0, m1.get(1).get(1), "Values Check")
        );
    }

        @Test
    public void testDefaultConstructor_ValidInput(){
        SharedMatrix m1 = new SharedMatrix(); 
    
        assertAll("Vector initialazation logic and safety check ", 
        //situation 1 - value check
        () -> assertEquals(0, m1.length(), "Length Check")
        );
    }

    @Test
    public void testFunction_loadRowMajorValidInput(){
        SharedMatrix m1 = new SharedMatrix(); 
        m1.loadRowMajor(new double[][] {{1,0},
                                        {2,3}});
    
        assertAll("Vector initialazation logic and safety check ", 
        //situation 1 - matrix == null
        () -> assertThrows(IllegalArgumentException.class, () -> m1.loadRowMajor(null), "Null matrix should throw"),
        //situation 2 - exists i: matrix[i] != null
        () -> assertThrows(IllegalArgumentException.class, () -> m1.loadRowMajor(new double [][] {{0,1},null}), "Null vector (in matrix) should throw"),
        //situation 3 - exists i,j: matrix[i].length != matrix[j].length
        () -> assertThrows(IllegalArgumentException.class, () -> m1.loadRowMajor(new double [][] {{0,1},{},{1,2,3}}), "Not a rectangle should throw"),
        //situation 4 - value check
        () -> assertEquals(2, m1.get(0).length(), "Length Check"),
        () -> assertEquals(2, m1.get(1).length(), "Length Check"),
        () -> assertEquals(VectorOrientation.ROW_MAJOR, m1.get(0).getOrientation(), "Orientation Check"),
        () -> assertEquals(VectorOrientation.ROW_MAJOR, m1.get(1).getOrientation(), "Orientation Check"),
        () -> assertEquals(1.0, m1.get(0).get(0), "Values Check"),
        () -> assertEquals(0, m1.get(0).get(1), "Values Check"),
        () -> assertEquals(2.0, m1.get(1).get(0), "Values Check"),
        () -> assertEquals(3.0, m1.get(1).get(1), "Values Check")
        );
    }
    
    @Test
    public void testFunction_loadRowMajorConcurentValidInput() throws Exception {
        SharedMatrix m1 = new SharedMatrix(new double[][] {{4,5},
                                                           {6,7}}); 


        
        
        // Objects to synchronized
        final Object startLock = new Object();
        final boolean[] isReady = {false};
        
        Runnable waitForStart = ()-> {
            synchronized(startLock){
                while (!isReady[0]) {
                    try {
                        startLock.wait();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }
            }
        };


        Runnable writerTask = () -> {
            waitForStart.run(); 
            m1.loadRowMajor(new double[][] {{1,0}, {2,3}});
        };


        java.util.concurrent.Callable<Double> task1 = () -> { waitForStart.run(); return m1.get(0).get(0);};
        java.util.concurrent.Callable<Double> task2 = () -> { waitForStart.run(); return m1.get(0).get(1); };
        java.util.concurrent.Callable<Double> task3 = () -> { waitForStart.run(); return m1.get(1).get(0); };
        java.util.concurrent.Callable<Double> task4 = () -> { waitForStart.run(); return m1.get(1).get(1); };
        
        Thread writerThread = new Thread(writerTask);
        java.util.concurrent.FutureTask<Double> future1 = new java.util.concurrent.FutureTask<>(task1);
        java.util.concurrent.FutureTask<Double> future2 = new java.util.concurrent.FutureTask<>(task2);
        java.util.concurrent.FutureTask<Double> future3 = new java.util.concurrent.FutureTask<>(task3);
        java.util.concurrent.FutureTask<Double> future4 = new java.util.concurrent.FutureTask<>(task4);
        
        writerThread.start();
        new Thread(future1).start();
        new Thread(future2).start();
        new Thread(future3).start();
        new Thread(future4).start();

        Thread.sleep(100);
        synchronized (startLock){
            isReady[0] = true;
            startLock.notifyAll();
        }

        double result1 = future1.get();
        double result2 = future2.get();
        double result3 = future3.get();
        double result4 = future4.get();

        writerThread.join();
        
        assertAll("Concurrent Callable loadRowMajor function check", 
        () -> assertTrue(result1 == 4 || result1 == 1 , "Values Check (0,0)"), 
        () -> assertTrue(result2 == 5 || result2 == 0 , "Values Check (0,1)"), 
        () -> assertTrue(result3 == 2 || result3 == 6 , "Values Check (1,0)"), 
        () -> assertTrue(result4 == 3 || result4 == 7 , "Values Check (1,1)")
        );
    }

    @Test
    public void testFunction_loadColumnMajorValidInput(){
        SharedMatrix m1 = new SharedMatrix(); 
        SharedMatrix m2 = new SharedMatrix(); 
        m1.loadColumnMajor(new double[][] {{1,0},
                                        {2,3}});

        m2.loadColumnMajor(new double[][] {{1,0,4},
                                        {2,3,7}});
    
        assertAll("Vector initialazation logic and safety check ", 
        //situation 1 - matrix == null
        () -> assertThrows(IllegalArgumentException.class, () -> m1.loadColumnMajor(null), "Null matrix should throw"),
        //situation 2 - exists i: matrix[i] != null
        () -> assertThrows(IllegalArgumentException.class, () -> m1.loadColumnMajor(new double [][] {{0,1},null}), "Null vector (in matrix) should throw"),
        //situation 3 - exists i,j: matrix[i].length != matrix[j].length
        () -> assertThrows(IllegalArgumentException.class, () -> m1.loadColumnMajor(new double [][] {{0,1},{},{1,2,3}}), "Not a rectangle should throw"),
        //situation 4 - value check
        () -> assertEquals(2, m1.get(0).length(), "Length Check"),
        () -> assertEquals(2, m1.get(1).length(), "Length Check"),
        () -> assertEquals(VectorOrientation.COLUMN_MAJOR, m1.get(0).getOrientation(), "Orientation Check"),
        () -> assertEquals(VectorOrientation.COLUMN_MAJOR, m1.get(1).getOrientation(), "Orientation Check"),
        () -> assertEquals(1.0, m1.get(0).get(0), "Values Check"),
        () -> assertEquals(2.0, m1.get(0).get(1), "Values Check"),
        () -> assertEquals(0, m1.get(1).get(0), "Values Check"),
        () -> assertEquals(3.0, m1.get(1).get(1), "Values Check"),
            
        //situation 5 - value check
        () -> assertEquals(3, m2.length(), "Number of vectors Check"),
        () -> assertEquals(2, m2.get(0).length(), "Length Check"),
        () -> assertEquals(2, m2.get(1).length(), "Length Check"),
        () -> assertEquals(2, m2.get(1).length(), "Length Check"),
        () -> assertEquals(VectorOrientation.COLUMN_MAJOR, m2.get(0).getOrientation(), "Orientation Check"),
        () -> assertEquals(VectorOrientation.COLUMN_MAJOR, m2.get(1).getOrientation(), "Orientation Check"),
        () -> assertEquals(VectorOrientation.COLUMN_MAJOR, m2.get(2).getOrientation(), "Orientation Check"),
        () -> assertEquals(1.0, m2.get(0).get(0), "Values Check"),
        () -> assertEquals(2.0, m2.get(0).get(1), "Values Check"),
        () -> assertEquals(0, m2.get(1).get(0), "Values Check"),
        () -> assertEquals(3.0, m2.get(1).get(1), "Values Check"),
        () -> assertEquals(4, m2.get(2).get(0), "Values Check"),
        () -> assertEquals(7.0, m2.get(2).get(1), "Values Check")
    
    );
    }

    @Test
    public void testFunction_loadColumnMajorConcurentValidInput() throws Exception{
        SharedMatrix m1 = new SharedMatrix(new double[][] {{4,5},
                                                           {6,7}}); 


        
        
        // Objects to synchronized
        final Object startLock = new Object();
        final boolean[] isReady = {false};
        
        Runnable waitForStart = ()-> {
            synchronized(startLock){
                while (!isReady[0]) {
                    try {
                        startLock.wait();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }
            }
        };


        Runnable writerTask = () -> {
            waitForStart.run(); 
            m1.loadColumnMajor(new double[][] {{1,0}, {2,3}});
        };


        java.util.concurrent.Callable<Double> task1 = () -> { waitForStart.run(); return m1.get(0).get(0);};
        java.util.concurrent.Callable<Double> task2 = () -> { waitForStart.run(); return m1.get(0).get(1); };
        java.util.concurrent.Callable<Double> task3 = () -> { waitForStart.run(); return m1.get(1).get(0); };
        java.util.concurrent.Callable<Double> task4 = () -> { waitForStart.run(); return m1.get(1).get(1); };
        
        Thread writerThread = new Thread(writerTask);
        java.util.concurrent.FutureTask<Double> future1 = new java.util.concurrent.FutureTask<>(task1);
        java.util.concurrent.FutureTask<Double> future2 = new java.util.concurrent.FutureTask<>(task2);
        java.util.concurrent.FutureTask<Double> future3 = new java.util.concurrent.FutureTask<>(task3);
        java.util.concurrent.FutureTask<Double> future4 = new java.util.concurrent.FutureTask<>(task4);
        
        writerThread.start();
        new Thread(future1).start();
        new Thread(future2).start();
        new Thread(future3).start();
        new Thread(future4).start();

        Thread.sleep(100);
        synchronized (startLock){
            isReady[0] = true;
            startLock.notifyAll();
        }

        double result1 = future1.get();
        double result2 = future2.get();
        double result3 = future3.get();
        double result4 = future4.get();

        writerThread.join();
        
        assertAll("Concurrent Callable loadColumnMajor function check", 
        () -> assertTrue(result1 == 4 || result1 == 1 , "Values Check (0,0)"), 
        () -> assertTrue(result2 == 5 || result2 == 2 , "Values Check (0,1)"), 
        () -> assertTrue(result3 == 6 || result3 == 0 , "Values Check (1,0)"), 
        () -> assertTrue(result4 == 7 || result4 == 3 , "Values Check (1,1)")
        );
    }

    @Test
    public void testFunction_readRowMajorValidInput() {
        SharedMatrix rowMatrix = new SharedMatrix();
        SharedMatrix colMatrix = new SharedMatrix();
        SharedMatrix emptyMatrix = new SharedMatrix(); 

        // Input 1: Standard 2x3 Matrix
        double[][] rowData = {
            {1.0, 2.0, 3.0},
            {4.0, 5.0, 6.0}
        };

        // Input 2: 2 Vectors of length 3 (Columns)
        // This effectively represents a 3x2 matrix
        double[][] colData = {
            {10.0, 20.0, 30.0}, 
            {40.0, 50.0, 60.0}
        };

        // Loading data
        rowMatrix.loadRowMajor(rowData);
        colMatrix.loadColumnMajor(colData);

        // Execute function
        double[][] resRow = rowMatrix.readRowMajor();
        double[][] resCol = colMatrix.readRowMajor(); 
        double[][] resEmpty = emptyMatrix.readRowMajor(); 

        assertAll("readRowMajor Logic & Safety Checks",
            
            // --- Situation 1: Safety Check ---
            () -> assertEquals(0,resEmpty.length, "Empty matrix should throw exception"),
            // --- Situation 2: Row Major (Dimensions preserved: 2x3) ---
            () -> assertEquals(2, resRow.length, "RowMatrix: Height check"),
            () -> assertEquals(3, resRow[0].length, "RowMatrix: Width check"),
            () -> assertEquals(1.0, resRow[0][0], "RowMatrix: Value check [0][0]"),
            () -> assertEquals(6.0, resRow[1][2], "RowMatrix: Value check [1][2]"),

            // --- Situation 3: Column Major (Dimensions flipped: 3x2) ---
            // Input was 2 arrays of size 3. Output becomes 3 rows of size 2.
            () -> assertEquals(2, resCol.length, "ColMatrix: Height check (Should be 2)"),
            () -> assertEquals(3, resCol[0].length, "ColMatrix: Width check (Should be 3)"),
            // Value Mapping Check: Matrix[Row][Col] == Vector[Col][Row]
            () -> assertEquals(10.0, resCol[0][0], "ColMatrix: Value [0][0]"),
            () -> assertEquals(20.0, resCol[0][1], "ColMatrix: Value [0][1]"),
            () -> assertEquals(60.0, resCol[1][2], "ColMatrix: Value [1][2]")
        );
    }
    

    @Test
    public void testFunction_readRowMajorConcurentValidInput() throws Exception {
        // 1. Setup: Matrix with initial values (all 10.0)
        SharedMatrix matrix = new SharedMatrix(new double[][] {{10, 10}, {10, 10}});

        // Synchronization objects for simultaneous start
        final Object startLock = new Object();
        final boolean[] isReady = {false};

        // Writer task: Changes everything to 20.0
        // (Using loadColumnMajor to force a heavy write operation across vectors)
        Runnable writerTask = () -> {
            synchronized (startLock) {
                while (!isReady[0]) {
                    try { startLock.wait(); } catch (InterruptedException e) {}
                }
            }
            // Perform modification that requires write locks
            matrix.loadColumnMajor(new double[][] {{20, 20}, {20, 20}});
        };

        // Reader task: Reads the entire matrix snapshot at once
        java.util.concurrent.Callable<double[][]> readerTask = () -> {
            synchronized (startLock) {
                while (!isReady[0]) {
                    try { startLock.wait(); } catch (InterruptedException e) {}
                }
            }
            // The real test: Is this operation atomic?
            // It should capture either the full "before" state or full "after" state.
            return matrix.readRowMajor();
        };

        // Initialize threads
        Thread writerThread = new Thread(writerTask);
        java.util.concurrent.FutureTask<double[][]> readerFuture = new java.util.concurrent.FutureTask<>(readerTask);
        Thread readerThread = new Thread(readerFuture);

        writerThread.start();
        readerThread.start();

        // Trigger start
        Thread.sleep(50); // Ensure all threads reached the wait state
        synchronized (startLock) {
            isReady[0] = true;
            startLock.notifyAll();
        }

        // Wait for completion
        writerThread.join();
        readerThread.join();
        
        // Get the result from the reader
        double[][] result = readerFuture.get();

        // We check the first and the last elements.
        // If readRowMajor is atomic, they MUST be identical.
        // We cannot have a state where one is 10 and the other is 20 (mixed state).
        
        double val00 = result[0][0];
        double val11 = result[1][1];

        // 1. Verify valid values (either old or new)
        assertTrue(val00 == 10 || val00 == 20, "Value (0,0) must be 10 (old) or 20 (new)");
        
        // 2. Verify Atomicity/Consistency
        assertEquals(val00, val11, "Matrix Snapshot is inconsistent! Mixed old and new values detected.");
    }

    @Test
    public void testGetFunction_ValidInput() {
        SharedMatrix rowMatrix = new SharedMatrix();
        SharedMatrix colMatrix = new SharedMatrix();
        SharedMatrix emptyMatrix = new SharedMatrix(); 

        // Input 1: Standard 2x3 Matrix
        double[][] rowData = {
            {1.0, 2.0, 3.0},
            {4.0, 5.0, 6.0}
        };

        // Input 2: 2 Vectors of length 3 (Columns)
        // This effectively represents a 3x2 matrix
        double[][] colData = {
            {10.0, 20.0, 30.0}, 
            {40.0, 50.0, 60.0}
        };
        
        // Loading data
        rowMatrix.loadRowMajor(rowData);
        colMatrix.loadColumnMajor(colData);

        assertAll("get Logic & Safety Checks",
            
            // --- Situation 1: Safety Check ---
            () -> assertThrows(IllegalArgumentException.class, ()->rowMatrix.get(3) , "Invalid index should throw exception"),
            () -> assertThrows(IllegalArgumentException.class, ()->emptyMatrix.get(0) , "Invalid index should throw exception"),
            () -> assertThrows(IllegalArgumentException.class, ()->colMatrix.get(4) , "Invalid index should throw exception"),
            // --- Situation 2 - value check
            () -> assertEquals(1, rowMatrix.get(0).get(0), "RowMatrix: Value check"),
            () -> assertEquals(5, rowMatrix.get(1).get(1), "RowMatrix: Value check"),
            () -> assertEquals(40, colMatrix.get(0).get(1), "RowMatrix: Value check"),
            () -> assertEquals(20, colMatrix.get(1).get(0), "RowMatrix: Value check"),
            () -> assertEquals(60, colMatrix.get(2).get(1), "RowMatrix: Value check")
        );
    }

    @Test
    public void testLengthAndOrientationFunction_ValidInput() {
        SharedMatrix rowMatrix = new SharedMatrix();
        SharedMatrix colMatrix = new SharedMatrix();
        SharedMatrix emptyMatrix = new SharedMatrix(); 

        // Input 1: Standard 2x3 Matrix
        double[][] rowData = {
            {1.0, 2.0, 3.0},
            {4.0, 5.0, 6.0}
        };

        // Input 2: 2 Vectors of length 3 (Columns)
        // This effectively represents a 3x2 matrix
        double[][] colData = {
            {10.0, 20.0, 30.0}, 
            {40.0, 50.0, 60.0}
        };
        
        // Loading data
        rowMatrix.loadRowMajor(rowData);
        colMatrix.loadColumnMajor(colData);

        assertAll("get Logic & Safety Checks",
            
            // --- Situation 1: Safety Check ---
            () -> assertEquals(null, emptyMatrix.getOrientation(), "EmptyMatrix: Orientation value check"),
            // --- Situation 2 - value check
            () -> assertEquals(VectorOrientation.ROW_MAJOR, rowMatrix.getOrientation(), "RowMatrix: Orientation value check"),
            () -> assertEquals(VectorOrientation.COLUMN_MAJOR, colMatrix.getOrientation(), "colMatrix: Orientation value check"),
            () -> assertEquals(0, emptyMatrix.length(), "EmptyMatrix: Length value check"),
            () -> assertEquals(2, rowMatrix.length(), "RowMatrix: Length value check"),
            () -> assertEquals(3, colMatrix.length(), "ColMatrix: Length value check")
        );
    }

    private void bubbleSort (SharedVector[] sortedVecs){
        for (int i = 0; i < sortedVecs.length - 1; i++) {
            for (int j = 0; j < sortedVecs.length - 1 - i; j++) {
                // Compare based on the object's Identity Hash Code
                int h1 = System.identityHashCode(sortedVecs[j]);
                int h2 = System.identityHashCode(sortedVecs[j + 1]);

                if (h1 > h2) {
                    // Swap elements
                    SharedVector temp = sortedVecs[j];
                    sortedVecs[j] = sortedVecs[j + 1];
                    sortedVecs[j + 1] = temp;
                }
            }
        }
    }

    @Test
    public void testBubbleSortFunction_ValidInput() {
        SharedVector vector1 = new SharedVector(new double[] {1,2,3}, VectorOrientation.ROW_MAJOR);
        SharedVector vector2 = new SharedVector(new double[] {1,2,3}, VectorOrientation.COLUMN_MAJOR);
        SharedVector vector3 = new SharedVector(new double[] {1,1}, VectorOrientation.ROW_MAJOR);
        SharedVector vector4 = new SharedVector(new double[] {5}, VectorOrientation.ROW_MAJOR);


        SharedVector [] vectors = new SharedVector[] {vector1, vector2, vector3, vector4};
        bubbleSort(vectors);

        assertAll("get Logic & Safety Checks",
            // --- Situation 1 - value check
            () -> assertTrue((System.identityHashCode(vectors[0]) <= System.identityHashCode(vectors[1])) &&
             (System.identityHashCode(vectors[1]) <= System.identityHashCode(vectors[2])) && 
             (System.identityHashCode(vectors[2]) <= System.identityHashCode(vectors[3])),
             "Vectors should be sorted by identity hash code")
        );
    }

    //involving read and write lock with readRowMajor() that reads and loadRoadMajor() that writes
    @Test
    public void testStress_DeadlockFreedom_Integration() throws InterruptedException {
        // 1. Setup: Create a matrix with enough vectors to cause contention
        // A 50x50 matrix creates 50 SharedVector objects.
        double[][] initialData = new double[50][50]; 
        SharedMatrix matrix = new SharedMatrix(initialData);
        
        // 2. Control Flags
        // 'running' stops the threads after the test duration.
        // 'opsCount' tracks progress. If this stops increasing, we have a deadlock.
        java.util.concurrent.atomic.AtomicBoolean running = new java.util.concurrent.atomic.AtomicBoolean(true);
        java.util.concurrent.atomic.AtomicInteger opsCount = new java.util.concurrent.atomic.AtomicInteger(0);

        // 3. Thread A: The "Reader"
        // This thread forces the system to acquire READ locks on ALL vectors.
        // It triggers: acquireAllVectorReadLocks() -> bubbleSort()
        Thread readerThread = new Thread(() -> {
            while (running.get()) {
                // Critical Section: Locks all vectors for reading
                matrix.readRowMajor(); 
                opsCount.incrementAndGet();
                
                // Small yield to increase context-switching unpredictability
                Thread.yield(); 
            }
        });

        // 4. Thread B: The "Writer"
        // This thread forces the system to acquire WRITE locks on ALL vectors.
        // It triggers: acquireAllVectorWriteLocks() -> bubbleSort()
        // Note: We use loadRowMajor to trigger the write locks.
        Thread writerThread = new Thread(() -> {
            while (running.get()) {
                // Critical Section: Locks all vectors for writing
                matrix.loadRowMajor(initialData);
                opsCount.incrementAndGet();
                
                Thread.yield();
            }
        });

        // 5. Execution
        readerThread.start();
        writerThread.start();

        // 6. Stress Phase
        // Let them fight for resources for 200ms. 
        // If sorting is broken, a deadlock will likely occur instantly (within < 10ms).
        Thread.sleep(200);
        
        // 7. Shutdown
        running.set(false);
        
        // 8. Wait for threads to finish
        // If a deadlock occurred, these join() calls would hang forever (or until timeout).
        readerThread.join(1000); 
        writerThread.join(1000);

        // 9. Verification
        // If opsCount is > 0, it means the threads managed to work without getting stuck.
        // Also, if threads were stuck, join() might have timed out (though here we assert work was done).
        assertTrue(opsCount.get() > 0, "Threads should complete operations. If 0, potential Deadlock occurred.");
    }
}
