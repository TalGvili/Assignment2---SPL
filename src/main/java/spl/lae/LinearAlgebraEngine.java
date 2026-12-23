package spl.lae;

import parser.*;
import memory.*;
import scheduling.*;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

public class LinearAlgebraEngine {
    //@INV: executor != null
    //@INV: leftMatrix != null && rightMatrix != null
    //@INV: numThreads > 0
    //@INV: before each iteration: leftMatrix.getOrientation() == VectorOrientation.ROW_MAJOR && rightMatrix.getOrientation() == VectorOrientation.ROW_MAJOR

    private SharedMatrix leftMatrix = new SharedMatrix();
    private SharedMatrix rightMatrix = new SharedMatrix();
    private TiredExecutor executor;

    //@PRE: numThreads > 0
    //@POST: trivial
    public LinearAlgebraEngine(int numThreads) {
        // TODO: create executor with given thread count
        // TiredThread handles a situation which numThreads <= 0
        if (numThreads < 0){
            throw new IllegalArgumentException("Number of threads can't be negative");
        }
        executor = new TiredExecutor(numThreads);
    }

    
    //@PRE: computationRoot != null
    //@POST: computationRoot.getNodeType() == ComputationNodeType.MATRIX (tree resolved)
    public ComputationNode run(ComputationNode computationRoot) {
        // TODO: resolve computation tree step by step until final matrix is produced
        if (computationRoot == null)
            throw new IllegalArgumentException("Invalid node - node given is null");
        if (computationRoot.getNodeType() == ComputationNodeType.MATRIX && computationRoot.getChildren() != null){
            throw new IllegalArgumentException("Invalid calculation");            
        }
        try {
            // Keep resolving until the root becomes a single MATRIX - when computationRoot is Matrix type, there is nothing more to calcuate
            while (computationRoot.getNodeType() != ComputationNodeType.MATRIX) {
                loadAndCompute(computationRoot);
            }
            return computationRoot;
            
        } finally {
            try {
                executor.shutdown();
            } catch (InterruptedException e) {
                // Restore the interrupt flag if shutdown was interrupted
                Thread.currentThread().interrupt();
            }
        }
    }

    //@PRE: node != null
    //@PRE: 1<=node.findResolvable().getChildren().size()<=2
    //@PRE: if (node.findResolvable().getChildren().size() == 1) implies node.getNodeType() == ComputationNodeType.NEGATE || node.getNodeType() == ComputationNodeType.TRANSPOSE
    //@PRE: if (node.findResolvable().getChildren().size() == 2) implies node.getNodeType() == ComputationNodeType.ADD || node.getNodeType() == ComputationNodeType.MULTIPLY
    //@POST: leftMatrix contains the result of the computed operation (if one occurred).
    public void loadAndCompute(ComputationNode node) {
        // 1. Validation
        if (node == null) {
            throw new IllegalArgumentException("Invalid node - node given is null");
        }

        // 2. Prepare Tree
        // finds the first resolvable node in the tree
        ComputationNode operationNode = node.findResolvable();

        if (operationNode == null) {
            return; // finish calculating
        }
        // converts n-ary operations (n > 2) into binary operations.
        // done on the resolvable node itself (not only on the root), so nested n-ary operations are handled too
        operationNode.associativeNesting();
        operationNode = operationNode.findResolvable();

        int numOfChildren = operationNode.getChildren().size();
        List<Runnable> rawTasks = null; // We will store the generated tasks here first

        // 3. Setup Matrices and Create Raw Tasks
        if (operationNode.getNodeType() == ComputationNodeType.NEGATE || operationNode.getNodeType() == ComputationNodeType.TRANSPOSE) {
            if (numOfChildren != 1) {
                throw new IllegalStateException("The operation is: " + operationNode.getNodeType() + " , but the number of children is: " + numOfChildren);
            }
            // new SharedMatrix defaultively creates row vector matrix
            leftMatrix = new SharedMatrix(operationNode.getChildren().get(0).getMatrix());
            
            if (operationNode.getNodeType() == ComputationNodeType.NEGATE) {
                rawTasks = createNegateTasks();
            } else if (operationNode.getNodeType() == ComputationNodeType.TRANSPOSE) {
                rawTasks = createTransposeTasks();
            }
        } 
        else if (operationNode.getNodeType() == ComputationNodeType.ADD || operationNode.getNodeType() == ComputationNodeType.MULTIPLY) {
            if (numOfChildren != 2) {
                throw new IllegalStateException("The operation is: " + operationNode.getNodeType() + " , but the number of children is: " + numOfChildren);
            }
            // new SharedMatrix defaultively creates row vector matrix
            leftMatrix = new SharedMatrix(operationNode.getChildren().get(0).getMatrix());
            rightMatrix = new SharedMatrix(operationNode.getChildren().get(1).getMatrix());
            
            if (operationNode.getNodeType() == ComputationNodeType.ADD) {
                rawTasks = createAddTasks();
            } else if (operationNode.getNodeType() == ComputationNodeType.MULTIPLY) {
                rawTasks = createMultiplyTasks();
            }
        }

        // 4. Execution with Error Propagation (The "Wrapper" Logic)
        if (rawTasks != null) {
            // A. Create a "Mailbox" for errors
            AtomicReference<Throwable> firstError = new AtomicReference<>();
            List<Runnable> wrappedTasks = new ArrayList<>();

            // B. Wrap every task
            for (Runnable task : rawTasks) {
                wrappedTasks.add(() -> {
                    try {
                        task.run(); // Run the actual math logic
                    } catch (Throwable t) {
                        // Capture the error
                        firstError.compareAndSet(null, t);
                        // Re-throw so the worker thread still prints it to console
                        if (t instanceof RuntimeException) throw (RuntimeException) t;
                        throw new RuntimeException(t);
                    }
                });
            }

            // C. Submit the WRAPPED tasks
            executor.submitAll(wrappedTasks);

            // D. Check for errors after all threads finish
            if (firstError.get() != null) {
                // This throws the error up to Main, which writes it to the output file
                Throwable cause = firstError.get();
                throw new RuntimeException("Computation failed during " + operationNode.getNodeType() + ": " + cause.getMessage(), cause);
            }
        }

        // 5. Update the result in the corresponding node
        operationNode.resolve(leftMatrix.readRowMajor());
    }

