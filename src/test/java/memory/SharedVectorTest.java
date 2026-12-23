package memory;
import org.junit.jupiter.api.Test; 
import static org.junit.jupiter.api.Assertions.*;

public class SharedVectorTest {
    
    @Test
    public void testConstructor_ValidInput(){
    SharedVector v1 = new SharedVector(new double[]{-1,2,8,11.3}, VectorOrientation.ROW_MAJOR);
    SharedVector v2 = new SharedVector(new double[]{-0.2}, VectorOrientation.COLUMN_MAJOR);
    
    assertAll("Vector initialazation logic and safety check ", 
    //situation 1 - orientation =  null
    () -> assertThrows(IllegalArgumentException.class, () -> new SharedVector(new double[]{2,3}, null), "Null orientation should throw"),
    //situation 2 - vector = null 
    () -> assertThrows(IllegalArgumentException.class, () -> new SharedVector(null, VectorOrientation.ROW_MAJOR), "Null vector should throw"),
    //situation 3 - vector.length = 0
    () -> assertThrows(IllegalArgumentException.class, () -> new SharedVector(new double[]{}, VectorOrientation.ROW_MAJOR), "Empty (length = 0) vector should throw"),
    //situation 4 - value check
    () -> assertEquals(4, v1.length(), "Length Check"),
    () -> assertEquals(VectorOrientation.ROW_MAJOR, v1.getOrientation(), "Orientation Check"),
    () -> assertEquals(-1.0, v1.get(0), "Values Check"),
    () -> assertEquals(2.0, v1.get(1), "Values Check"),
    () -> assertEquals(8.0, v1.get(2), "Values Check"),
    () -> assertEquals(11.3, v1.get(3), "Values Check"),
    //situation 5 - value check
    () -> assertEquals(1, v2.length(), "Length Check"),
    () -> assertEquals(VectorOrientation.COLUMN_MAJOR, v2.getOrientation(), "Orientation Check"),
    () -> assertEquals(-0.2, v2.get(0), "Values Check")
    );
    }

    @Test
    public void testFunction_getValidInput(){
        SharedVector v1 = new SharedVector(new double[]{-1,2,8,11.3}, VectorOrientation.ROW_MAJOR);
        SharedVector v2 = new SharedVector(new double[]{-0.2}, VectorOrientation.COLUMN_MAJOR);
        
        assertAll("Vector get function logic and safety check ", 
        //situation 1 - negative index
        () -> assertThrows(IllegalArgumentException.class, () -> v1.get(-1), "Invalid index should throw"), 
        //situation 2 - out of bounds index
        () -> assertThrows(IllegalArgumentException.class, () -> v1.get(4), "Invalid index should throw"), 
        () -> assertThrows(IllegalArgumentException.class, () -> v2.get(100000), "Invalid index should throw"), 
        //situation 3 - value check
        () -> assertEquals(11.3, v1.get(3), "Values Check"), 
        () -> assertEquals(-1, v1.get(0), "Values Check"), 
        () -> assertEquals(-0.2, v2.get(0), "Values Check")
        );
    }
    
    //2 thraeds are readind simulteniously
    @Test
    public void testFunction_getConcurrrentValidInput(){
        SharedVector v1 = new SharedVector(new double[]{-1,2,8,11.3}, VectorOrientation.ROW_MAJOR);
        java.util.concurrent.Callable<Double> task1 = () -> v1.get(0);
        java.util.concurrent.Callable<Double> task2 = () -> v1.get(2);
        java.util.concurrent.FutureTask<Double> future1 = new java.util.concurrent.FutureTask<>(task1);
        java.util.concurrent.FutureTask<Double> future2 = new java.util.concurrent.FutureTask<>(task2);
        new Thread(future1).start();
        new Thread(future2).start();
        assertAll("Concurrent Callable get function check", 
        () -> assertEquals(-1.0, future1.get(), "Values Check"), 
        () -> assertEquals(8.0, future2.get(), "Values Check")
        );
    }
    
    @Test
    public void testFunction_lengthValidInput(){
        SharedVector v1 = new SharedVector(new double[]{-1,2,8,11.3}, VectorOrientation.ROW_MAJOR);
        SharedVector v2 = new SharedVector(new double[]{-0.2}, VectorOrientation.COLUMN_MAJOR);

        assertAll("Vector length function logic and safety check ", 
        //situation 1 - value check
        () -> assertEquals(4, v1.length(), "Values Check"), 
        () -> assertEquals(1, v2.length(), "Values Check")
        );
    }

