package memory;

public class SharedMatrix {
    //@INV: vectors!=null && vectors.length()>=0 (according to field initialzation)
    //@INV: for all i: vectors[i]!= null
    //@INV: for all i: vectors[i].getOrientation() == COLUMN_MAJOR || vectors[i].getOrientation() ==  ROW_MAJOR
    //@INV: for all i,j: vectors[i].length == vectors[j].length
    private volatile SharedVector[] vectors = {}; // underlying vectors

    public SharedMatrix() {
        // initialized in field
    }
    
    //private constructor
    //@PRE: matrix != null
    //@PRE: orient != null
    //@PRE: for all i: matrix[i] != null
    //@PRE: for all i, j: matrix[i].length == matrix[j].length (Rectangular)
    //@POST: this.vectors initialized with deep copy of matrix
    //@POST: if matrix.length > 0 then orientation is orient
    private SharedMatrix (VectorOrientation orient, double [][] matrix){
        if (matrix == null){
            throw new IllegalArgumentException("Matrix can't be null");
        }
        if (orient == null){
            throw new IllegalArgumentException("Matrix orientation can't be null");
        }
        if (matrix.length > 0 && orient == VectorOrientation.ROW_MAJOR){
            int expectedLongRow = 0;
            vectors = new SharedVector[matrix.length];
            for (int i = 0; i < matrix.length; i++){
                if (matrix[i] == null){
                    throw new IllegalArgumentException("A row in matrix can't be null");
                }
                if (i == 0){
                    expectedLongRow = matrix[0].length;
                }
                else{
                    if (matrix[i].length != expectedLongRow){
                        throw new IllegalArgumentException("Rows in matrix can't be with different length");
                    }    
                }
                vectors[i] = new SharedVector(matrix[i], orient);
            }
        }
        else if (matrix.length > 0 && orient == VectorOrientation.COLUMN_MAJOR){ //we should built differently matrix based on columns
            if (matrix[0] == null){
                throw new IllegalArgumentException("A row in matrix can't be null");
            }
            int expectedLongColumn = matrix[0].length; //num of vectors = num of columns
            for (int i = 1; i < matrix.length; i++){ //checks that the matrix is "Rectangular" 
                if (matrix[i] == null){
                    throw new IllegalArgumentException("A row in matrix can't be null");
                }
                if (matrix[i].length != expectedLongColumn){
                    throw new IllegalArgumentException("Rows in matrix can't be with different length");
                }
            }
            //the data + shape as expected, so create vectors
            vectors = new SharedVector[expectedLongColumn];
            for (int i = 0; i < expectedLongColumn; i++){
                double [] tempColumn = new double[matrix.length];
                for (int j = 0; j < matrix.length; j++){
                    tempColumn[j] = matrix[j][i];
                } 
                vectors[i] = new SharedVector(tempColumn, orient);
            }    
        }
    }
    
    //@PRE: matrix != null
    //@PRE: for all i: matrix[i] != null
    //@PRE: for all i, j: matrix[i].length == matrix[j].length (Rectangular)
    //@POST: this.vectors initialized with deep copy of matrix
    //@POST: if matrix.length > 0 then orientation is ROW_MAJOR
    public SharedMatrix(double[][] matrix) {
        this(VectorOrientation.ROW_MAJOR, matrix);
    }

    //@PRE: matrix != null
    //@PRE: for all i: matrix[i] != null
    //@PRE: matrix is rectangular (matrix[i].length == matrix[j].length)
    //@POST: vectors.length == matrix[0].length
    //@POST: for all i: vectors[i] equals matrix[i]
    //@POST: for all i: vectors[i].getOrientation() == ROW_MAJOR
    public void loadRowMajor(double[][] matrix) {
        //working on shared data (sharedVector), prevent situation which thread operates readRowMajor(), and simultiniesly we changes vectors fiels without sync
        SharedMatrix tempMatrix = new SharedMatrix(matrix);
        SharedVector[] oldVectors = vectors;
        acquireAllVectorWriteLocks(oldVectors);
        try{
            vectors = tempMatrix.vectors;
        } finally{
            releaseAllVectorWriteLocks(oldVectors);
        }
    }

