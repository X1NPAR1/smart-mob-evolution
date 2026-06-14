package com.smartmobevolution.unit;

import com.smartmobevolution.analytics.ThreatScore;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ThreatScoreTest {

    @Test
    void closerArmouredPlayerIsMoreThreatening() {
        float near = ThreatScore.score(1.0f, 1.0f, 1.0f, 50.0f, false, 0.0f);
        float far = ThreatScore.score(1.0f, 0.1f, 1.0f, 50.0f, false, 0.0f);
        assertTrue(near > far);
    }

    @Test
    void isolatedPlayerIsDeprioritised() {
        float grouped = ThreatScore.score(0.5f, 0.5f, 1.0f, 0.0f, false, 0.0f);
        float isolated = ThreatScore.score(0.5f, 0.5f, 1.0f, 0.0f, true, 0.0f);
        assertTrue(isolated < grouped);
    }

    @Test
    void recentPressureLowersThreat() {
        float unpressured = ThreatScore.score(0.5f, 0.5f, 1.0f, 0.0f, false, 0.0f);
        float pressured = ThreatScore.score(0.5f, 0.5f, 1.0f, 0.0f, false, 2.0f);
        assertTrue(pressured < unpressured);
    }

    @Test
    void scoreNeverNegative() {
        assertTrue(ThreatScore.score(0.0f, 0.0f, 0.0f, 0.0f, true, 100.0f) >= 0.0f);
    }
}