    @Test
    public void testFunction_orientationValidInput(){
        SharedVector v1 = new SharedVector(new double[]{-1,2,8,11.3}, VectorOrientation.ROW_MAJOR);
        SharedVector v2 = new SharedVector(new double[]{-0.2}, VectorOrientation.COLUMN_MAJOR);

        assertAll("Vector orientation function logic and safety check ", 
        //situation 1 - value check
        () -> assertEquals(VectorOrientation.ROW_MAJOR, v1.getOrientation(), "Values Check"), 
        () -> assertEquals(VectorOrientation.COLUMN_MAJOR, v2.getOrientation(), "Values Check")
        );
    }
        @Test
    public void testFunction_orientationConcurrrentValidInput(){
        SharedVector v1 = new SharedVector(new double[]{-1,2,8,11.3}, VectorOrientation.ROW_MAJOR);
        java.util.concurrent.Callable<VectorOrientation> task1 = () -> v1.getOrientation();
        java.util.concurrent.Callable<VectorOrientation> task2 = () -> v1.getOrientation();
        java.util.concurrent.FutureTask<VectorOrientation> future1 = new java.util.concurrent.FutureTask<>(task1);
        java.util.concurrent.FutureTask<VectorOrientation> future2 = new java.util.concurrent.FutureTask<>(task2);
        new Thread(future1).start();
        new Thread(future2).start();
        assertAll("Concurrent Callable orientation function check", 
        () -> assertEquals(VectorOrientation.ROW_MAJOR, future1.get(), "Values Check"), 
        () -> assertEquals(VectorOrientation.ROW_MAJOR, future2.get(), "Values Check")
        );
    }

    @Test
    public void testFunction_transposeValidInput(){
        SharedVector v1 = new SharedVector(new double[]{-1,2,8,11.3}, VectorOrientation.ROW_MAJOR);
        SharedVector v2 = new SharedVector(new double[]{-0.2}, VectorOrientation.COLUMN_MAJOR);
        v1.transpose();
        v2.transpose();
        assertAll("Vector orientation function logic and safety check ", 
        //situation 1 - value check
        () -> assertEquals(VectorOrientation.COLUMN_MAJOR, v1.getOrientation(), "Orientation Change Check"), 
        () -> assertEquals(VectorOrientation.ROW_MAJOR, v2.getOrientation(), "Orientation Change Check"), 
        () -> assertEquals(11.3, v1.get(3), "Values don't Change Check"), 
        () -> assertEquals(-0.2, v2.get(0), "Values don't Change Check")
        );
        //situation 2 - value check - transpose twice
        v1.transpose();
        assertAll("Vector orientation function logic and safety check ", 
        () -> assertEquals(VectorOrientation.ROW_MAJOR, v1.getOrientation(), "Orientation Change Twice Check")); 
    }

    @Test
    public void testFunction_transposeConcurrrentValidInput() throws Exception {
        SharedVector v1 = new SharedVector(new double[]{-1,2,8,11.3}, VectorOrientation.ROW_MAJOR);
        Runnable writerTask = () -> v1.transpose();
        java.util.concurrent.Callable<VectorOrientation> readerTask = () -> v1.getOrientation();

        Thread writerThread = new Thread(writerTask);
        java.util.concurrent.FutureTask<VectorOrientation> readerFuture = new java.util.concurrent.FutureTask<>(readerTask);
        Thread readerThread = new Thread(readerFuture);
        
        writerThread.start();
        readerThread.start();
        VectorOrientation result = readerFuture.get();
        writerThread.join();
        
        assertAll("Concurrent Transpose Check",
            () -> assertTrue(result == VectorOrientation.ROW_MAJOR || result == VectorOrientation.COLUMN_MAJOR, 
                             "Orientation must be valid state"),
            
            () -> assertEquals(VectorOrientation.COLUMN_MAJOR, v1.getOrientation(), "Final state should be transposed")
        );
    }