    //@PRE: matrix != null 
    //@PRE: for all i: matrix[i] != null
    //@PRE: matrix is rectangular (matrix[i].length == matrix[j].length)
    //@POST: vectors.length == matrix[0].length
    //@POST: for all i: vectors[i] equals matrix[i]
    //@POST: for all i: vectors[i].getOrientation() == COLUMN_MAJOR
    public void loadColumnMajor(double[][] matrix) {
        SharedMatrix tempMatrix = new SharedMatrix(VectorOrientation.COLUMN_MAJOR, matrix);
        //working on shared data (sharedVector), prevent situation which thread operates readRowMajor(), and simultiniesly we changes vectors fiels without sync
        SharedVector[] oldVectors = vectors; //saving reference in order to change vector field and then realeses the old vectors
        acquireAllVectorWriteLocks(oldVectors);
        try{
            vectors = tempMatrix.vectors;
        } finally{
            releaseAllVectorWriteLocks(oldVectors);
        }
    }

    //@PRE: none
    //@POST: result != null
    //@POST: result.length == number of rows
    //@POST: for all i, j: result[i][j] == value at matrix row i, col j
    public double[][] readRowMajor() {
        double [][] res = {}; //initializing result
        SharedVector[] currentVectors = vectors; // דsaves the current vectors we are working on, lock them and realese them in the end
        acquireAllVectorReadLocks(currentVectors); //working on shared data (sharedVector)
        try{
            if (currentVectors.length == 0) //if there are no vectors, there is nothing to do
                return res;
            if (currentVectors[0] == null){ //illegal input
                throw new IllegalArgumentException("Vectors[0] cannot be null");
            }
            if (currentVectors[0].getOrientation() == VectorOrientation.ROW_MAJOR){ //if vectors are ordering by rows
                int expectedLongRow = currentVectors[0].length();
                res = new double[currentVectors.length][expectedLongRow];
                for (int i = 0; i < currentVectors.length ; i++){
                    if (i !=0 && currentVectors[i] == null){ //checks if vector isn't null
                        throw new IllegalArgumentException("Vector[" + i +"] cannot be null");
                    }
                    if (currentVectors[i].length() != expectedLongRow){ //check an illegal situation which 2 vectors have different length
                        throw new IllegalArgumentException("The lengths of the vector cannot be different");
                    }
                    for (int j = 0; j < expectedLongRow; j++ ){ //loop is building the matrix
                        res[i][j] = currentVectors[i].get(j);
                    }
                }
            } else{ //if vectors are ordering by columns
                int expectedLongColumn = currentVectors[0].length();
                res = new double[expectedLongColumn][currentVectors.length];
                for (int i = 0; i < currentVectors.length; i++){
                    if (i !=0 && currentVectors[i] == null){
                        throw new IllegalArgumentException("Vector[" + i +"] cannot be null");
                    }
                    if (currentVectors[i].length() != expectedLongColumn){ //check an illegal situation which 2 vectors have different length
                        throw new IllegalArgumentException("The lengths of the vector cannot be different");
                    }
                    for (int j = 0; j < expectedLongColumn; j++){ //loop is building the matrix
                        res[j][i] = currentVectors[i].get(j);
                    }
                }
            }
            return res;
        } finally {
            releaseAllVectorReadLocks(currentVectors);
        }
    }

    //@PRE: index >= 0 && index<vector.length 
    //@note: we need to lock get function to prevent vector change, that will cause us exception 
    //@POST: result == vectors[index]
    public SharedVector get(int index) { //it's possible to lock but depend on the frequency we use get() function, because each time we lock eveything.
        SharedVector[] currentVectors = vectors;
        if (index < 0 || index >= currentVectors.length){
            throw new IllegalArgumentException("Index out of vectors bounds");
        }
        return currentVectors[index];
    }

    //@PRE: none
    //@POST: result == vectors.length
    public int length() {
        return vectors.length;
    }