    //@PRE: leftMatrix.length() > 0 && rightMatrix.length() > 0
    //@PRE: leftMatrix.length() == rightMatrix.length() 
    //@POST: @ret.size() == @PRE(leftMatrix.length())
    //@POST: for all i @ret[i]!=null
    public List<Runnable> createAddTasks() {
        // TODO: return tasks that perform row-wise addition
        
        //leftMatrix and rightMatrix are row matrices because of the SharedMatrix constructor we use in loadAndCompute, in every calculation the matrices become rowMatrix
        //Dimention Check
        if (leftMatrix.length() == 0 || rightMatrix.length() == 0){
            throw new IllegalArgumentException("Can't create tasks for an empty matrix");
        }
        if (leftMatrix.length() != rightMatrix.length()){
            throw new IllegalArgumentException("Can't create tasks dimentions mismatch");
        }
        List<Runnable> tasks = new ArrayList<>();
        //creates the tasks - writes the answer to the left matrix, into the corresponding SharedVector 
        for (int i = 0; i < leftMatrix.length(); i++){
            int finalIndex = i;
            Runnable task = ()-> {leftMatrix.get(finalIndex).add(rightMatrix.get(finalIndex));};
            tasks.add(task);
        }
        return tasks;
    }

    //@PRE: leftMatrix.length() > 0 && rightMatrix.length() > 0
    //@PRE: LeftMatrix && RightMatrix are rectangels
    //@PRE: leftMatrix.length() == rightMatrix.length() 
    //@POST: @ret.size() == @PRE(leftMatrix.length())
    //@POST: for all i @ret[i]!=null
    public List<Runnable> createMultiplyTasks() {
        // TODO: return tasks that perform row × matrix multiplication
        // if leftMatrix and RightMatrix dimentions don't fit, vecMatMul exceptions handle it.
        if (leftMatrix.length() == 0){
            throw new IllegalArgumentException("Can't create tasks for an empty matrix");
        }
        List<Runnable> tasks = new ArrayList<>();
        //creates the tasks - writes the answer to the left matrix, into the corresponding SharedVector 
        for (int i = 0; i < leftMatrix.length(); i++){
            int finalIndex = i;
            Runnable task = ()-> {leftMatrix.get(finalIndex).vecMatMul(rightMatrix);};
            tasks.add(task);
        }
        return tasks;
    }

    //@PRE: leftMatrix.length() > 0 
    //@POST: @ret.size() == @PRE(leftMatrix.length())
    //@POST: for all i @ret[i]!=null
    public List<Runnable> createNegateTasks() {
        if (leftMatrix.length() == 0){
            throw new IllegalArgumentException("Can't create tasks for an empty matrix");
        }
        List<Runnable> tasks = new ArrayList<>();
        //creates the tasks - writes the answer to the left matrix, into the corresponding SharedVector 
        for (int i = 0; i < leftMatrix.length(); i++){
            int finalIndex = i;
            Runnable task = ()-> {leftMatrix.get(finalIndex).negate();};
            tasks.add(task);
        }
        return tasks;
    }

    //@PRE: leftMatrix.length() > 0 
    //@POST: @ret.size() == @PRE(leftMatrix.length())
    //@POST: for all i @ret[i]!=null
    public List<Runnable> createTransposeTasks() {
        if (leftMatrix.length() == 0){
            throw new IllegalArgumentException("Can't create tasks for an empty matrix");
        }
        List<Runnable> tasks = new ArrayList<>();
        //creates the tasks - writes the answer to the left matrix, into the corresponding SharedVector 
        for (int i = 0; i < leftMatrix.length(); i++){
            int finalIndex = i;
            Runnable task = ()-> {leftMatrix.get(finalIndex).transpose();};
            tasks.add(task);
        }
        return tasks;
    }

    //@PRE: none
    //@POST: all worker threads were asked to stop (safe to call more than once)
    public void shutdown() {
        try {
            executor.shutdown();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    //@PRE: none
    //@POST: @ret!= null
    public String getWorkerReport() {
        // TODO: return summary of worker activity
        return executor.getWorkerReport();
    }
}