    @Test
    public void testFunction_addValidInput(){
        SharedVector v1 = new SharedVector(new double[]{-1,2,8,11.3}, VectorOrientation.ROW_MAJOR);
        SharedVector v4 = new SharedVector(new double[]{-1,5,7.3}, VectorOrientation.ROW_MAJOR); //different length
        SharedVector v5 = new SharedVector(new double[]{-1, 5, 7.3, 0}, VectorOrientation.COLUMN_MAJOR); //different orientation
        SharedVector v6 = new SharedVector(new double[]{0, 5.1, 1, 2.7}, VectorOrientation.ROW_MAJOR); //correct details
        SharedVector v7 = new SharedVector(new double[]{-1,2,8,11.3}, VectorOrientation.ROW_MAJOR);
        SharedVector v8 = new SharedVector(new double[]{5.1}, VectorOrientation.ROW_MAJOR); //correct details
        SharedVector v9 = new SharedVector(new double[]{-1}, VectorOrientation.COLUMN_MAJOR);

        assertAll("Vector add function logic and safety check ", 
        //situation 1 - other vector == null
        () -> assertThrows(IllegalArgumentException.class, () -> v1.add(null), "Null vector should throw"),
        //situation 2 - Dimensions Check - other vector.length != other.length
        () -> assertThrows(IllegalArgumentException.class, () -> v1.add(v4), "Different lengths should throw"),
        //situation 3 - other vector.getOrientation() != other.getOrientation()
        () -> assertThrows(IllegalArgumentException.class, () -> v1.add(v5), "Different orientation should throw")
        );
        
        //situation 4 - value check 2 vectors
        v1.add(v6);
        assertAll("Vector add function between 2 value check ", 
        () -> assertEquals(-1.0, v1.get(0), "Value [0] Check"), 
        () -> assertEquals(7.1, v1.get(1), "Value [1] Check"),  
        () -> assertEquals(9.0, v1.get(2), "Value [2] Check"),  
        () -> assertEquals(14.0, v1.get(3), "Value [3] Check")
        );

        // situation 5 - this == other
        v7.add(v7);
        assertAll("Vector add function between same vector (this == other) value check ", 
        () -> assertEquals(-2.0, v7.get(0), "Value [0] Check"), 
        () -> assertEquals(4, v7.get(1), "Value [1] Check"),  
        () -> assertEquals(16.0, v7.get(2), "Value [2] Check"),  
        () -> assertEquals(22.6, v7.get(3), "Value [3] Check")
        );

        //situation 6 - length = 1 && this.getOrientation() != other.getOrientation()
        v8.add(v9);
        assertAll("add function between 2 vector (this.length() == other.length()) && this.getOrientation() != other.getOrientation()", 
        () -> assertEquals(4.1, v8.get(0), "Value [0] Check")
        );
    }