    //@PRE: none
    //@POST: if (vectors.length == 0) implies result == null
    //@POST: if (vectors.length > 0) implies result == vectors[0].getOrientation()
    public VectorOrientation getOrientation() {
        SharedVector[] currentVectors = vectors;
        if (currentVectors.length == 0){
            return null;
        }
        return currentVectors[0].getOrientation();
    }

    //@PRE: none (Handles null array and null elements internally)
    //@POST: For all i: if vecs[i] != null -> Current thread holds read-lock on vecs[i]
    //@NOTE: Acquires locks in sort ascending order (by hash) to prevent Deadlock.
    private void acquireAllVectorReadLocks(SharedVector[] vecs) {
        if (vecs == null) return;

        // 1. Step 1: Count non-null elements
        // We do this to determine the size needed for the new array allocation
        int count = 0;
        for (int i = 0; i < vecs.length; i++) {
            if (vecs[i] != null) {
                count++;
            }
        }

    // 2. Step 2: Create auxiliary array and copy data
    // This is important to avoid modifying the original array and to filter out nulls
        SharedVector[] sortedVecs = new SharedVector[count];
        int index = 0;
        for (int i = 0; i < vecs.length; i++) {
            if (vecs[i] != null) {
                sortedVecs[index] = vecs[i];
                index++;
            }
        }

        // 3. Step 3: Manual Sort (Bubble Sort) by memory address
        // This ensures a consistent locking order (Canonical Order) to prevent Deadlock
        bubbleSort(sortedVecs);

        // 4. Step 4: Acquire locks in sorted order
        for (int i = 0; i < sortedVecs.length; i++) {
            sortedVecs[i].readLock();
        }
    }
    
    //@PRE: none (Handles null array and null elements internally)
    //@PRE: For all i: if vecs[i] != null -> Current thread holds read-lock on vecs[i]
    //@POST: For all i: if vecs[i] != null -> The read-lock on vecs[i] is released
    //@NOTE: Releases locks in descending index order (N to 0) for symmetry.
    private void releaseAllVectorReadLocks(SharedVector[] vecs) {
        if (vecs !=null){
            for (int i = vecs.length-1; i >= 0; i--){
                if (vecs[i]!=null){
                    vecs[i].readUnlock();
                }
            }
        }
    }
    
    //@PRE: none (Handles null array and null elements internally)
    //@POST: For all i: if vecs[i] != null -> Current thread holds 'write'-lock on vecs[i]
    //@NOTE: Acquires locks in sort ascending order (by hash) to prevent Deadlock.
    private void acquireAllVectorWriteLocks(SharedVector[] vecs) {
        if (vecs == null) return;

        // 1. Step 1: Count non-null elements
        // We do this to determine the size needed for the new array allocation
        int count = 0;
        for (int i = 0; i < vecs.length; i++) {
            if (vecs[i] != null) {
                count++;
            }
        }

    // 2. Step 2: Create auxiliary array and copy data
    // This is important to avoid modifying the original array and to filter out nulls
        SharedVector[] sortedVecs = new SharedVector[count];
        int index = 0;
        for (int i = 0; i < vecs.length; i++) {
            if (vecs[i] != null) {
                sortedVecs[index] = vecs[i];
                index++;
            }
        }

        // 3. Step 3: Manual Sort (Bubble Sort) by memory address
        // This ensures a consistent locking order (Canonical Order) to prevent Deadlock
        bubbleSort(sortedVecs);

        // 4. Step 4: Acquire locks in sorted order
        for (int i = 0; i < sortedVecs.length; i++) {
            sortedVecs[i].writeLock();
        }
    }
    
    //@PRE: none (Handles null array and null elements internally)
    //@PRE: For all i: if vecs[i] != null -> Current thread holds write-lock on vecs[i]
    //@POST: For all i: if vecs[i] != null -> The write-lock on vecs[i] is released
    //@NOTE: Releases locks in descending index order (N to 0) for symmetry. 
    private void releaseAllVectorWriteLocks(SharedVector[] vecs) {
        if (vecs !=null){
            for (int i = vecs.length-1; i >= 0; i--){
                if (vecs[i]!=null){
                    vecs[i].writeUnlock();
                }
            }
        }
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
}
