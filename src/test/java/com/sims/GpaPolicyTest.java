package com.sims;

import com.sims.service.FivePointGpaPolicy;
import com.sims.service.GpaPolicy;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * 绩点折算规则单元测试。
 */
public class GpaPolicyTest {

    private final GpaPolicy policy = new FivePointGpaPolicy();

    @Test
    public void boundaryScoresMapToExpectedPoints() {
        assertEquals(5.0, policy.toGradePoint(100), 1e-9);
        assertEquals(4.0, policy.toGradePoint(90), 1e-9);
        assertEquals(3.5, policy.toGradePoint(85), 1e-9);
        assertEquals(3.0, policy.toGradePoint(80), 1e-9);
        assertEquals(2.0, policy.toGradePoint(70), 1e-9);
        assertEquals(1.0, policy.toGradePoint(60), 1e-9);
        assertEquals(0.0, policy.toGradePoint(59), 1e-9);
        assertEquals(0.0, policy.toGradePoint(0), 1e-9);
    }

    @Test(expected = IllegalArgumentException.class)
    public void scoreAboveHundredThrows() {
        policy.toGradePoint(101);
    }

    @Test(expected = IllegalArgumentException.class)
    public void negativeScoreThrows() {
        policy.toGradePoint(-1);
    }
}