    @Test
    public void testFunction_addConcurrrentValidInput() throws Exception {
        SharedVector v1 = new SharedVector(new double[]{-1,2,8,11.3}, VectorOrientation.ROW_MAJOR);
        SharedVector v2 = new SharedVector(new double[]{2.1, 5.1, 1, -12.3}, VectorOrientation.ROW_MAJOR); //correct details
        //situation 1 - regular concurrent add
        Runnable writerTask = () -> v1.add(v2);
        java.util.concurrent.Callable<Double> readerTaskIndex0 = () -> v1.get(0);
        java.util.concurrent.Callable<Double> readerTaskIndex1 = () -> v1.get(1);
        java.util.concurrent.Callable<Double> readerTaskIndex2 = () -> v1.get(2);
        java.util.concurrent.Callable<Double> readerTaskIndex3 = () -> v1.get(3);

        Thread writerThread = new Thread(writerTask);
        java.util.concurrent.FutureTask<Double> readerFuture0 = new java.util.concurrent.FutureTask<>(readerTaskIndex0);
        java.util.concurrent.FutureTask<Double> readerFuture1 = new java.util.concurrent.FutureTask<>(readerTaskIndex1);
        java.util.concurrent.FutureTask<Double> readerFuture2 = new java.util.concurrent.FutureTask<>(readerTaskIndex2);
        java.util.concurrent.FutureTask<Double> readerFuture3 = new java.util.concurrent.FutureTask<>(readerTaskIndex3);
        
        Thread readerThread0 = new Thread(readerFuture0);
        Thread readerThread1 = new Thread(readerFuture1);
        Thread readerThread2 = new Thread(readerFuture2);
        Thread readerThread3 = new Thread(readerFuture3);
        
        writerThread.start();
        readerThread0.start();
        readerThread1.start();
        readerThread2.start();
        readerThread3.start();
        
        Double result0 = readerFuture0.get();
        Double result1 = readerFuture1.get();
        Double result2 = readerFuture2.get();
        Double result3 = readerFuture3.get();
        
        writerThread.join();
        
        assertAll("Concurrent add Check",
            () -> assertTrue(result0 == -1 || result0 == 1.1, 
                             "value[0] must be valid state"),
            () -> assertTrue(result1 == 2 || result1 == 7.1, 
                             "value[1] must be valid state"),                 
            () -> assertTrue(result2 == 8 || result2 == 9, 
                             "value[2] must be valid state"),
            () -> assertTrue(result3 == 11.3 || result3 == -1, 
                             "value[3] must be valid state"),

            () -> assertEquals(1.1, v1.get(0), "Final state should be correct"),
            () -> assertEquals(7.1, v1.get(1), "Final state should be correct"),
            () -> assertEquals(9.0, v1.get(2), "Final state should be correct"),
            () -> assertEquals(-1.0, v1.get(3), "Final state should be correct")
        );

        //situation 2 - concurrnt add between 2 vectors - checks that there is no deadlock
        SharedVector v3 = new SharedVector(new double[]{-1, 11.3}, VectorOrientation.COLUMN_MAJOR);
        SharedVector v4 = new SharedVector(new double[]{2.1, -12.3}, VectorOrientation.COLUMN_MAJOR); 
        
        Runnable writerTask1 = () -> v3.add(v4);
        Runnable writerTask2 = () -> v4.add(v3);
        
        java.util.concurrent.Callable<Double> readerV1Index0 = () -> v3.get(0);
        java.util.concurrent.Callable<Double> readerV1Index1 = () -> v3.get(1);
        java.util.concurrent.Callable<Double> readerV2Index0 = () -> v4.get(0);
        java.util.concurrent.Callable<Double> readerV2Index1 = () -> v4.get(1);

        Thread writerThread1 = new Thread(writerTask1);
        Thread writerThread2 = new Thread(writerTask2);
        java.util.concurrent.FutureTask<Double> readerV1Future0 = new java.util.concurrent.FutureTask<>(readerV1Index0);
        java.util.concurrent.FutureTask<Double> readerV1Future1 = new java.util.concurrent.FutureTask<>(readerV1Index1);
        java.util.concurrent.FutureTask<Double> readerV2Future0 = new java.util.concurrent.FutureTask<>(readerV2Index0);
        java.util.concurrent.FutureTask<Double> readerV2Future1 = new java.util.concurrent.FutureTask<>(readerV2Index1);
        
        Thread readerV1Thread0 = new Thread(readerV1Future0);
        Thread readerV1Thread1 = new Thread(readerV1Future1);
        Thread readerV2Thread0 = new Thread(readerV2Future0);
        Thread readerV2Thread1 = new Thread(readerV2Future1);
        
        writerThread1.start();
        writerThread2.start();
        readerV1Thread0.start();
        readerV1Thread1.start();
        readerV2Thread0.start();
        readerV2Thread1.start();
        
        Double result2_0 = readerV1Future0.get();
        Double result2_1 = readerV1Future1.get();
        Double result2_2 = readerV2Future0.get();
        Double result2_3 = readerV2Future1.get();
        
        writerThread1.join();
        writerThread2.join();
        
        assertAll("Concurrent add on v3 Check",
            // -1.0 + 1.1 is 0.10000000000000009 in double, so 0.1 is compared with a tolerance
            () -> assertTrue(result2_0 == -1.0 || result2_0 == 1.1 || Math.abs(result2_0 - 0.1) < 1e-9,
                             "Vector3 value[0] must be valid state"),
            () -> assertTrue(result2_1 == 11.3 || result2_1 == -1.0 || result2_1 == 10.3, 
                             "Vector3 value[1] must be valid state"),                 
            () -> assertTrue(result2_2 == 2.1 || result2_2 == 1.1 || result2_2 == 3.2, 
                             "Vector4 value[0] must be valid state"),
            () -> assertTrue(result2_3 == -12.3 || result2_3 == -13.3 || result2_3 == -1.0, 
                             "vector4 value[1] must be valid state")
        );
    }

