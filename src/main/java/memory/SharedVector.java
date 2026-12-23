package memory;

import java.util.concurrent.locks.ReadWriteLock;

public class SharedVector {
    //@INV: vector != null && length()>=1 && orientation != null && lock != null 
    private double[] vector;
    private VectorOrientation orientation;
    private ReadWriteLock lock = new java.util.concurrent.locks.ReentrantReadWriteLock();

    
    public SharedVector(double[] vector, VectorOrientation orientation) {
        if (vector == null || vector.length == 0){
            throw new IllegalArgumentException("Vector can't be null or empty");
        }
        if (orientation == null){
           throw new IllegalArgumentException("Orientation can't be null"); 
        }
        this.vector = vector;
        this.orientation = orientation;
    }

    //@PRE: index >= 0 && index<vector.length 
    //@POST: lock.getReadHoldCount)() = @PRE(lock.getReadHoldCount())
    //@note: we need to lock get function to prevent vector change, that will cause us exception 
    public double get(int index) {
        readLock();
        try{
            if (index < 0 || index >= vector.length){
                throw new IllegalArgumentException("index out of array bounds"); 
            }
            return vector[index];
        } finally{
            readUnlock();
        }
    }

    //@PRE: none
    //@POST: trivial
    public int length() {
        return vector.length;
    }

    //@PRE: none
    //@POST: lock.getReadHoldCount)() = @PRE(lock.getReadHoldCount())
    public VectorOrientation getOrientation() {
        
        readLock();
        try {
            return orientation;
        } finally {
            readUnlock();
        }
    }

    //@PRE: none
    //@POST: trivial
    public void writeLock() {
        lock.writeLock().lock();
    }

    //@PRE: none
    //@POST: trivial
    public void writeUnlock() {
        lock.writeLock().unlock();
    }

    //@PRE: none
    //@POST: trivial
    public void readLock() {
        lock.readLock().lock();
    }

    //@PRE: none
    //@POST: trivial
    public void readUnlock() {
        lock.readLock().unlock();
    }

    //@PRE: none  
    //@POST: @PRE(orientation) != orientation
    public void transpose() {
        writeLock();
        try{
            if (orientation == VectorOrientation.ROW_MAJOR){
                orientation = VectorOrientation.COLUMN_MAJOR;
            }
            else{
                orientation = VectorOrientation.ROW_MAJOR;
            }
        } 
        finally{
            writeUnlock();
        }
    }

    //@PRE: other!=null && length() == other.length()  
    //@PRE: if(length() > 1) implies this.orientation == other.orientation 
    //@POST: for all i: get(i) == @PRE(get(i)) + other.get(i)
    //@POST: lock.getWriteHoldCount() == @PRE(lock.getWriteHoldCount()) (No lock leaking)
    //@POST: other.lock.getReadHoldCount() == @PRE(other.lock.getReadHoldCount()) (No lock leaking)
    public void add(SharedVector other) { //we will not calculate it in parallel because RAM access is slower than easy calculation
        if (other == null) {
            throw new IllegalArgumentException("Other vector can't be null or empty");
        }
        if (this != other){
            //determines the order of locking, from low adress to high
            boolean lockOtherFirst = System.identityHashCode(other) < System.identityHashCode(this);
            //using more references in order to ease the locking
            SharedVector first  = lockOtherFirst ? other : this;
            SharedVector second = lockOtherFirst ? this : other;
            // locking the first then the other
            if (first == this) 
                first.writeLock(); 
            else 
                first.readLock();
            if (second == this) 
                second.writeLock(); 
            else 
                second.readLock();
            try{ //we are holding the lock so we don't need to use get() function
                if (length() != other.length()){
                    throw new IllegalArgumentException("Vector length mismatch: this = " + length() + " , other =  " + other.length());
                }
                if (length() > 1 && getOrientation() != other.orientation){ // if the size is 1 and the orientation is not equal, it's a legal operate
                    throw new IllegalArgumentException("Vector orientation mismatch: this = " + orientation + " , other =  " + other.orientation); 
                }
                for (int i = 0; i < vector.length; i++){
                    vector[i] = vector[i] + other.vector[i]; 
                }
            } finally{
            if (second == this) //releases the locking in the opposite order
                second.writeUnlock();
            else 
                second.readUnlock();
            if (first == this) 
                first.writeUnlock();
            else 
                first.readUnlock();
            }
        }
        else{
            writeLock();
            try{
                for (int i = 0; i < vector.length; i++){
                    vector[i] = 2* vector[i]; 
                }
            } finally {
                writeUnlock();
            }
        }
    }
 
