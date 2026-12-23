package spl;
import org.junit.jupiter.api.Test;
import parser.ComputationNode;
import spl.lae.LinearAlgebraEngine;

import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static parser.ComputationNodeType.MATRIX;

public class LinearAlgebraEngineTest {
    @Test
    public void testConstructor(){
        int numThreads = -1;
        assertThrows(IllegalArgumentException.class, () -> new LinearAlgebraEngine(numThreads));
    }
   
    @Test
    public void testRunWithNull(){
        LinearAlgebraEngine e = new LinearAlgebraEngine(6);
        ComputationNode c = null;
        assertThrows(IllegalArgumentException.class, () -> e.run(c));
    }
    
    @Test
    public void testRunWithMatrixNodeWithChildren(){
        LinearAlgebraEngine lae = new LinearAlgebraEngine(6);
        double[][] m1 = {{1, 2}, {3, 4}};
        List<ComputationNode> children = new ArrayList<>();
        children.add(new ComputationNode(m1));
        ComputationNode root = new ComputationNode(MATRIX, children);
        assertThrows(IllegalArgumentException.class, () -> lae.run(root));
    }

    @Test
    public void testRun_Associativity() {
        LinearAlgebraEngine lae = new LinearAlgebraEngine(4);
        double[][] m1 = {{1, 2}, {3, 4}};
        double[][] m2 = {{5, 6}, {7, 8}};
        double[][] m3 = {{9, 10}, {11, 12}};
        List<ComputationNode> children = new ArrayList<>();
        children.add(new ComputationNode(m1));
        children.add(new ComputationNode(m2));
        children.add(new ComputationNode(m3));
        ComputationNode root = new ComputationNode("+", children);
        ComputationNode result = lae.run(root);
        double[][] expected = {{15, 18}, {21, 24}};
        assertEquals(MATRIX, result.getNodeType());
        assertMatrixEquals(expected, result.getMatrix());
    }

    @Test
    public void testRun_RecursionLogic() {
        LinearAlgebraEngine lae = new LinearAlgebraEngine(4);
        double[][] m1 = {{1, 2}, {3, 4}};
        double[][] m2 = {{5, 6}, {7, 8}};
        List<ComputationNode> addChildren = new ArrayList<>();
        addChildren.add(new ComputationNode(m1));
        addChildren.add(new ComputationNode(m2));
        ComputationNode addNode = new ComputationNode("+",addChildren);
        List<ComputationNode> transposeChildren = new ArrayList<>();
        transposeChildren.add(addNode);
        ComputationNode root = new ComputationNode("T", transposeChildren);
        ComputationNode result = lae.run(root);
        double[][] expected = {{6, 10}, {8, 12}};
        assertEquals(MATRIX, result.getNodeType());
        assertMatrixEquals(expected, result.getMatrix());
    }

    @Test
    public void testIllegalArgumentLoadAndCompute(){
        LinearAlgebraEngine lae = new LinearAlgebraEngine(4);
        assertThrows(IllegalArgumentException.class, () -> lae.loadAndCompute(null));
        assertThrows(NullPointerException.class, () -> lae.loadAndCompute(new ComputationNode("*",null)));
    }

    @Test
    public void testLoadAndComputeOperatorWithWrongChildrenSize() {
        LinearAlgebraEngine lae = new LinearAlgebraEngine(4);

        // one operand for ADD task
        double[][] m1 = {{1, 2}, {3, 4}};
        List<ComputationNode> children1 = new ArrayList<>();
        children1.add(new ComputationNode(m1));
        ComputationNode root1 = new ComputationNode("+", children1);
        assertThrows(IllegalStateException.class, () -> lae.loadAndCompute(root1));

        // two operands for TRANSPOSE task
        double[][] m2 = {{1, 2}, {3, 4}};
        double[][] m3 = {{5, 6}, {7, 8}};
        List<ComputationNode> children2 = new ArrayList<>();
        children2.add(new ComputationNode(m2));
        children2.add(new ComputationNode(m3));
        ComputationNode root2 = new ComputationNode("T", children2);
        assertThrows(IllegalStateException.class, () -> lae.loadAndCompute(root2));

        // two operands for NEGATE task
        double[][] m4 = {{1, 2}};
        double[][] m5 = {{3, 4}};
        List<ComputationNode> children3 = new ArrayList<>();
        children3.add(new ComputationNode(m4));
        children3.add(new ComputationNode(m5));
        ComputationNode root3 = new ComputationNode("-", children3);
        assertThrows(IllegalStateException.class, () -> lae.loadAndCompute(root3));

        // one operand for MULTIPLY task
        double[][] m6 = {{1, 2}};
        List<ComputationNode> children4 = new ArrayList<>();
        children4.add(new ComputationNode(m6));
        ComputationNode root4 = new ComputationNode("*", children4);
        assertThrows(IllegalStateException.class, () -> lae.loadAndCompute(root4));
    }

    @Test
    public void testAdditionDimensionMismatch() {
        LinearAlgebraEngine lae = new LinearAlgebraEngine(4);
        double[][] m1 = {{1}};
        double[][] m2 = {{1, 2}};
        List<ComputationNode> children = new ArrayList<>();
        children.add(new ComputationNode(m1));
        children.add(new ComputationNode(m2));
        ComputationNode root = new ComputationNode("+", children);
        assertThrows(RuntimeException.class, () -> lae.run(root));
    }