    @Test
    public void testFunction_negateValidInput(){
        SharedVector v1 = new SharedVector(new double[]{-1,2,8,11.3}, VectorOrientation.ROW_MAJOR);
        v1.negate();
        assertAll("Vector values negate function logic and safety check ", 
        //situation 1 - value check
        () -> assertEquals(1.0, v1.get(0), "V1 value [0] Change Check"), 
        () -> assertEquals(-2.0, v1.get(1), "V1 value [1] Change Check"), 
        () -> assertEquals(-8.0, v1.get(2), "V1 value [2] Change Check"), 
        () -> assertEquals(-11.3, v1.get(3), "V1 value [3] Change Check")
        );
        //situation 2 - value check - negate twice
        v1.negate();
                assertAll("Vector values negate function (twice) logic and safety check ", 
        //situation 1 - value check
        () -> assertEquals(-1.0, v1.get(0), "V1 value [0] Change Check"), 
        () -> assertEquals(2.0, v1.get(1), "V1 value [1] Change Check"), 
        () -> assertEquals(8.0, v1.get(2), "V1 value [2] Change Check"), 
        () -> assertEquals(11.3, v1.get(3), "V1 value [3] Change Check")
        );
    }

    @Test
    public void testFunction_negateConcurrrentValidInput() throws Exception {
        SharedVector v1 = new SharedVector(new double[]{-1,2,8,11.3}, VectorOrientation.ROW_MAJOR);
        Runnable writerTask = () -> v1.negate();
        java.util.concurrent.Callable<Double> readerTask0 = () -> v1.get(0);
        java.util.concurrent.Callable<Double> readerTask1 = () -> v1.get(1);
        java.util.concurrent.Callable<Double> readerTask2 = () -> v1.get(2);
        java.util.concurrent.Callable<Double> readerTask3 = () -> v1.get(3);

        Thread writerThread = new Thread(writerTask);
        java.util.concurrent.FutureTask<Double> readerFuture0 = new java.util.concurrent.FutureTask<>(readerTask0);
        java.util.concurrent.FutureTask<Double> readerFuture1 = new java.util.concurrent.FutureTask<>(readerTask1);
        java.util.concurrent.FutureTask<Double> readerFuture2 = new java.util.concurrent.FutureTask<>(readerTask2);
        java.util.concurrent.FutureTask<Double> readerFuture3 = new java.util.concurrent.FutureTask<>(readerTask3);
        Thread readerThread0 = new Thread(readerFuture0);
        Thread readerThread1 = new Thread(readerFuture1);
        Thread readerThread2 = new Thread(readerFuture2);
        Thread readerThread3 = new Thread(readerFuture3);
        
        writerThread.start();
        readerThread0.start();
        readerThread1.start();
        readerThread2.start();
        readerThread3.start();
        Double result0 = readerFuture0.get();
        Double result1 = readerFuture1.get();
        Double result2 = readerFuture2.get();
        Double result3 = readerFuture3.get();
        writerThread.join();
        
        assertAll("Concurrent Transpose Check",
            () -> assertTrue(result0 == -1.0 || result0 == 1.0, 
                             "Orientation must be valid state"),
            () -> assertTrue(result1 == 2.0 || result1 == -2.0, 
                             "Orientation must be valid state"),
            () -> assertTrue(result2 == 8.0 || result2 == -8.0, 
                             "Orientation must be valid state"),
            () -> assertTrue(result3 == 11.3 || result3 == -11.3, 
                             "Orientation must be valid state"),
            
            () -> assertEquals(1.0, v1.get(0), "Final state [0] should be correct"),
            () -> assertEquals(-2.0, v1.get(1), "Final state [1] should be correct"),
            () -> assertEquals(-8.0, v1.get(2), "Final state [2] should be correct"),
            () -> assertEquals(-11.3, v1.get(3), "Final state [3] should be correct")
        );
    }