    //@PRE: none
    //@POST: for all i: get(i) == -@PRE(get(i))
    //@POST: lock.getWriteHoldCount() == old(lock.getWriteHoldCount()) (No lock leaking)
    public void negate() {
        writeLock(); 
        try{
            for (int i = 0; i < vector.length; i++){
                vector[i] = -vector[i];
            }
        } finally{ 
            writeUnlock();
        }
    }

    //@PRE: other!=null && length() == other.length()  
    //@PRE: if(length() > 1) implies this.orientation = VectorOrientation.ROW_MAJOR && this.orientation != other.orientation 
    //@POST: ret sum of all vector[i] * other.vector[i]
    //@POST: lock.getReadHoldCount() == @PRE(lock.getReadHoldCount()) (No lock leaking)
    //@POST: for all i: get(i) == @PRE(get(i))
    public double dot(SharedVector other) {
        // TODO: compute dot product (row · column)
        if (other == null) {
            throw new IllegalArgumentException("Other vector can't be null or empty");
        }
        //determines the order of locking, from low adress to high
        boolean lockOtherFirst = System.identityHashCode(other) < System.identityHashCode(this);
        //using more references in order to ease the locking
        SharedVector first  = lockOtherFirst ? other : this;
        SharedVector second = lockOtherFirst ? this : other;
        // locking the first then the other
        first.readLock();
        second.readLock();
        try{ //we are holding the lock so we don't need to use get() function
            if (length() != other.length()){
                throw new IllegalArgumentException("Vector length mismatch: this = " + length() + " , other =  " + other.length());
            }
            if (length() > 1 &&  orientation == other.orientation){ // if the size is 1 and the orientation is not equal, it's a legal operate
                throw new IllegalArgumentException("Vectors's orientation are the same: " + orientation); 
            }
            if (length() > 1 && orientation == VectorOrientation.COLUMN_MAJOR){ // if the size is 1 and the orientation is not equal, it's a legal operate
                throw new IllegalArgumentException("Vectors this orientation is: " + orientation + ", Should be a row vector"); 
            }
            double sum = 0;
            for (int i = 0; i < vector.length; i++){
                sum += vector[i] * other.vector[i]; //we are holding the lock so we don't need to use get() function
            }
            return sum;
        } finally{
            second.readUnlock();
            first.readUnlock();
        }
    }
    

    // @PRE: matrix != null
    // @PRE: matrix is not empty and is rectangular
    // @PRE: orientation == VectorOrientation.ROW_MAJOR
    // @PRE: vector.length == matrix.numOfRows (Dimension compatibility)
    // @POST: vector.length == matrix.numOfColumns
    // @POST: Vector updated with result of multiplication
    public void vecMatMul(SharedMatrix matrix) {
        double [] res = {};
        if (matrix == null){
            throw new IllegalArgumentException("matrix can't be null");
        }
        writeLock();
        try{
            //convert sharedMatrix to be by double [][] array
            double [][] sameMatrix = matrix.readRowMajor();
            if (sameMatrix.length == 0){
                throw new IllegalArgumentException("matrix can't be empty");
            }
            //Vector has to be ROW_MAJOR
            if (length() > 1 && orientation == VectorOrientation.COLUMN_MAJOR){
                throw new IllegalArgumentException("vector orientation should be row");
            }
            //checks that matrix is a "rectangle"
            int expectedLength = 0;
            for (int i = 0; i < sameMatrix.length; i++){
                if (sameMatrix[i] == null || sameMatrix[i].length == 0){
                    throw new IllegalArgumentException("vector in matrix can't be null or empty");
                }
                if (i == 0){
                    expectedLength = sameMatrix[0].length;
                }
                if (expectedLength!=sameMatrix[i].length){
                    throw new IllegalArgumentException("vector in matrix can't with different lengths");
                }
            }
            //check dimensions and 
            if (vector.length!=sameMatrix.length){
                throw new IllegalArgumentException("Dimensions are different: vector = 1X" + vector.length + " , matrix = " + sameMatrix.length + "X" + sameMatrix[0].length );
            }
            // calculates new vector (can change length)
            if(orientation == VectorOrientation.ROW_MAJOR || vector.length == 1){
                int numOfColumns = sameMatrix[0].length;
                res = new double[numOfColumns];
                //calculates the result vector
                for (int i = 0; i < res.length; i++){
                    for (int j = 0; j < vector.length; j++){
                        res[i]+= vector[j]*sameMatrix[j][i];
                    }
                }
            }
            vector = res;
        } finally{
            writeUnlock();
        }
    }
}
