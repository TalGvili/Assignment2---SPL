package spl.lae;
import java.io.IOException;

import parser.*;

public class Main {
  /**
   * Program Entry Point.
   * Arguments:
   * [0] Number of threads
   * [1] Input JSON path
   * [2] Output JSON path
   */  
  public static void main(String[] args) throws IOException {
        //Validate arguments
        if (args.length < 3) {
            System.err.println("Usage: java spl.lae.Main <threads> <input_file> <output_file>");
            return;
        }

        // parse thread count
        int numThreads;
        try {
            numThreads = Integer.parseInt(args[0]);
        } catch (NumberFormatException e) {
            System.err.println("Error: Thread count must be an integer.");
            return;
        }

        // initialize components
        LinearAlgebraEngine engine = null;
        InputParser parser = new InputParser();
        String inputPath = args[1];
        String outputPath = args[2];

        try {
            // created inside the try, so an invalid thread count is also written to the output file
            engine = new LinearAlgebraEngine(numThreads);
            System.out.println("Starting execution with " + numThreads + " threads...");

            //parse Input: Read JSON and build computation tree
            ComputationNode rootNode = parser.parse(inputPath);

            // execute: Run the engine on the computation tree
            ComputationNode resultNode = engine.run(rootNode);

            // write Output: Save the resulting matrix to JSON
            OutputWriter.write(resultNode.getMatrix(), outputPath);
            
            System.out.println("Computation completed. Output saved to: " + outputPath);

            // print Fatigue Report (for verification of fairness)
            System.out.println("\n--- Worker Report ---");
            System.out.println(engine.getWorkerReport());

        } catch (Exception e) {
            // error Handling: Write exception message to output JSON
            System.err.println("Execution failed: " + e.getMessage());
            e.printStackTrace();
            String message = (e.getMessage() != null) ? e.getMessage() : e.toString();
            try {
                OutputWriter.write(message, outputPath);
            } catch (IOException ioEx) {
                System.err.println("Critical: Failed to write error to file.");
            }
        } finally {
            // the worker threads are not daemon threads - if they are not stopped (e.g. parsing failed
            // before engine.run() was called), the JVM never exits. shutdown is safe to call twice.
            if (engine != null) {
                engine.shutdown();
            }
        }
    }
}