    @Test
    public void testFunction_dotValidInput(){
        SharedVector v1 = new SharedVector(new double[]{1,2,-2,3}, VectorOrientation.ROW_MAJOR);
        SharedVector v2 = new SharedVector(new double[]{-1,5,7.3}, VectorOrientation.COLUMN_MAJOR); //different length
        SharedVector v3 = new SharedVector(new double[]{-1, 5, 7.3, 0}, VectorOrientation.ROW_MAJOR); //same orientation (should be different)
        SharedVector v4 = new SharedVector(new double[]{7, -1, 1, 5}, VectorOrientation.COLUMN_MAJOR); //correct details
        SharedVector v5 = new SharedVector(new double[]{-1}, VectorOrientation.ROW_MAJOR);
        SharedVector v6 = new SharedVector(new double[]{-1}, VectorOrientation.COLUMN_MAJOR);
        SharedVector v7 = new SharedVector(new double[]{1, 0}, VectorOrientation.ROW_MAJOR);
        SharedVector v8 = new SharedVector(new double[]{0, 1}, VectorOrientation.COLUMN_MAJOR);

        assertAll("Vector dot function logic and safety check ", 
        //situation 1 - other vector == null
        () -> assertThrows(IllegalArgumentException.class, () -> v1.dot(null), "Null vector should throw"),
        //situation 2 - Dimensions Check - other vector.length != other.length
        () -> assertThrows(IllegalArgumentException.class, () -> v1.dot(v2), "Different lengths should throw"),
        //situation 3 - other vector.getOrientation() == other.getOrientation()
        () -> assertThrows(IllegalArgumentException.class, () -> v1.dot(v3), "Same orientation should throw"),
        // situation 4 - this == other
        () -> assertThrows(IllegalArgumentException.class, () -> v1.dot(v1), "Same orientation should throw"),
        // situation 4 - length>1 && this.getOrientation() ==  VectorOrientation.COLUMN_MAJOR
        () -> assertThrows(IllegalArgumentException.class, () -> v4.dot(v1), "Invalid dot product order (Column * Row) should throw")
        );
        
        //situation 6 - value check 2 vectors
        assertAll("Vector dot function between 2 value check ", 
        () -> assertEquals(18, v1.dot(v4), "Value Check"),
        //situation 7 - length == 1 && this = other
        () -> assertEquals(1, v5.dot(v5), "Value Check"),
        //situation 8 - length == 1 && this != other
        () -> assertEquals(1, v5.dot(v6), "Value Check"),
        //situation 9 - length == 1 && this != other && this.getOrientation() ==  VectorOrientation.COLUMN_MAJOR
        () -> assertEquals(1, v6.dot(v5), "Value Check"), 
        //situation 10 - Orthogonal vectors
        () -> assertEquals(0.0, v7.dot(v8), "Orthogonal vectors dot product should be 0")
        );
    }
    
    @Test
    public void testFunction_dotConcurrrentValidInput() throws Exception {
        SharedVector v1 = new SharedVector(new double[]{-1,2,8,11}, VectorOrientation.ROW_MAJOR);
        SharedVector v2 = new SharedVector(new double[]{5,2,1,-1}, VectorOrientation.COLUMN_MAJOR);
        SharedVector v3 = new SharedVector(new double[]{0,0,1,-1}, VectorOrientation.COLUMN_MAJOR);
        

        java.util.concurrent.Callable<Double> task1 = () -> v1.dot(v2);
        java.util.concurrent.Callable<Double> task2 = () -> v1.dot(v3);

        java.util.concurrent.FutureTask<Double> future1 = new java.util.concurrent.FutureTask<>(task1);
        java.util.concurrent.FutureTask<Double> future2 = new java.util.concurrent.FutureTask<>(task2);
        
        new Thread(future1).start();
        new Thread(future2).start();
        
        assertAll("Concurrent Dot Check",            
            () -> assertEquals(-4.0, future1.get(), "Final state should be correct"),
            () -> assertEquals(-3.0, future2.get(), "Final state should be correct")
        );
    }