    @Test
    public void testMultiplicationDimensionMismatch() {
        LinearAlgebraEngine lae = new LinearAlgebraEngine(4);
        double[][] m1 = {{1, 2},{1, 2}};
        double[][] m2 = {{1, 2, 3},{1, 2, 3},{1, 2, 3}};
        List<ComputationNode> children = new ArrayList<>();
        children.add(new ComputationNode(m1));
        children.add(new ComputationNode(m2));
        ComputationNode root = new ComputationNode("*", children);
        assertThrows(RuntimeException.class, () -> lae.run(root));
    }

    @Test
    public void testRunOnlyMatrix() {
        double[][] m1 = {{1, 2}, {3, 4}};
        LinearAlgebraEngine lae = new LinearAlgebraEngine(4);
        ComputationNode node = new ComputationNode(m1);
        ComputationNode result = lae.run(node);
        assertEquals(MATRIX, result.getNodeType());
        assertMatrixEquals(m1, result.getMatrix());
    }

    @Test
    public void testLoadAndCompute_Addition() {
        LinearAlgebraEngine lae = new LinearAlgebraEngine(4);
        double[][] m1 = {{1, 2}, {3, 4}};
        double[][] m2 = {{5, 6}, {7, 8}};
        double[][] expected = {{6, 8}, {10, 12}};
        List<ComputationNode> children = new ArrayList<>();
        children.add(new ComputationNode(m1));
        children.add(new ComputationNode(m2));
        ComputationNode addNode = new ComputationNode("+", children);
        lae.loadAndCompute(addNode);
        assertEquals(MATRIX, addNode.getNodeType());
        assertMatrixEquals(expected, addNode.getMatrix());
    }

    @Test
    public void testLoadAndCompute_Multiplication() {
        double[][] m1 = {{1, 2}};
        double[][] m2 = {{3}, {4}};
        double[][] expectedScalar = {{11}};
        double[][] m3 = {{1, 2}, {3, 4}};
        double[][] m4 = {{5, 6, 7}, {8, 9, 10}};
        double[][] expectedMatrix = {{21, 24, 27}, {47, 54, 61}};
        List<ComputationNode> children1 = new ArrayList<>();
        children1.add(new ComputationNode(m1));
        children1.add(new ComputationNode(m2));
        ComputationNode multVec = new ComputationNode("*", children1);
        LinearAlgebraEngine e = new LinearAlgebraEngine(1);
        e.loadAndCompute(multVec);
        List<ComputationNode> children2 = new ArrayList<>();
        children2.add(new ComputationNode(m3));
        children2.add(new ComputationNode(m4));
        ComputationNode multMat = new ComputationNode("*", children2);
        e.loadAndCompute(multMat);
        assertMatrixEquals(expectedScalar, multVec.getMatrix());
        assertMatrixEquals(expectedMatrix, multMat.getMatrix());
    }

    @Test
    public void testLoadAndCompute_Transpose() {
        LinearAlgebraEngine lae = new LinearAlgebraEngine(4);
        double[][] m1 = {{1, 2, 3},{4,5,6}};
        double[][] expected = {{1,4}, {2,5}, {3,6}};
        List<ComputationNode> children = new ArrayList<>();
        children.add(new ComputationNode(m1));
        ComputationNode transNode = new ComputationNode("T",children);
        lae.loadAndCompute(transNode);
        assertMatrixEquals(expected, transNode.getMatrix());
    }

    @Test
    public void testLoadAndCompute_Negate() {
        LinearAlgebraEngine lae = new LinearAlgebraEngine(4);
        double[][] m = {{1.0, -2.0}, {0.0, 5.0}};
        double[][] expected = {{-1.0, 2.0}, {-0.0, -5.0}};
        List<ComputationNode> children = new ArrayList<>();
        children.add(new ComputationNode(m));
        ComputationNode root = new ComputationNode("-",children);
        lae.loadAndCompute(root);
        assertMatrixEquals(expected, root.getMatrix());
    }

    @Test
    public void testRun_NestedNaryOperation() {
        // A * (B + C + D) - the 3-operand addition is not the root of the tree
        LinearAlgebraEngine lae = new LinearAlgebraEngine(4);
        double[][] a = {{1, 0}, {0, 2}};
        List<ComputationNode> addChildren = new ArrayList<>();
        addChildren.add(new ComputationNode(new double[][]{{1, 1}, {1, 1}}));
        addChildren.add(new ComputationNode(new double[][]{{2, 2}, {2, 2}}));
        addChildren.add(new ComputationNode(new double[][]{{3, 3}, {3, 3}}));
        List<ComputationNode> mulChildren = new ArrayList<>();
        mulChildren.add(new ComputationNode(a));
        mulChildren.add(new ComputationNode("+", addChildren));
        ComputationNode root = new ComputationNode("*", mulChildren);

        ComputationNode result = lae.run(root);
        double[][] expected = {{6, 6}, {12, 12}};
        assertMatrixEquals(expected, result.getMatrix());
    }

    private void assertMatrixEquals(double[][] expected, double[][] actual) {
        assertEquals(expected.length, actual.length, "Row count mismatch");
        for (int i = 0; i < expected.length; i++) {
            assertArrayEquals(expected[i], actual[i]);
        }
    }
}