    // @PRE: matrix != null
     // @PRE: matrix is not empty (rows > 0) and is rectangular (all rows have same length)
     // @PRE: orientation == VectorOrientation.ROW_MAJOR
     // @PRE: vector.length == matrix.numOfRows (Dimension compatibility for 1xN * NxM multiplication)
     // @POST: vector.length == matrix.numOfColumns (New dimension)
     // @POST: for all i from 0 to vector.length-1: vector[i] == Sum(old_vector[j] * matrix[j][i])
    @Test
    public void testFunction_vecMatMulValidInput(){
        SharedVector v1 = new SharedVector(new double[]{1,2}, VectorOrientation.ROW_MAJOR); //different dimentions
        SharedVector v2 = new SharedVector(new double[]{1,0,2}, VectorOrientation.ROW_MAJOR); //different dimentions
        SharedVector v4 = new SharedVector(new double[]{7, -1, 1, 5}, VectorOrientation.COLUMN_MAJOR); //orientation fail
        SharedMatrix m1 = new SharedMatrix(new double[][] {{1.0, 2.0},
                                                          {3.0, 4.0},
                                                          {5.0, 6.0}}); //regular matrix
        
        SharedMatrix m2 = new SharedMatrix(new double[][] {}); //empty matrix
        SharedMatrix m3 = new SharedMatrix(new double[][] {{-1}}); 
        SharedMatrix m4 = new SharedMatrix(new double[][] {{0,0},
                                                           {0,0}}); //the zero matrix

        SharedMatrix m5 = new SharedMatrix(new double[][] {{1.0, 2.0},
                                                          {3.0, 4.0},
                                                          {5.0, 6.0}}); //regular matrix

        assertAll("Vector vecMatMul function logic and safety check ", 
        //situation 1 - matrix == null
        () -> assertThrows(IllegalArgumentException.class, () -> v1.vecMatMul(null), "Null matrix should throw"),
        //situation 2 - empty matrix, length == 0
        () -> assertThrows(IllegalArgumentException.class, () -> v1.vecMatMul(m2), "Empty matrix should throw"),
        //situation 3 - vector this.orientation == VectorOrientation.COLUMN_MAJOR
        () -> assertThrows(IllegalArgumentException.class, () -> v4.vecMatMul(m1), "Vector Column orientation should throw"),
        // situation 4 - Dimensions don't fit
        () -> assertThrows(IllegalArgumentException.class, () -> v1.vecMatMul(m1), "Vector's dimention with matrix should throw"),
        // situation 5 - length>1 && this.getOrientation() ==  VectorOrientation.COLUMN_MAJOR
        () -> assertThrows(IllegalArgumentException.class, () -> v4.vecMatMul(m1), "Invalid vecMatMul order (Column * Matrix) should throw")
        );
        
        //situation 6 - value check vector and row matrix
        v2.vecMatMul(m1);
        assertAll("Vector vecMatMul function between 2 value check ", 
        () -> assertEquals(2, v2.length(), "Vector new length Check"),
        () -> assertEquals(11, v2.get(0), "Value Check"),
        () -> assertEquals(14, v2.get(1), "Value Check"));

        //situation 7 - value check vector and column matrix
        m5.loadColumnMajor(new double[][] {{1.0, 2.0},
                                           {3.0, 4.0},
                                           {5.0, 6.0}});

        SharedVector v6 = new SharedVector(new double[]{1,0,2}, VectorOrientation.ROW_MAJOR); 
        v6.vecMatMul(m5);
        assertAll("Vector vecMatMul function between 2 value check ", 
        () -> assertEquals(2, v6.length(), "Vector new length Check"),
        () -> assertEquals(11, v6.get(0), "Value Check"),
        () -> assertEquals(14, v6.get(1), "Value Check"),
        () -> assertEquals(VectorOrientation.ROW_MAJOR, v6.getOrientation(), "Orientation Check")
    );

        //situation 8 - The zero matrix
        v1.vecMatMul(m4);
        assertAll("Vector vecMatMul function between 2 value check ", 
        () -> assertEquals(2, v1.length(), "Vector new length Check"),
        () -> assertEquals(0, v1.get(0), "Value Check"),
        () -> assertEquals(0, v1.get(1), "Value Check"),
        () -> assertEquals(VectorOrientation.ROW_MAJOR, v1.getOrientation(), "Orientation Check")
    );
    }
    
    @Test
    public void testFunction_vecMatMulConcurrrentValidInput() throws Exception {
        SharedVector v1 = new SharedVector(new double[]{-1,2}, VectorOrientation.ROW_MAJOR);
        SharedMatrix m1 = new SharedMatrix(new double[][] {{1.0, 2.0},
                                                          {3.0, 4.0}}); //regular matrix

        SharedMatrix m2 = new SharedMatrix(new double[][] {{1.0, 2.0},
                                                          {3.0, 4.0}}); //regular matrix
        


        
        Runnable writerTask1 = () -> v1.vecMatMul(m1);
        Runnable writerTask2 = () -> v1.vecMatMul(m2);
        java.util.concurrent.Callable<Double> readerTask1 = () -> v1.get(0);
        java.util.concurrent.Callable<Double> readerTask2 = () -> v1.get(1);

        Thread writerThread1 = new Thread(writerTask1);
        Thread writerThread2 = new Thread(writerTask2);
        
        java.util.concurrent.FutureTask<Double> readerFuture1 = new java.util.concurrent.FutureTask<>(readerTask1);
        java.util.concurrent.FutureTask<Double> readerFuture2 = new java.util.concurrent.FutureTask<>(readerTask2);
        
        
        Thread readerThread1 = new Thread(readerFuture1);
        Thread readerThread2 = new Thread(readerFuture2);
        
        
        writerThread1.start();
        writerThread2.start();
        readerThread1.start();
        readerThread2.start();
        
        Double result0 = readerFuture1.get();
        Double result1 = readerFuture2.get();

        writerThread1.join();
        writerThread2.join();
        
        assertAll("vecMatMul Check",
            () -> assertTrue(result0 == -1.0 || result0 == 5.0 || result0 == 23, 
                             "values must be valid correct"),
            () -> assertTrue(result1 == 2.0 || result1 == 6.0 || result1 == 34, 
                             "values must be valid correct")
        );
    }

    /**
     * Stress Test for Deadlock Detection in Binary Operations (add).
     * <p>
     * This test creates a "race condition" by running two threads that attempt
     * to lock two shared resources (vectors) in reverse order.
     * <p>
     * Scenario:
     * - Thread 1 executes: v1.add(v2)  [Locks v1 then v2]
     * - Thread 2 executes: v2.add(v1)  [Locks v2 then v1]
     * <p>
     * Expected Behavior:
     * If the locking logic (e.g., identityHashCode sorting) works correctly,
     * one thread will wait for the other, and operations will complete.
     * <p>
     * Failure Scenario (Deadlock):
     * If locking is not sorted, Thread 1 holds v1 and waits for v2,
     * while Thread 2 holds v2 and waits for v1. Both hang forever.
     */
    @Test
    public void testFunction_add_DeadlockStress() throws InterruptedException {
        // 1. Setup: Create two vectors with simple data.
        // We use ROW_MAJOR for both to avoid orientation mismatch exceptions.
        SharedVector v1 = new SharedVector(new double[]{1, 1}, VectorOrientation.ROW_MAJOR);
        SharedVector v2 = new SharedVector(new double[]{2, 2}, VectorOrientation.ROW_MAJOR);

        // 2. Control Flags
        // 'running' controls the loop execution.
        // 'opsCount' tracks successful operations to verify threads aren't stuck.
        java.util.concurrent.atomic.AtomicBoolean running = new java.util.concurrent.atomic.AtomicBoolean(true);
        java.util.concurrent.atomic.AtomicInteger opsCount = new java.util.concurrent.atomic.AtomicInteger(0);

        // 3. Thread A: Performs v1.add(v2)
        // This thread tries to lock 'v1' (Write) and 'v2' (Read).
        Thread t1 = new Thread(() -> {
            while (running.get()) {
                try {
                    v1.add(v2); 
                    opsCount.incrementAndGet();
                    
                    // Optional: Yield to force context switching and increase 
                    // the probability of an interleaving that causes deadlock.
                    Thread.yield(); 
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        });

        // 4. Thread B: Performs v2.add(v1) - The "Cross" Operation
        // This thread tries to lock 'v2' (Write) and 'v1' (Read).
        // This creates the circular dependency potential.
        Thread t2 = new Thread(() -> {
            while (running.get()) {
                try {
                    v2.add(v1); 
                    opsCount.incrementAndGet();
                    Thread.yield();
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        });

        // 5. Execution Start
        t1.start();
        t2.start();

        // 6. Stress Phase
        // Let the threads fight for resources for 200 milliseconds.
        // In CPU terms, this is enough time for millions of instructions.
        // If a deadlock bug exists, it will likely happen almost instantly.
        Thread.sleep(200);

        // 7. Shutdown Phase
        // Signal threads to stop running.
        running.set(false);

        // 8. Wait for threads to terminate
        // We give them 1 second to finish their last iteration and exit.
        // If a deadlock occurred, join() would wait until timeout (or forever).
        t1.join(1000);
        t2.join(1000);

        // 9. Verification
        // If opsCount > 0, it means the threads managed to complete cycles 
        // without getting stuck. If opsCount == 0 (or low), it might indicate a lock-up.
        assertTrue(opsCount.get() > 0, "Deadlock detected! Threads failed to complete operations.");
    }
}
